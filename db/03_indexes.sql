SET search_path TO hardware_store, public, extensions;

-- Correos únicos sin importar mayúsculas (Juan@x.com = juan@x.com)
CREATE UNIQUE INDEX ux_app_user_email ON app_user (lower(email));
CREATE UNIQUE INDEX ux_customer_email ON customer (lower(email)) WHERE email IS NOT NULL;

-- Productos: llaves foráneas y búsqueda por nombre parcial
CREATE INDEX ix_product_category ON product (category_id);
CREATE INDEX ix_product_supplier ON product (supplier_id);
CREATE INDEX ix_product_name_trgm ON product USING gin (name public.gin_trgm_ops);
CREATE INDEX ix_product_active ON product (active) WHERE active;

-- Ventas: reportes por fecha, vendedor y cliente
CREATE INDEX ix_sale_date ON sale (sale_date);
CREATE INDEX ix_sale_user ON sale (user_id);
CREATE INDEX ix_sale_customer ON sale (customer_id);
CREATE INDEX ix_sale_detail_product ON sale_detail (product_id);
-- (sale_detail.sale_id ya está cubierto por el UNIQUE (sale_id, product_id))

-- Chat: últimos N mensajes de una conversación
CREATE INDEX ix_message_conversation_date ON message (conversation_id, created_at DESC);
CREATE INDEX ix_conversation_customer ON conversation (customer_id);
CREATE INDEX ix_conversation_status ON conversation (status) WHERE status <> 'closed';
