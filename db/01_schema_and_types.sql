-- Esquema propio del sistema
CREATE SCHEMA IF NOT EXISTS hardware_store;

-- 'extensions' existe en algunos proveedores (Supabase); si no existe, se ignora
SET search_path TO hardware_store, public, extensions;

-- Búsqueda de productos por texto parcial ("tala" encuentra "Taladro")
-- SCHEMA public: si no se indica, se instala en hardware_store por el search_path
CREATE EXTENSION IF NOT EXISTS pg_trgm SCHEMA public;

-- Tipos de valores fijos
CREATE TYPE user_role AS ENUM ('admin', 'seller', 'customer');
CREATE TYPE payment_method AS ENUM ('cash', 'card', 'transfer');
CREATE TYPE sale_status AS ENUM ('completed', 'cancelled');
CREATE TYPE conversation_status AS ENUM ('open', 'transferred', 'closed');
CREATE TYPE message_role AS ENUM ('customer', 'bot', 'seller');
