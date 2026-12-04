SET search_path TO hardware_store, public, extensions;

-- Catálogo público: lo único que el chatbot puede consultar
CREATE OR REPLACE VIEW v_product_catalog AS
SELECT p.id,
       p.sku,
       p.name,
       p.description,
       p.price,
       p.stock,
       p.unit,
       c.name       AS category,
       (p.stock > 0) AS available
FROM product p
JOIN category c ON c.id = p.category_id
WHERE p.active;

-- Productos por resurtir
CREATE OR REPLACE VIEW v_low_stock AS
SELECT p.id, p.sku, p.name, p.stock, p.min_stock, p.unit,
       s.name AS supplier, s.phone AS supplier_phone
FROM product p
LEFT JOIN supplier s ON s.id = p.supplier_id
WHERE p.active AND p.stock <= p.min_stock
ORDER BY p.stock - p.min_stock;

-- Ventas por día (hora de la Ciudad de México)
CREATE OR REPLACE VIEW v_sales_daily AS
SELECT (sale_date AT TIME ZONE 'America/Mexico_City')::date AS day,
       COUNT(*)   AS sales,
       SUM(total) AS total
FROM sale
WHERE status = 'completed'
GROUP BY 1
ORDER BY 1 DESC;

-- Productos más vendidos
CREATE OR REPLACE VIEW v_top_products AS
SELECT p.id, p.sku, p.name,
       SUM(d.quantity) AS quantity_sold,
       SUM(d.subtotal) AS revenue
FROM sale_detail d
JOIN sale s    ON s.id = d.sale_id AND s.status = 'completed'
JOIN product p ON p.id = d.product_id
GROUP BY p.id, p.sku, p.name
ORDER BY revenue DESC;
