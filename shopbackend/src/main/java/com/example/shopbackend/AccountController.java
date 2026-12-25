package com.example.shopbackend;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/account")
public class AccountController {
    private static final String USER_ID = "shopUserId";
    private static final String CSRF_TOKEN = "shopCsrfToken";
    private static final int HASH_ITERATIONS = 210_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final JdbcTemplate jdbcTemplate;

    public AccountController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/session")
    public SessionResponse session(HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        String csrfToken = (String) session.getAttribute(CSRF_TOKEN);
        if (csrfToken == null) {
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            csrfToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            session.setAttribute(CSRF_TOKEN, csrfToken);
        }

        Long userId = (Long) session.getAttribute(USER_ID);
        UserProfile user = userId == null ? null : findProfile(userId);
        if (userId != null && user == null) session.removeAttribute(USER_ID);
        return new SessionResponse(csrfToken, user);
    }

    @PostMapping("/register")
    public UserProfile register(@RequestBody AccountInput input, HttpServletRequest request) {
        requireCsrf(request);
        String email = normalizeEmail(input.email());
        String name = input.displayName() == null ? "" : input.displayName().trim();
        if (name.length() < 2 || name.length() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "昵称需为 2 到 50 个字符");
        }
        validatePassword(input.password());
        try {
            jdbcTemplate.update("INSERT INTO shop_users (email, display_name, password_hash) VALUES (?, ?, ?)",
                    email, name, hashPassword(input.password()));
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "邮箱已注册");
        }
        UserRow user = findByEmail(email).getFirst();
        signIn(request, user.id());
        return findProfile(user.id());
    }

    @PostMapping("/login")
    public UserProfile login(@RequestBody AccountInput input, HttpServletRequest request) {
        requireCsrf(request);
        String email = normalizeEmail(input.email());
        List<UserRow> users = findByEmail(email);
        if (users.isEmpty() || !matches(input.password(), users.getFirst().passwordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "邮箱或密码不正确");
        }
        UserRow user = users.getFirst();
        signIn(request, user.id());
        return findProfile(user.id());
    }

    @PostMapping("/logout")
    public void logout(HttpServletRequest request) {
        requireCsrf(request);
        request.getSession(false).invalidate();
    }

    public record CloseInput(long accountId, String password, boolean confirmed) {}

    @PostMapping("/close")
    @Transactional
    public void closeAccount(@RequestBody CloseInput input, HttpServletRequest request) {
        requireCsrf(request);
        long id = sessionUserId(request);
        if (!input.confirmed() || input.accountId()!=id)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var users = jdbcTemplate.queryForList(
            "SELECT role,password_hash FROM shop_users WHERE id=? FOR UPDATE", id);
        if (users.isEmpty() || !"CUSTOMER".equals(users.getFirst().get("role")))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        validatePassword(input.password());
        if (!matches(input.password(), (String)users.getFirst().get("password_hash")))
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT);

        // 下单也先锁定用户行，避免检查完成后又产生新订单。
        if (jdbcTemplate.queryForObject("""
            SELECT COUNT(*) FROM shop_orders WHERE user_id=?
            AND status IN ('PENDING_PAYMENT','PAID','SHIPPED','ARRIVED')
            """,Long.class,id)>0)
            throw new ResponseStatusException(HttpStatus.CONFLICT);

        jdbcTemplate.update("""
            DELETE m FROM shop_order_mail m JOIN shop_orders o ON o.id=m.order_id WHERE o.user_id=?
            """,id);
        // 保留订单外键。占位符不含 @，不能被注册或用于登录。
        jdbcTemplate.update("""
            UPDATE shop_users SET email=CONCAT('closed-',id), display_name='已注销顾客',
                password_hash='', role='CLOSED' WHERE id=?
            """,id);
        request.getSession(false).invalidate();
    }

    private static long sessionUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute(USER_ID) instanceof Long userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
        }
        return userId;
    }

    public long requireUser(HttpServletRequest request) {
        long id = sessionUserId(request);
        if (findProfile(id)==null) {
            request.getSession(false).removeAttribute(USER_ID);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return id;
    }

    public long lockUser(HttpServletRequest request) {
        long id = sessionUserId(request);
        if (jdbcTemplate.queryForList(
                "SELECT id FROM shop_users WHERE id=? AND role<>'CLOSED' FOR UPDATE",Long.class,id).isEmpty())
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return id;
    }

    public long requireSeller(HttpServletRequest request) {
        long userId = sessionUserId(request);
        UserProfile user = findProfile(userId);
        if (user == null || !"SELLER".equals(user.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "没有销售管理权限");
        }
        return userId;
    }

    public static void requireCsrf(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        String expected = session == null ? null : (String) session.getAttribute(CSRF_TOKEN);
        String actual = request.getHeader("X-CSRF-Token");
        if (expected == null || actual == null || !MessageDigest.isEqual(
                expected.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                actual.getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "请刷新页面后重试");
        }
    }

    private void signIn(HttpServletRequest request, long userId) {
        request.changeSessionId();
        request.getSession(false).setAttribute(USER_ID, userId);
    }

    private UserProfile findProfile(long userId) {
        List<UserProfile> users = jdbcTemplate.query(
                "SELECT id, email, display_name, role FROM shop_users WHERE id = ? AND role<>'CLOSED'",
                (rs, rowNum) -> new UserProfile(
                        rs.getLong("id"),
                        rs.getString("email"),
                        rs.getString("display_name"),
                        rs.getString("role")
                ),
                userId
        );

        return users.isEmpty() ? null : users.getFirst();
    }

    private List<UserRow> findByEmail(String email) {
        return jdbcTemplate.query("SELECT id, email, display_name, password_hash FROM shop_users WHERE email = ? AND role<>'CLOSED'",
                (rs, rowNum) -> new UserRow(rs.getLong("id"), rs.getString("email"),
                        rs.getString("display_name"), rs.getString("password_hash")), email);
    }

    private static String normalizeEmail(String value) {
        String email = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (email.length() > 254 || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请输入有效的邮箱");
        }
        return email;
    }

    private static void validatePassword(String password) {
        if (password == null || password.length() < 8 || password.length() > 128) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "密码需为 8 到 128 个字符");
        }
    }

    private static String hashPassword(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] hash = derive(password, salt, HASH_ITERATIONS);
        return "pbkdf2$" + HASH_ITERATIONS + "$" + Base64.getEncoder().encodeToString(salt)
                + "$" + Base64.getEncoder().encodeToString(hash);
    }

    private static boolean matches(String password, String stored) {
        if (password == null || stored == null) return false;
        try {
            String[] parts = stored.split("\\$", 4);
            if (parts.length != 4 || !"pbkdf2".equals(parts[0])) return false;
            int iterations = Integer.parseInt(parts[1]);
            if (iterations < 100_000 || iterations > 1_000_000) return false;
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            return MessageDigest.isEqual(derive(password, salt, iterations), expected);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException("Password hashing is unavailable", ex);
        } finally {
            spec.clearPassword();
        }
    }

    private record UserRow(long id, String email, String displayName, String passwordHash) {}
    public record AccountInput(String email, String displayName, String password) {}
    public record UserProfile(
            long id,
            String email,
            String displayName,
            String role
    ) {}
    public record SessionResponse(String csrfToken, UserProfile user) {}
}
