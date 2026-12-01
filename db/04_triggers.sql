SET search_path TO hardware_store, public, extensions;

-- Actualiza updated_at en cada UPDATE
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    NEW.updated_at := now();
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_app_user_updated     BEFORE UPDATE ON app_user     FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_category_updated     BEFORE UPDATE ON category     FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_supplier_updated     BEFORE UPDATE ON supplier     FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_product_updated      BEFORE UPDATE ON product      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_customer_updated     BEFORE UPDATE ON customer     FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_conversation_updated BEFORE UPDATE ON conversation FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- Cada mensaje nuevo actualiza la fecha de su conversación
CREATE OR REPLACE FUNCTION touch_conversation()
RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    UPDATE conversation SET updated_at = now() WHERE id = NEW.conversation_id;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_message_touch_conversation
    AFTER INSERT ON message
    FOR EACH ROW EXECUTE FUNCTION touch_conversation();
