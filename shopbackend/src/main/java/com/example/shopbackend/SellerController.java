package com.example.shopbackend;

import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/seller")
public class SellerController {
    private final AccountController accounts;
    private final JdbcTemplate db;

    public SellerController(AccountController accounts, JdbcTemplate db) {
        this.accounts = accounts;
        this.db = db;
    }

    private void authorizeWrite(HttpServletRequest request) {
        accounts.requireSeller(request);
        AccountController.requireCsrf(request);
    }

    @GetMapping("/check")
    public String checkSeller(HttpServletRequest request) {
        accounts.requireSeller(request);
        return "验证成功，欢迎进入销售管理后台！";
    }

    @GetMapping("/dashboard")
    @Transactional(readOnly = true)
    public Map<String, Object> dashboard(HttpServletRequest request) {
        accounts.requireSeller(request);
        return Map.of(
            "summary", db.queryForMap("""
                SELECT COUNT(*) AS orders, COUNT(CASE WHEN status='PAID' THEN 1 END) AS waiting,
                  COALESCE(SUM(CASE WHEN status IN ('PAID','SHIPPED','ARRIVED','COMPLETED') THEN total ELSE 0 END),0) AS revenue,
                  (SELECT COUNT(*) FROM products) AS products,
                  (SELECT COUNT(*) FROM shop_categories) AS categories,
                  (SELECT COUNT(*) FROM products WHERE stock<=10) AS lowStock
                FROM shop_orders
                """),
            "trend", db.queryForList("""
                WITH RECURSIVE days(d) AS (
                  SELECT CURRENT_DATE - INTERVAL 6 DAY UNION ALL SELECT d + INTERVAL 1 DAY FROM days WHERE d<CURRENT_DATE
                )
                SELECT DATE_FORMAT(d,'%m-%d') AS label, COUNT(o.id) AS amount
                FROM days LEFT JOIN shop_orders o ON o.created_at>=d AND o.created_at<d+INTERVAL 1 DAY
                GROUP BY d ORDER BY d
                """),
            "alerts", db.queryForList("SELECT id,name,stock FROM products WHERE stock<=10 ORDER BY stock,id LIMIT 5"),
            "recent", db.queryForList("SELECT id,status,total,created_at AS createdAt FROM shop_orders ORDER BY id DESC LIMIT 5"));
    }

    @GetMapping("/categories")
    @Transactional(readOnly = true)
    public Map<String,Object> categories(HttpServletRequest request) {
        accounts.requireSeller(request);
        return Map.of("categories", db.queryForList("SELECT id,name FROM shop_categories ORDER BY id"),
            "products", db.queryForList("""
                SELECT p.id,p.name,p.stock,c.id AS categoryId FROM products p
                JOIN shop_categories c ON p.category=c.name ORDER BY p.id
                """));
    }

    public record CategoryInput(String name) {
        String validated() {
            String value = name == null ? "" : name.strip();
            if (value.isEmpty() || value.length()>50 ||
                Set.of("首页","新品上架","百元好物","宿舍必备","我的收藏","数码电子").contains(value))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            return value;
        }
    }

    private String lockCategory(long id) {
        return db.queryForList("SELECT name FROM shop_categories WHERE id=? FOR UPDATE", String.class, id)
            .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public void duplicateName() {}

    @PostMapping("/categories")
    public void create(HttpServletRequest request, @RequestBody CategoryInput input) {
        authorizeWrite(request);
        db.update("INSERT INTO shop_categories(name) VALUES (?)", input.validated());
    }

    @PostMapping("/categories/{id}/rename")
    @Transactional
    public void rename(HttpServletRequest request, @PathVariable long id, @RequestBody CategoryInput input) {
        authorizeWrite(request);
        String old = lockCategory(id);
        String name = input.validated();
        db.update("UPDATE shop_categories SET name=? WHERE id=?", name, id);
        db.update("UPDATE products SET category=? WHERE category=?", name, old);
    }

    @PostMapping("/categories/{id}/delete")
    @Transactional
    public void delete(HttpServletRequest request, @PathVariable long id) {
        authorizeWrite(request);
        String name = lockCategory(id);
        if (db.queryForObject("SELECT COUNT(*) FROM products WHERE category=?", Long.class, name)>0)
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        db.update("DELETE FROM shop_categories WHERE id=?", id);
    }

    @PostMapping("/categories/{id}/products/{productId}")
    @Transactional
    public void assign(HttpServletRequest request, @PathVariable long id, @PathVariable long productId) {
        authorizeWrite(request);
        if (db.update("UPDATE products SET category=? WHERE id=?", lockCategory(id), productId)==0)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    public record ProductInput(String name, Long categoryId, BigDecimal price, BigDecimal stock,
                               String description, String imageUrl, ProductController.Product original) {
        void validate() {
            if (name == null || name.isBlank() || name.length()>100 || categoryId == null ||
                price == null || price.signum()<=0 || price.compareTo(new BigDecimal("99999999.99"))>0 ||
                price.stripTrailingZeros().scale()>2 || stock == null || stock.signum()<0 ||
                stock.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE))>0 || stock.stripTrailingZeros().scale()>0 ||
                description == null || description.length()>255 || imageUrl == null || imageUrl.length()>255 ||
                (!imageUrl.isEmpty() && !imageUrl.matches("(?i)/products/(?:[\\p{L}0-9_ -]+/)*[\\p{L}0-9_ .-]+[.](png|jpe?g|webp|gif|avif)")))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/products")
    @Transactional
    public void createProduct(HttpServletRequest request, @RequestBody ProductInput item) {
        authorizeWrite(request);
        item.validate();
        db.update("INSERT INTO products(name,category,price,stock,description,image_url) VALUES (?,?,?,?,?,?)",
            item.name().strip(), lockCategory(item.categoryId()), item.price(), item.stock().intValueExact(),
            item.description().strip(), item.imageUrl());
    }

    // 付款可能刚扣减库存，拒绝用旧表单覆盖最新商品。
    private void checkProduct(long id, ProductController.Product old) {
        var rows = db.queryForList("""
            SELECT name, category, price, stock, description, image_url FROM products WHERE id=? FOR UPDATE
            """, id);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var row = rows.getFirst();
        if (old == null || old.id()!=id || old.price()==null ||
            old.price().compareTo((BigDecimal)row.get("price"))!=0 ||
            old.stock()!=((Number)row.get("stock")).intValue() ||
            !Objects.equals(old.name(),row.get("name")) || !Objects.equals(old.category(),row.get("category")) ||
            !Objects.equals(old.description(),row.get("description")) || !Objects.equals(old.imageUrl(),row.get("image_url")))
            throw new ResponseStatusException(HttpStatus.CONFLICT);
    }

    @PostMapping("/products/{id}/edit")
    @Transactional
    public void editProduct(HttpServletRequest request, @PathVariable long id, @RequestBody ProductInput item) {
        authorizeWrite(request);
        item.validate();
        String category = lockCategory(item.categoryId());
        checkProduct(id, item.original());
        db.update("UPDATE products SET name=?, category=?, price=?, stock=?, description=?, image_url=? WHERE id=?",
            item.name().strip(),category,item.price(),item.stock().intValueExact(),item.description().strip(),item.imageUrl(),id);
    }

    @PostMapping("/products/{id}/delete")
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void deleteProduct(HttpServletRequest request, @PathVariable long id, @RequestBody ProductController.Product old) {
        authorizeWrite(request);
        checkProduct(id,old);
        if (db.queryForObject("""
            SELECT COUNT(*) FROM shop_order_items i JOIN shop_orders o ON o.id=i.order_id
            WHERE i.product_id=? AND o.status='PENDING_PAYMENT'
            """,Long.class,id)>0)
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT);
        db.update("DELETE FROM products WHERE id=?",id);
    }

    @GetMapping("/statistics")
    @Transactional(readOnly = true)
    public Map<String,Object> statistics(HttpServletRequest request, @RequestParam LocalDate start,
                                         @RequestParam LocalDate end) {
        accounts.requireSeller(request);
        if (start.isAfter(end) || end.isAfter(start.plusDays(365)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var from = start.atStartOfDay();
        var until = end.plusDays(1).atStartOfDay();
        String range = """
             WHERE o.status IN ('PAID','SHIPPED','ARRIVED','COMPLETED') AND o.created_at>=? AND o.created_at<?
            """;
        // 金额按订单聚合，避免一笔订单包含多款商品时重复计算。
        var daily = db.queryForList("""
            SELECT DATE_FORMAT(o.created_at,'%Y-%m-%d') AS dayLabel, COUNT(*) AS orderCount,
                   SUM(o.total) AS revenue FROM shop_orders o
            """ + range + " GROUP BY dayLabel ORDER BY dayLabel",from,until);
        var ranking = db.queryForList("""
            SELECT r.id, x.product_name AS name, r.units, r.revenue FROM (
            SELECT i.product_id AS id, MAX(i.id) AS latest,
                   SUM(i.quantity) AS units, SUM(i.unit_price*i.quantity) AS revenue
            FROM shop_order_items i JOIN shop_orders o ON o.id=i.order_id
            """ + range + " GROUP BY i.product_id) r JOIN shop_order_items x ON x.id=r.latest ORDER BY r.units DESC, r.revenue DESC, r.id",from,until);
        return Map.of("daily",daily,"ranking",ranking);
    }

    @GetMapping("/orders")
    @Transactional(readOnly = true)
    public List<Map<String,Object>> orders(HttpServletRequest request) {
        accounts.requireSeller(request);
        var orders = db.queryForList("""
            SELECT o.id,o.status,o.created_at AS createdAt,o.total,
                   CASE WHEN u.role='CLOSED' THEN '已注销' ELSE u.email END AS email,u.display_name AS customer
            FROM shop_orders o JOIN shop_users u ON o.user_id=u.id ORDER BY o.id DESC
            """);
        Map<Object,List<Map<String,Object>>> items = new HashMap<>();
        for (var item : db.queryForList("""
            SELECT order_id AS orderId,product_name AS name,image_url AS imageUrl,unit_price AS price,quantity
            FROM shop_order_items ORDER BY id
            """)) {
            items.computeIfAbsent(item.get("orderId"), key -> new ArrayList<>()).add(item);
        }
        for (var order : orders) order.put("items", items.getOrDefault(order.get("id"), List.of()));
        return orders;
    }

    @PostMapping("/orders/{id}/ship")
    @Transactional
    public void ship(HttpServletRequest request, @PathVariable long id) {
        authorizeWrite(request);
        notifyBuyer(id, "PAID", "SHIPPED", "发货通知", "已发货。包裹到达后，我们会再次通知你。");
    }

    @PostMapping("/orders/{id}/arrive")
    @Transactional
    public void arrive(HttpServletRequest request, @PathVariable long id) {
        authorizeWrite(request);
        notifyBuyer(id, "SHIPPED", "ARRIVED", "到货提醒", "已送达。请核对商品，收到全部商品后再确认收货。");
    }

    // 状态变更和投递共用事务。重复请求无法再次推进同一个状态。
    private void notifyBuyer(long id, String previous, String next, String title, String text) {
        if (db.update("UPDATE shop_orders SET status=? WHERE id=? AND status=?", next,id,previous)!=1)
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        String summary = String.join("、",db.queryForList("""
            SELECT CONCAT(product_name,' × ',quantity) FROM shop_order_items WHERE order_id=? ORDER BY id
            """,String.class,id));
        int count = db.update("""
            INSERT INTO shop_order_mail(order_id,event_type,recipient,subject,body)
            SELECT o.id,?,u.email,?,? FROM shop_orders o JOIN shop_users u ON u.id=o.user_id WHERE o.id=?
            """,next,title+" · 订单 #"+id,"你好，你的订单 #"+id+" "+text+"\n\n商品清单："+summary,id);
        if (count!=1) throw new IllegalStateException("无法投递站内邮件");
    }
}
