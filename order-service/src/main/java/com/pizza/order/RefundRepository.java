package com.pizza.order;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class RefundRepository {

    private static final String COLUMNS = "SELECT r.id, r.order_id, r.amount_inr, r.status FROM refunds r ";

    private final JdbcClient db;

    public RefundRepository(JdbcClient db) {
        this.db = db;
    }

    /** Does nothing if this order already has a refund, also if two calls arrive at the same moment. */
    public void create(String orderId, BigDecimal amount) {
        db.sql("INSERT INTO refunds (order_id, amount_inr) VALUES (:order, :amount) ON CONFLICT (order_id) DO NOTHING")
                .param("order", orderId)
                .param("amount", amount)
                .update();
    }

    public Optional<Refund> findByOrder(String orderId) {
        return db.sql(COLUMNS + "WHERE r.order_id = :order").param("order", orderId).query(Refund.class).optional();
    }

    public List<Refund> findAll(String customer) {
        return db.sql(COLUMNS + "JOIN orders o ON o.id = r.order_id WHERE o.customer = :customer ORDER BY r.id DESC LIMIT 10")
                .param("customer", customer)
                .query(Refund.class)
                .list();
    }

    public List<Refund> findPending() {
        return db.sql(COLUMNS + "WHERE r.status = 'PENDING' ORDER BY r.id").query(Refund.class).list();
    }

    /** @return false if there is no such refund, or somebody has already decided */
    public boolean decide(long id, String status, String staff) {
        return db.sql("UPDATE refunds SET status = :status, decided_by = :staff WHERE id = :id AND status = 'PENDING'")
                .param("status", status)
                .param("staff", staff)
                .param("id", id)
                .update() == 1;
    }
}
