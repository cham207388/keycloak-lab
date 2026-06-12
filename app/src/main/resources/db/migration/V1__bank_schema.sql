CREATE TABLE accounts (
    id              UUID PRIMARY KEY,
    account_number  VARCHAR(10)  NOT NULL UNIQUE,
    owner_subject   VARCHAR(255) NOT NULL,
    owner_username  VARCHAR(255) NOT NULL,
    type            VARCHAR(20)  NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    balance         NUMERIC(19, 2) NOT NULL DEFAULT 0,
    currency        VARCHAR(3)   NOT NULL DEFAULT 'USD',
    version         BIGINT       NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_accounts_balance_non_negative CHECK (balance >= 0)
);

CREATE INDEX idx_accounts_owner_subject ON accounts (owner_subject);
CREATE INDEX idx_accounts_owner_username ON accounts (owner_username);
CREATE INDEX idx_accounts_status ON accounts (status);

CREATE TABLE transactions (
    id              UUID PRIMARY KEY,
    account_id      UUID         NOT NULL REFERENCES accounts (id),
    type            VARCHAR(30)  NOT NULL,
    amount          NUMERIC(19, 2) NOT NULL,
    balance_after   NUMERIC(19, 2) NOT NULL,
    counterparty    VARCHAR(255),
    reference_id    UUID,
    memo            VARCHAR(500),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_transactions_account_id ON transactions (account_id);
CREATE INDEX idx_transactions_reference_id ON transactions (reference_id);
CREATE INDEX idx_transactions_created_at ON transactions (created_at DESC);
