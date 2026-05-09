CREATE TABLE categories (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    slug       VARCHAR(100) NOT NULL UNIQUE,
    cpv_prefix VARCHAR(10),
    icon       VARCHAR(50),
    colour_hex VARCHAR(7)
);
