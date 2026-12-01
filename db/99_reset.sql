-- SOLO PARA DESARROLLO: borra todo el esquema y sus datos.
-- No borra los roles hardware_store_app y hardware_store_bot (son de toda la instancia).
-- No borra la extensión pg_trgm (vive en public).
DROP SCHEMA IF EXISTS hardware_store CASCADE;
