CREATE TABLE councils (
    id   BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(100) NOT NULL UNIQUE,
    nuts_code  VARCHAR(10),
    population INTEGER
);
