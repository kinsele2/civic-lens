CREATE TYPE source_type AS ENUM ('etenders', 'afs', 'cag');

CREATE TABLE actual_spend (
    id                 BIGSERIAL PRIMARY KEY,
    contract_award_id  BIGINT         NOT NULL REFERENCES contract_awards(id),
    actual_amount      NUMERIC(15,2),
    actual_end_date    DATE,
    variance_amount    NUMERIC(15,2),
    variance_pct       NUMERIC(7,4),
    source_ref         VARCHAR(500),
    source_type        source_type    NOT NULL,
    match_confidence   NUMERIC(4,3)   NOT NULL DEFAULT 0.000
);

CREATE INDEX idx_actual_spend_contract ON actual_spend(contract_award_id);
