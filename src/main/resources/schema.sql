-- Trades Table
CREATE TABLE IF NOT EXISTS trades (
    trade_id BIGINT PRIMARY KEY,
    account_id BIGINT NOT NULL,
    symbol VARCHAR(20) NOT NULL,
    quantity INT NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    side VARCHAR(4) NOT NULL,
    timestamp TIMESTAMP NOT NULL,
    status VARCHAR(20) NOT NULL,
    error_message VARCHAR(500),
    processed_at TIMESTAMP
);

-- Indexes (must be separate in H2)
CREATE INDEX IF NOT EXISTS idx_account_symbol
ON trades(account_id, symbol);

CREATE INDEX IF NOT EXISTS idx_timestamp
ON trades(timestamp);

-- Positions Table
CREATE TABLE IF NOT EXISTS positions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_id BIGINT NOT NULL,
    symbol VARCHAR(20) NOT NULL,
    quantity INT NOT NULL,
    avg_price DECIMAL(10, 2) NOT NULL,
    last_updated TIMESTAMP NOT NULL,
    UNIQUE (account_id, symbol)
);