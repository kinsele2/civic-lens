CREATE TYPE contract_status AS ENUM ('active', 'complete', 'overrun', 'planned', 'abandoned');

CREATE TABLE contract_awards (
    id                  BIGSERIAL PRIMARY KEY,
    council_id          BIGINT         NOT NULL REFERENCES councils(id),
    category_id         BIGINT         REFERENCES categories(id),
    etenders_notice_id  VARCHAR(100)   NOT NULL UNIQUE,
    title               TEXT           NOT NULL,
    description         TEXT,
    contractor_name     VARCHAR(500),
    company_reg         VARCHAR(50),
    awarded_amount      NUMERIC(15,2),
    award_date          DATE,
    start_date          DATE,
    planned_end_date    DATE,
    bids_received       SMALLINT,
    lowest_bid          NUMERIC(15,2),
    highest_bid         NUMERIC(15,2),
    cpv_codes           VARCHAR(10)[],
    is_sme              BOOLEAN,
    status              contract_status NOT NULL DEFAULT 'active'
);

CREATE INDEX idx_contract_awards_council ON contract_awards(council_id);
CREATE INDEX idx_contract_awards_category ON contract_awards(category_id);
CREATE INDEX idx_contract_awards_award_date ON contract_awards(award_date);
