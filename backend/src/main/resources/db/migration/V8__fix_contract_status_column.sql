ALTER TABLE contract_awards ALTER COLUMN status DROP DEFAULT;
ALTER TABLE contract_awards ALTER COLUMN status TYPE VARCHAR(20) USING status::text;
ALTER TABLE contract_awards ALTER COLUMN status SET DEFAULT 'ACTIVE';
DROP TYPE contract_status;
