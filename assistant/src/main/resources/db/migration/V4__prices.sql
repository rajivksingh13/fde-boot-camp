-- Prices that changed after the menus were written. They come from the order service, through Kafka.
-- DocumentLoader writes them into the passages, so a restart doesn't bring back an old price.
CREATE TABLE assistant.prices (
    brand     text    NOT NULL,
    item      text    NOT NULL,
    price_inr integer NOT NULL,
    version   integer NOT NULL,
    PRIMARY KEY (brand, item)
);
