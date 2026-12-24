INSERT INTO customers (customer_id, name, address)
VALUES ('C001', '山田太郎', '東京都新宿区西新宿1-1-1')
ON CONFLICT (customer_id) DO NOTHING;

INSERT INTO contracts (contract_id, customer_id, plan, status)
VALUES ('K001', 'C001', 'スタンダード', '契約中')
ON CONFLICT (contract_id) DO NOTHING;
