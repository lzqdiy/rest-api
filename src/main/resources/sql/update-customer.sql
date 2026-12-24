UPDATE customers SET name = COALESCE(?, name), address = COALESCE(?, address)
WHERE customer_id = ?
RETURNING customer_id, name, address
