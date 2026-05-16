CREATE TABLE items (
    id SERIAL PRIMARY KEY,
    item_key VARCHAR(100) UNIQUE NOT NULL,
    item_value TEXT NOT NULL
);

INSERT INTO items (item_key, item_value)
SELECT 'key-' || g, 'value-' || g
FROM generate_series(1, 1000) AS g;
