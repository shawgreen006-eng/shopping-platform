package com.example.shopbackend;

import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final JdbcTemplate jdbcTemplate;

    private final AccountController accounts;

    public OrderController(JdbcTemplate jdbcTemplate, AccountController accounts) {
        this.accounts = accounts;
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    public List<OrderView> myOrders(HttpServletRequest request) {
        long userId = accounts.requireUser(request);
        List<OrderHeader> headers = jdbcTemplate.query(
                "SELECT id, status, total, created_at FROM shop_orders WHERE user_id = ? ORDER BY id DESC",
                (rs, rowNum) -> new OrderHeader(rs.getLong("id"), rs.getString("status"),
                        rs.getBigDecimal("total"), rs.getTimestamp("created_at").toLocalDateTime()), userId);
        return headers.stream().map(this::toView).toList();
    }

    @GetMapping("/{id}")
    public OrderView getOrder(@PathVariable long id, HttpServletRequest request) {
        return findOrder(id, accounts.requireUser(request));
    }

    private OrderView toView(OrderHeader header) {
        return new OrderView(header.id(), header.status(), header.total(), header.createdAt(), jdbcTemplate.query(
                "SELECT product_id, product_name, image_url, unit_price, quantity FROM shop_order_items WHERE order_id = ? ORDER BY id",
                (rs, rowNum) -> new OrderItemView(rs.getLong("product_id"), rs.getString("product_name"),
                        rs.getString("image_url"), rs.getBigDecimal("unit_price"), rs.getInt("quantity")),
                header.id()));
    }

    private OrderView findOrder(long id, long userId) {
        List<OrderHeader> headers = jdbcTemplate.query(
                "SELECT id, status, total, created_at FROM shop_orders WHERE id = ? AND user_id = ?",
                (rs, rowNum) -> new OrderHeader(rs.getLong("id"), rs.getString("status"),
                        rs.getBigDecimal("total"), rs.getTimestamp("created_at").toLocalDateTime()), id, userId);
        if (headers.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "订单不存在");
        return toView(headers.getFirst());
    }

    private String lockOrderStatus(long id, long userId) {
        List<String> statuses = jdbcTemplate.query(
                "SELECT status FROM shop_orders WHERE id = ? AND user_id = ? FOR UPDATE",
                (rs, rowNum) -> rs.getString("status"), id, userId);
        if (statuses.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "订单不存在");
        return statuses.getFirst();
    }

    @PostMapping
    @Transactional
    public OrderView placeOrder(@RequestBody PlaceOrderRequest input, HttpServletRequest request) {
        AccountController.requireCsrf(request);
        long userId = accounts.lockUser(request);
        if (input == null || input.items() == null || input.items().isEmpty() || input.items().size() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "购物车不能为空或超过 50 种商品");
        }
        Set<Long> seen = new HashSet<>();
        List<OrderItemInput> requested = new ArrayList<>(input.items());
        if (requested.stream().anyMatch(item -> item == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "商品不能为空");
        }
        requested.sort(Comparator.comparingLong(OrderItemInput::productId));
        List<OrderItemView> orderItems = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (OrderItemInput item : requested) {
            if (item == null || item.productId() <= 0 || item.quantity() < 1 || item.quantity() > 99
                    || !seen.add(item.productId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "商品数量无效或商品重复");
            }
            List<ProductRow> found = jdbcTemplate.query(
                    "SELECT id, name, image_url, price, stock FROM products WHERE id = ? FOR UPDATE",
                    (rs, rowNum) -> new ProductRow(rs.getLong("id"), rs.getString("name"),
                            rs.getString("image_url"), rs.getBigDecimal("price"), rs.getInt("stock")),
                    item.productId());
            if (found.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "商品已下架");
            ProductRow product = found.getFirst();
            if (product.stock() < item.quantity()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, product.name() + "库存不足");
            }
            total = total.add(product.price().multiply(BigDecimal.valueOf(item.quantity())));
            orderItems.add(new OrderItemView(product.id(), product.name(), product.imageUrl(),
                    product.price(), item.quantity()));
        }

        BigDecimal finalTotal = total;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO shop_orders (user_id, status, total) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, userId);
            statement.setString(2, "PENDING_PAYMENT");
            statement.setBigDecimal(3, finalTotal);
            return statement;
        }, keyHolder);
        if (keyHolder.getKey() == null) throw new IllegalStateException("Order ID was not generated");
        long orderId = keyHolder.getKey().longValue();

        for (OrderItemView item : orderItems) {
            jdbcTemplate.update("INSERT INTO shop_order_items (order_id, product_id, product_name, image_url, unit_price, quantity) VALUES (?, ?, ?, ?, ?, ?)",
                    orderId, item.productId(), item.productName(), item.imageUrl(), item.unitPrice(), item.quantity());
        }
        return findOrder(orderId, userId);
    }

    @PostMapping("/{id}/pay")
    @Transactional
    public OrderView simulatePayment(@PathVariable long id, HttpServletRequest request) {
        AccountController.requireCsrf(request);
        long userId = accounts.lockUser(request);
        String status = lockOrderStatus(id, userId);
        if ("PAID".equals(status)) return findOrder(id, userId);
        if (!"PENDING_PAYMENT".equals(status)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "订单已取消或不能支付");
        }
        List<OrderItemView> items = jdbcTemplate.query(
                "SELECT product_id, product_name, image_url, unit_price, quantity FROM shop_order_items WHERE order_id = ? ORDER BY product_id",
                (rs, rowNum) -> new OrderItemView(rs.getLong("product_id"), rs.getString("product_name"),
                        rs.getString("image_url"), rs.getBigDecimal("unit_price"), rs.getInt("quantity")), id);
        if (items.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "订单没有商品");
        for (OrderItemView item : items) {
            List<Integer> stocks = jdbcTemplate.query("SELECT stock FROM products WHERE id = ? FOR UPDATE",
                    (rs, rowNum) -> rs.getInt("stock"), item.productId());
            if (stocks.isEmpty() || stocks.getFirst() < item.quantity()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, item.productName() + "库存不足，无法模拟支付");
            }
            jdbcTemplate.update("UPDATE products SET stock = stock - ? WHERE id = ?",
                    item.quantity(), item.productId());
        }
        jdbcTemplate.update("UPDATE shop_orders SET status = 'PAID' WHERE id = ? AND user_id = ?", id, userId);
        return findOrder(id, userId);
    }

    @PostMapping("/{id}/receive")
    @Transactional
    public OrderView receive(@PathVariable long id, HttpServletRequest request) {
        AccountController.requireCsrf(request);
        long userId = accounts.lockUser(request);
        if (jdbcTemplate.update("UPDATE shop_orders SET status='COMPLETED' WHERE id=? AND user_id=? AND status='ARRIVED'", id, userId)!=1)
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        return findOrder(id, userId);
    }

    @PostMapping("/{id}/cancel")
    @Transactional
    public OrderView cancelOrder(@PathVariable long id, HttpServletRequest request) {
        AccountController.requireCsrf(request);
        long userId = accounts.lockUser(request);
        String status = lockOrderStatus(id, userId);
        if ("CANCELLED".equals(status)) return findOrder(id, userId);
        if (!"PENDING_PAYMENT".equals(status)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "订单已经支付，无法取消");
        }
        jdbcTemplate.update("UPDATE shop_orders SET status = 'CANCELLED' WHERE id = ? AND user_id = ?", id, userId);
        return findOrder(id, userId);
    }

    private record ProductRow(long id, String name, String imageUrl, BigDecimal price, int stock) {}
    private record OrderHeader(long id, String status, BigDecimal total, LocalDateTime createdAt) {}
    public record OrderItemInput(long productId, int quantity) {}
    public record PlaceOrderRequest(List<OrderItemInput> items) {}
    public record OrderItemView(long productId, String productName, String imageUrl,
                                BigDecimal unitPrice, int quantity) {}
    public record OrderView(long id, String status, BigDecimal total, LocalDateTime createdAt,
                            List<OrderItemView> items) {}
}
