package com.pizza.order.prices;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PriceRepository {

    /** @param requestId the call that changed the price, or null */
    public record Waiting(PriceChange change, String requestId) {
    }

    private final JdbcClient db;

    public PriceRepository(JdbcClient db) {
        this.db = db;
    }

    public List<Price> findAll(String brand) {
        return db.sql("SELECT item, price_inr, sent FROM prices WHERE brand = :brand ORDER BY item")
                .param("brand", brand)
                .query(Price.class)
                .list();
    }

    /**
     * Stores the new price, and in the same step that the event still has to be sent. This pattern is called "outbox".
     *
     * @return false if this brand has no such item
     */
    public boolean change(String brand, String item, int priceInr, String staff, String requestId) {
        return db.sql("""
                        UPDATE prices SET price_inr = :price, version = version + 1, sent = false,
                                          changed_by = :staff, request_id = :request
                        WHERE brand = :brand AND item = :item
                        """)
                .param("price", priceInr)
                .param("staff", staff)
                .param("request", requestId)
                .param("brand", brand)
                .param("item", item)
                .update() == 1;
    }

    public List<Waiting> findWaiting() {
        return db.sql("SELECT brand, item, price_inr, version, request_id FROM prices WHERE NOT sent ORDER BY brand, item")
                .query((row, number) -> new Waiting(
                        new PriceChange(row.getString(1), row.getString(2), row.getInt(3), row.getInt(4)), row.getString(5)))
                .list();
    }

    /** Only this version. If somebody has changed the price again in the meantime, that change still waits. */
    public void markSent(PriceChange change) {
        db.sql("UPDATE prices SET sent = true WHERE brand = :brand AND item = :item AND version = :version")
                .param("brand", change.brand())
                .param("item", change.item())
                .param("version", change.version())
                .update();
    }
}
