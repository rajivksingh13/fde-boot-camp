package com.pizza.assistant.documents;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import com.pizza.assistant.brand.Brands;
import com.pizza.assistant.prices.PriceStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads the files in resources/knowledge/{brand}/{public or staff} at every start.
 * Change a file, restart, and the assistant knows it.
 */
@Component
@Order(1)
public class DocumentLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DocumentLoader.class);

    private final JdbcClient db;
    private final Brands brands;
    private final PriceStore prices;

    public DocumentLoader(JdbcClient db, Brands brands, PriceStore prices) {
        this.db = db;
        this.brands = brands;
        this.prices = prices;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        // If two copies start at the same moment, the second one waits here. Otherwise each passage would be stored twice.
        db.sql("LOCK TABLE assistant.passages IN EXCLUSIVE MODE").update();
        db.sql("DELETE FROM assistant.passages").update();
        for (String brand : brands.ids()) {
            int count = load(brand, "public") + load(brand, "staff");
            log.info("Loaded {} passages for {}", count, brand);
        }
        prices.writeIntoPassages(); // the files have the prices of the first day
    }

    private int load(String brand, String audience) throws IOException {
        Resource[] files = new PathMatchingResourcePatternResolver()
                .getResources("classpath:knowledge/" + brand + "/" + audience + "/*.md");
        int count = 0;
        for (Resource file : files) {
            String markdown = file.getContentAsString(StandardCharsets.UTF_8);
            for (Passage passage : Splitter.split(file.getFilename(), markdown)) {
                db.sql("""
                                INSERT INTO assistant.passages (brand, audience, source, title, text)
                                VALUES (:brand, :audience, :source, :title, :text)
                                """)
                        .param("brand", brand)
                        .param("audience", audience)
                        .param("source", passage.source())
                        .param("title", passage.title())
                        .param("text", passage.text())
                        .update();
                count++;
            }
        }
        return count;
    }
}
