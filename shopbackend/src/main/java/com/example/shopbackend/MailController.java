package com.example.shopbackend;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/account/mail")
public class MailController {
    private final JdbcTemplate db;

    private final AccountController accounts;

    public MailController(JdbcTemplate db, AccountController accounts) {
        this.accounts = accounts;
        this.db = db;
    }

    @GetMapping
    public List<Map<String,Object>> inbox(HttpServletRequest request) {
        long user = accounts.requireUser(request);
        return db.queryForList("""
            SELECT m.id,m.order_id AS orderId,m.recipient,m.subject,m.body,
                   m.sent_at AS sentAt,m.read_at AS readAt,m.event_type AS eventType
            FROM shop_order_mail m JOIN shop_orders o ON o.id=m.order_id
            WHERE o.user_id=? ORDER BY m.id DESC
            """,user);
    }

    @PostMapping("/{id}/read")
    public void read(HttpServletRequest request, @PathVariable long id) {
        AccountController.requireCsrf(request);
        long user = accounts.requireUser(request);
        if (db.update("""
            UPDATE shop_order_mail m JOIN shop_orders o ON o.id=m.order_id
            SET m.read_at=COALESCE(m.read_at,CURRENT_TIMESTAMP)
            WHERE m.id=? AND o.user_id=?
            """,id,user)==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
