SET search_path TO hardware_store, public, extensions;

-- Usuarios (hash temporal; se reemplaza desde el backend con bcrypt)
INSERT INTO app_user (name, email, password_hash, role) VALUES
  ('Administrador', 'admin@hardware-store.test',    'PENDING_BCRYPT_HASH', 'admin'),
  ('Vendedor Uno',  'seller@hardware-store.test',   'PENDING_BCRYPT_HASH', 'seller'),
  ('Cliente Demo',  'customer@hardware-store.test', 'PENDING_BCRYPT_HASH', 'customer');

-- Categorías
INSERT INTO category (name, description) VALUES
  ('Herramientas', 'Manuales y eléctricas'),
  ('Eléctrico',    'Cable, contactos, apagadores'),
  ('Plomería',     'Tubería, conexiones, llaves'),
  ('Pinturas',     'Vinílicas, esmaltes, brochas'),
  ('Tornillería',  'Tornillos, clavos, taquetes');

-- Proveedores
INSERT INTO supplier (name, phone, email) VALUES
  ('Distribuidora Truper Centro', '5550000001', 'sales@supplier1.test'),
  ('Eléctrica del Valle',         '5550000002', 'orders@supplier2.test'),
  ('Pinturas y Acabados MX',      '5550000003', 'contact@supplier3.test');

-- Productos (se buscan categoría y proveedor por nombre para no depender de los id)
INSERT INTO product (sku, name, description, price, cost, stock, min_stock, unit, category_id, supplier_id)
SELECT v.sku, v.name, v.description, v.price, v.cost, v.stock, v.min_stock, v.unit, c.id, s.id
FROM (VALUES
  ('HER-001', 'Taladro percutor 1/2" 600 W',   'Incluye maletín',          1299.00, 950.00,  8, 3, 'piece', 'Herramientas', 'Distribuidora Truper Centro'),
  ('HER-002', 'Martillo de uña 16 oz',         'Mango de fibra de vidrio',  189.00, 120.00, 25, 5, 'piece', 'Herramientas', 'Distribuidora Truper Centro'),
  ('ELE-001', 'Cable THW calibre 12',          'Cobre, color negro',         14.50,   9.80, 300, 100, 'meter', 'Eléctrico', 'Eléctrica del Valle'),
  ('ELE-002', 'Contacto doble polarizado',     'Color blanco',               45.00,  28.00, 40, 10, 'piece', 'Eléctrico', 'Eléctrica del Valle'),
  ('PLO-001', 'Tubo PVC hidráulico 1/2"',      'Tramo de 6 m',               89.00,  60.00, 30, 10, 'piece', 'Plomería', NULL),
  ('PIN-001', 'Pintura vinílica blanca 19 L',  'Interior y exterior',      1150.00, 820.00,  6, 4, 'piece', 'Pinturas', 'Pinturas y Acabados MX'),
  ('TOR-001', 'Clavo estándar 2 1/2"',         'A granel',                   48.00,  30.00, 20,  5, 'kg',    'Tornillería', NULL),
  ('TOR-002', 'Pija para tablaroca 1" (100 pz)', 'Punta broca',              65.00,  40.00,  2,  5, 'piece', 'Tornillería', NULL)
) AS v(sku, name, description, price, cost, stock, min_stock, unit, category_name, supplier_name)
JOIN category c      ON c.name = v.category_name
LEFT JOIN supplier s ON s.name = v.supplier_name;

-- Clientes
INSERT INTO customer (name, phone, email, user_id) VALUES
  ('Público en general', NULL, NULL, NULL),
  ('Cliente Demo', '5551112233', 'customer@hardware-store.test',
     (SELECT id FROM app_user WHERE email = 'customer@hardware-store.test'));

-- Una venta de prueba usando la función
SELECT register_sale(
  (SELECT id FROM app_user WHERE email = 'seller@hardware-store.test'),
  (SELECT id FROM customer WHERE name = 'Público en general'),
  'cash',
  jsonb_build_array(
    jsonb_build_object('product_id', (SELECT id FROM product WHERE sku = 'HER-002'), 'quantity', 1),
    jsonb_build_object('product_id', (SELECT id FROM product WHERE sku = 'ELE-001'), 'quantity', 12.5),
    jsonb_build_object('product_id', (SELECT id FROM product WHERE sku = 'TOR-001'), 'quantity', 0.75)
  )
);

-- Una conversación de prueba con el chatbot
WITH conv AS (
  INSERT INTO conversation (customer_id)
  VALUES ((SELECT id FROM customer WHERE name = 'Cliente Demo'))
  RETURNING id
)
INSERT INTO message (conversation_id, role, content, metadata)
SELECT conv.id, m.role::message_role, m.content, m.metadata::jsonb
FROM conv, (VALUES
  (1, 'customer', '¿Tienen taladro percutor?', '{}'),
  (2, 'bot',      'Sí, tenemos el Taladro percutor 1/2" 600 W a $1,299.00, con 8 piezas disponibles.',
                  '{"tool": "search_product", "product_skus": ["HER-001"]}'),
  (3, 'customer', '¿Y cable calibre 12?', '{}')
) AS m(n, role, content, metadata)
ORDER BY m.n;
