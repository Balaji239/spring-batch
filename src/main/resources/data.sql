CREATE TABLE orders (
                        id            BIGSERIAL PRIMARY KEY,
                        order_number  VARCHAR(30)   NOT NULL UNIQUE,
                        customer_name VARCHAR(100)  NOT NULL,
                        order_date    DATE          NOT NULL,
                        status        VARCHAR(20)   NOT NULL,   -- NEW, SHIPPED, CANCELLED
                        quantity      INT,
                        unit_price    NUMERIC(10,2),
                        reported      BOOLEAN       NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_orders_date_reported ON orders (order_date, reported);

INSERT INTO orders (order_number, customer_name, order_date, status, quantity, unit_price)
SELECT 'ORD-' || to_char(days.d, 'YYYYMMDD') || '-' || lpad(n::text, 4, '0'),
       'Customer ' || (1 + (n * 7) % 12),
       days.d,
       CASE WHEN n % 8 = 0 THEN 'CANCELLED'
            WHEN n % 3 = 0 THEN 'SHIPPED'
            ELSE 'NEW' END,
       1 + (n % 5),
       ((5 + (n * 13) % 95) + 0.99)::numeric(10,2)
FROM (VALUES (DATE '2026-12-05', 15), (DATE '2026-12-06', 40)) AS days(d, cnt)
         CROSS JOIN LATERAL generate_series(1, days.cnt) AS n;

INSERT INTO orders (order_number, customer_name, order_date, status, quantity, unit_price) VALUES
    ('ORD-20261207-0001', 'Customer 1',  '2026-12-07', 'NEW',        2, 19.99),
    ('ORD-20261207-0002', 'Customer 2',  '2026-12-07', 'SHIPPED',    1, 45.50),
    ('ORD-20261207-0003', 'Customer 3',  '2026-12-07', 'NEW',        4, 12.00),
    ('ORD-20261207-0004', 'Customer 4',  '2026-12-07', 'NEW',     NULL, 30.00),  -- bad: no quantity
    ('ORD-20261207-0005', 'Customer 5',  '2026-12-07', 'NEW',        3,  8.25),
    ('ORD-20261207-0006', 'Customer 6',  '2026-12-07', 'CANCELLED',  1, 99.00),
    ('ORD-20261207-0007', 'Customer 7',  '2026-12-07', 'NEW',       -3, 15.00),  -- bad: negative quantity
    ('ORD-20261207-0008', 'Customer 8',  '2026-12-07', 'SHIPPED',    2, 22.40),
    ('ORD-20261207-0009', 'Customer 9',  '2026-12-07', 'NEW',        5,  6.99),
    ('ORD-20261207-0010', 'Customer 10', '2026-12-07', 'NEW',        1, 74.00),
    ('ORD-20261207-0011', 'Customer 11', '2026-12-07', 'NEW',        2, NULL),   -- bad: no price
    ('ORD-20261207-0012', 'Customer 12', '2026-12-07', 'SHIPPED',    1, 13.50);

INSERT INTO orders (order_number, customer_name, order_date, status, quantity, unit_price) VALUES
   ('ORD-20261208-0001', 'Customer 1', '2026-12-08', 'NEW',     2, 19.99),
   ('ORD-20261208-0002', 'Customer 2', '2026-12-08', 'SHIPPED', 1, 45.50),
   ('ORD-20261208-0003', 'Customer 3', '2026-12-08', 'NEW',     4, 12.00),
   ('ORD-20261208-0004', 'Customer 4', '2026-12-08', 'NEW',     3,  8.25),
   ('ORD-20261208-0005', 'Customer 5', '2026-12-08', 'SHIPPED', 5,  6.99),
   ('ORD-20261208-0006', 'Customer 6', '2026-12-08', 'NEW',     2, 22.40);

SELECT
    bi.job_name,
    bi.job_instance_id,
    be.job_execution_id,
    be.status,
    be.exit_code,
    be.start_time,
    be.end_time,
    STRING_AGG(
            bp.parameter_name || '=' || bp.parameter_value,
            ', '
                ORDER BY bp.parameter_name
    ) AS job_params
FROM batch_job_instance bi
         JOIN batch_job_execution be
              ON bi.job_instance_id = be.job_instance_id
         LEFT JOIN batch_job_execution_params bp
                   ON be.job_execution_id = bp.job_execution_id
GROUP BY
    bi.job_name,
    bi.job_instance_id,
    be.job_execution_id,
    be.status,
    be.exit_code,
    be.start_time,
    be.end_time
ORDER BY be.job_execution_id DESC;

INSERT INTO orders (order_number, customer_name, order_date, status, quantity, unit_price)
SELECT 'ORD-20261220-' || lpad(n::text, 6, '0'),
       'Customer ' || (1 + n % 500),
       DATE '2026-12-20',
       CASE WHEN n % 10 = 0 THEN 'CANCELLED' WHEN n % 3 = 0 THEN 'SHIPPED' ELSE 'NEW' END,
       1 + (n % 5),
       ((5 + (n * 13) % 95) + 0.99)::numeric(10,2)
FROM generate_series(1, 300000) AS n;

INSERT INTO orders (order_number, customer_name, order_date, status, quantity, unit_price)
SELECT replace(order_number, '20261220', '20261221'), customer_name, DATE '2026-12-21', status, quantity, unit_price
FROM orders WHERE order_date = '2026-12-20';