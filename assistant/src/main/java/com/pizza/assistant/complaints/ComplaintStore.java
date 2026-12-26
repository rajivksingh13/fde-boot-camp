package com.pizza.assistant.complaints;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ComplaintStore {

    private final JdbcClient db;

    public ComplaintStore(JdbcClient db) {
        this.db = db;
    }

    public boolean contains(String id) {
        return db.sql("SELECT count(*) FROM assistant.complaints WHERE id = :id").param("id", id).query(Integer.class).single() > 0;
    }

    /** The same ID a second time changes nothing. */
    public void save(ComplaintMessage complaint, ComplaintSorter.Verdict verdict) {
        db.sql("""
                        INSERT INTO assistant.complaints (id, brand, customer, text, urgency, sure, sorted_by)
                        VALUES (:id, :brand, :customer, :text, :urgency, :sure, :by)
                        ON CONFLICT (id) DO NOTHING
                        """)
                .param("id", complaint.id())
                .param("brand", complaint.brand())
                .param("customer", complaint.customer())
                .param("text", complaint.text())
                .param("urgency", verdict.urgency().name())
                .param("sure", verdict.sure())
                .param("by", verdict.sortedBy())
                .update();
    }

    /** Urgent ones first, and the oldest of them at the top. */
    public List<Complaint> findAll(String brand) {
        return db.sql("""
                        SELECT id, customer, text, urgency, sure, sorted_by FROM assistant.complaints WHERE brand = :brand
                        ORDER BY CASE urgency WHEN 'URGENT' THEN 1 WHEN 'REVIEW' THEN 2 ELSE 3 END, sorted_at LIMIT 100
                        """)
                .param("brand", brand)
                .query(Complaint.class)
                .list();
    }

    /** @return false if this brand has no such complaint */
    public boolean decide(String id, String brand, Urgency urgency, String manager) {
        return db.sql("UPDATE assistant.complaints SET urgency = :urgency, sorted_by = :manager WHERE id = :id AND brand = :brand")
                .param("urgency", urgency.name())
                .param("manager", manager)
                .param("id", id)
                .param("brand", brand)
                .update() == 1;
    }
}
