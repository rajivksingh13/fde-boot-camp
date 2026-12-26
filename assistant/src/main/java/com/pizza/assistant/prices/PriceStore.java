package com.pizza.assistant.prices;

import com.pizza.assistant.documents.Documents;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Keeps the latest prices, and writes them into the passages that the search finds. */
@Repository
public class PriceStore {

    private final JdbcClient db;
    private final Documents documents;

    public PriceStore(JdbcClient db, Documents documents) {
        this.db = db;
        this.documents = documents;
    }

    /**
     * All or nothing. An old message, or one that arrives twice, changes nothing.
     *
     * @return the version that counts now. If it is higher than the one in the message, the message was old
     */
    @Transactional
    public int save(PriceChange change) {
        // The other copy may load its documents at this moment. One after the other, or it would write the old price.
        db.sql("LOCK TABLE assistant.passages IN EXCLUSIVE MODE").update();
        db.sql("""
                        INSERT INTO assistant.prices AS p (brand, item, price_inr, version)
                        VALUES (:brand, :item, :price, :version)
                        ON CONFLICT (brand, item) DO UPDATE SET price_inr = excluded.price_inr, version = excluded.version
                        WHERE p.version < excluded.version
                        """)
                .param("brand", change.brand())
                .param("item", change.item())
                .param("price", change.priceInr())
                .param("version", change.version())
                .update();
        writeIntoPassages();
        documents.refresh();
        return db.sql("SELECT version FROM assistant.prices WHERE brand = :brand AND item = :item")
                .param("brand", change.brand())
                .param("item", change.item())
                .query(Integer.class)
                .single();
    }

    /** The first price in the section with the name of the item, for example "300 rupees" below "## Farmhouse pizza". */
    public void writeIntoPassages() {
        db.sql("""
                        UPDATE assistant.passages d
                        SET text = regexp_replace(d.text, '[0-9]+ rupees', p.price_inr || ' rupees')
                        FROM assistant.prices p
                        WHERE d.brand = p.brand AND d.title = p.item AND d.audience = 'public'
                        """)
                .update();
    }
}
