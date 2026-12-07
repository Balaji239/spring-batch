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