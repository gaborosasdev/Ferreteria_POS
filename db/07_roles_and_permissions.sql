SET search_path TO hardware_store, public, extensions;

-- IMPORTANTE: cambien las contraseñas de ejemplo antes de ejecutar este archivo
-- y no suban al repositorio una versión con contraseñas reales.

-- 1. Usuarios de base de datos
CREATE ROLE hardware_store_app LOGIN PASSWORD 'CHANGE_ME_long_app_password';
CREATE ROLE hardware_store_bot LOGIN PASSWORD 'CHANGE_ME_long_bot_password';

-- 2. Nadie ejecuta funciones salvo a quien se le otorgue
REVOKE EXECUTE ON ALL FUNCTIONS IN SCHEMA hardware_store FROM PUBLIC;

-- 3. Backend: lectura y escritura de datos
GRANT USAGE ON SCHEMA hardware_store TO hardware_store_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA hardware_store TO hardware_store_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA hardware_store TO hardware_store_app;
GRANT EXECUTE ON FUNCTION register_sale(BIGINT, BIGINT, payment_method, JSONB) TO hardware_store_app;
GRANT EXECUTE ON FUNCTION cancel_sale(BIGINT) TO hardware_store_app;

-- 4. Chatbot: solo el catálogo
GRANT USAGE ON SCHEMA hardware_store TO hardware_store_bot;
GRANT SELECT ON v_product_catalog TO hardware_store_bot;

-- 5. Que ambos encuentren las tablas sin escribir 'hardware_store.' en cada consulta
ALTER ROLE hardware_store_app SET search_path = hardware_store, public;
ALTER ROLE hardware_store_bot SET search_path = hardware_store, public;
