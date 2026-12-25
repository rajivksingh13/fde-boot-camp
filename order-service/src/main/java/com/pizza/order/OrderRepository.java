package com.pizza.order;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Every query contains the customer, so nobody can read another customer's order. */
@Repository
public class OrderRepository {

    private static final String COLUMNS = "SELECT id, item, status, minutes_late, total_inr FROM orders ";

    private final JdbcClient db;

    public OrderRepository(JdbcClient db) {
        this.db = db;
    }

    public Optional<Order> find(String id, String customer) {
        return db.sql(COLUMNS + "WHERE id = :id AND customer = :customer")
                .param("id", id)
                .param("customer", customer)
                .query(Order.class)
                .optional();
    }

    public List<Order> findAll(String customer) {
        return db.sql(COLUMNS + "WHERE customer = :customer ORDER BY created_at DESC LIMIT 10")
                .param("customer", customer)
                .query(Order.class)
                .list();
    }
}
