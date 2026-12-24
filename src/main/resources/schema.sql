CREATE TABLE IF NOT EXISTS customers (
    customer_id text PRIMARY KEY,
    name text NOT NULL,
    address varchar(200) NOT NULL
);

CREATE TABLE IF NOT EXISTS contracts (
    contract_id text PRIMARY KEY,
    customer_id text NOT NULL REFERENCES customers(customer_id),
    plan text NOT NULL,
    status text NOT NULL
);
