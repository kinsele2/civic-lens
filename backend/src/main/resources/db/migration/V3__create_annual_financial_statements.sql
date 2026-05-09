CREATE TABLE annual_financial_statements (
    id               BIGSERIAL PRIMARY KEY,
    council_id       BIGINT        NOT NULL REFERENCES councils(id),
    category_id      BIGINT        NOT NULL REFERENCES categories(id),
    year             SMALLINT      NOT NULL,
    budgeted_amount  NUMERIC(15,2) NOT NULL,
    actual_amount    NUMERIC(15,2) NOT NULL,
    source_ref       VARCHAR(500),
    UNIQUE (council_id, category_id, year)
);
