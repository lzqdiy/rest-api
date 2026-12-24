INSERT INTO customers (customer_id, name, address) VALUES (?, ?, ?)
ON CONFLICT (customer_id) DO NOTHING
RETURNING customer_id, name, address
