-- 09_stock_movement.sql
-- Historial de movimientos de inventario. Ejecutar con el rol administrador (ferreteria_owner).
-- Después de este script, register_sale y cancel_sale registran cada cambio de stock.
SET search_path TO hardware_store, public, extensions;

BEGIN;

-- 1. Tipo de movimiento
CREATE TYPE stock_movement_type AS ENUM ('initial', 'purchase', 'sale', 'sale_cancel', 'adjustment');

-- 2. Tabla (cantidad con signo: negativa = sale del almacén, positiva = entra)
CREATE TABLE stock_movement (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id    BIGINT        NOT NULL REFERENCES product (id) ON DELETE RESTRICT,
    movement_type stock_movement_type NOT NULL,
    quantity      NUMERIC(12,3) NOT NULL CHECK (quantity <> 0),
    stock_after   NUMERIC(12,3),               -- NULL en los movimientos reconstruidos del historial
    reason        VARCHAR(255),
    sale_id       BIGINT REFERENCES sale (id) ON DELETE RESTRICT,
    user_id       BIGINT REFERENCES app_user (id) ON DELETE SET NULL,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT chk_stock_movement_sale
        CHECK ((movement_type IN ('sale', 'sale_cancel')) = (sale_id IS NOT NULL))
);

CREATE INDEX ix_stock_movement_product_created ON stock_movement (product_id, created_at DESC);
CREATE INDEX ix_stock_movement_sale            ON stock_movement (sale_id) WHERE sale_id IS NOT NULL;

-- 3. Reconstruir el historial de lo que ya existe, para que la suma de movimientos = stock actual
--    (las ventas canceladas no se reconstruyen: su efecto neto sobre el stock es cero)
INSERT INTO stock_movement (product_id, movement_type, quantity, stock_after, reason, created_at)
SELECT p.id, 'initial', p.stock + COALESCE(s.sold, 0), p.stock + COALESCE(s.sold, 0),
       'Existencia inicial', p.created_at
FROM product p
LEFT JOIN (
    SELECT d.product_id, SUM(d.quantity) AS sold
    FROM sale_detail d
    JOIN sale sa ON sa.id = d.sale_id AND sa.status = 'completed'
    GROUP BY d.product_id
) s ON s.product_id = p.id
WHERE p.stock + COALESCE(s.sold, 0) > 0;

INSERT INTO stock_movement (product_id, movement_type, quantity, reason, sale_id, user_id, created_at)
SELECT d.product_id, 'sale', -d.quantity, 'Reconstruido del historial', sa.id, sa.user_id, sa.sale_date
FROM sale_detail d
JOIN sale sa ON sa.id = d.sale_id AND sa.status = 'completed';

-- 4. register_sale: igual que antes, pero ahora registra el movimiento
CREATE OR REPLACE FUNCTION register_sale(
    p_user_id        BIGINT,
    p_customer_id    BIGINT,
    p_payment_method payment_method,
    p_items          JSONB
)
RETURNS BIGINT
LANGUAGE plpgsql
SET search_path = hardware_store, public
AS $$
DECLARE
    v_sale_id BIGINT;
    v_item    RECORD;
    v_price   NUMERIC(10,2);
    v_stock   NUMERIC(12,3);
    v_total   NUMERIC(12,2) := 0;
BEGIN
    IF p_items IS NULL OR jsonb_typeof(p_items) <> 'array' OR jsonb_array_length(p_items) = 0 THEN
        RAISE EXCEPTION 'La venta no tiene productos';
    END IF;

    PERFORM 1 FROM app_user
    WHERE id = p_user_id AND active AND role IN ('seller', 'admin');
    IF NOT FOUND THEN
        RAISE EXCEPTION 'El usuario % no puede registrar ventas', p_user_id;
    END IF;

    INSERT INTO sale (user_id, customer_id, payment_method, total)
    VALUES (p_user_id, p_customer_id, p_payment_method, 0)
    RETURNING id INTO v_sale_id;

    FOR v_item IN
        SELECT (e ->> 'product_id')::BIGINT       AS product_id,
               SUM((e ->> 'quantity')::NUMERIC)   AS quantity
        FROM jsonb_array_elements(p_items) AS e
        GROUP BY 1
        ORDER BY 1
    LOOP
        IF v_item.quantity IS NULL OR v_item.quantity <= 0 THEN
            RAISE EXCEPTION 'Cantidad inválida para el producto %', v_item.product_id;
        END IF;

        SELECT price, stock INTO v_price, v_stock
        FROM product
        WHERE id = v_item.product_id AND active
        FOR UPDATE;

        IF NOT FOUND THEN
            RAISE EXCEPTION 'El producto % no existe o está inactivo', v_item.product_id;
        END IF;

        IF v_stock < v_item.quantity THEN
            RAISE EXCEPTION 'Stock insuficiente para el producto % (disponible: %, solicitado: %)',
                v_item.product_id, v_stock, v_item.quantity;
        END IF;

        UPDATE product SET stock = stock - v_item.quantity WHERE id = v_item.product_id;

        INSERT INTO sale_detail (sale_id, product_id, quantity, unit_price)
        VALUES (v_sale_id, v_item.product_id, v_item.quantity, v_price);

        INSERT INTO stock_movement (product_id, movement_type, quantity, stock_after, sale_id, user_id)
        VALUES (v_item.product_id, 'sale', -v_item.quantity, v_stock - v_item.quantity, v_sale_id, p_user_id);

        v_total := v_total + round(v_item.quantity * v_price, 2);
    END LOOP;

    UPDATE sale SET total = v_total WHERE id = v_sale_id;
    RETURN v_sale_id;
END;
$$;

-- 5. cancel_sale: ahora recibe quién cancela (opcional) y registra los movimientos
DROP FUNCTION IF EXISTS cancel_sale(BIGINT);

CREATE OR REPLACE FUNCTION cancel_sale(p_sale_id BIGINT, p_user_id BIGINT DEFAULT NULL)
RETURNS VOID
LANGUAGE plpgsql
SET search_path = hardware_store, public
AS $$
BEGIN
    PERFORM 1 FROM sale
    WHERE id = p_sale_id AND status = 'completed'
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'La venta % no existe o ya está cancelada', p_sale_id;
    END IF;

    -- Bloquea los productos en orden de id (igual que register_sale) para evitar bloqueos mutuos
    PERFORM 1 FROM product
    WHERE id IN (SELECT product_id FROM sale_detail WHERE sale_id = p_sale_id)
    ORDER BY id
    FOR UPDATE;

    WITH restored AS (
        UPDATE product p
        SET stock = p.stock + d.quantity
        FROM sale_detail d
        WHERE d.sale_id = p_sale_id AND d.product_id = p.id
        RETURNING p.id AS product_id, d.quantity AS quantity, p.stock AS stock_after
    )
    INSERT INTO stock_movement (product_id, movement_type, quantity, stock_after, sale_id, user_id)
    SELECT product_id, 'sale_cancel', quantity, stock_after, p_sale_id, p_user_id
    FROM restored;

    UPDATE sale SET status = 'cancelled' WHERE id = p_sale_id;
END;
$$;

-- 6. adjust_stock: compras al proveedor y ajustes manuales (conteo físico, merma, etc.)
--    p_quantity con signo: positivo suma, negativo resta. Devuelve el stock resultante.
CREATE OR REPLACE FUNCTION adjust_stock(
    p_user_id    BIGINT,
    p_product_id BIGINT,
    p_quantity   NUMERIC,
    p_type       stock_movement_type,
    p_reason     TEXT DEFAULT NULL
)
RETURNS NUMERIC
LANGUAGE plpgsql
SET search_path = hardware_store, public
AS $$
DECLARE
    v_stock NUMERIC(12,3);
    v_qty   NUMERIC(12,3) := round(p_quantity, 3);
BEGIN
    IF p_type NOT IN ('purchase', 'adjustment') THEN
        RAISE EXCEPTION 'Tipo de movimiento no permitido: %', p_type;
    END IF;
    IF v_qty IS NULL OR v_qty = 0 THEN
        RAISE EXCEPTION 'La cantidad no puede ser cero';
    END IF;
    IF p_type = 'purchase' AND v_qty < 0 THEN
        RAISE EXCEPTION 'Una compra debe tener cantidad positiva';
    END IF;
    IF p_type = 'adjustment' AND (p_reason IS NULL OR length(trim(p_reason)) = 0) THEN
        RAISE EXCEPTION 'Un ajuste necesita un motivo';
    END IF;

    PERFORM 1 FROM app_user
    WHERE id = p_user_id AND active AND role IN ('seller', 'admin');
    IF NOT FOUND THEN
        RAISE EXCEPTION 'El usuario % no puede modificar inventario', p_user_id;
    END IF;

    SELECT stock INTO v_stock FROM product WHERE id = p_product_id FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'El producto % no existe', p_product_id;
    END IF;

    IF v_stock + v_qty < 0 THEN
        RAISE EXCEPTION 'El movimiento dejaría el stock en negativo (actual: %, movimiento: %)', v_stock, v_qty;
    END IF;

    UPDATE product SET stock = v_stock + v_qty WHERE id = p_product_id;

    INSERT INTO stock_movement (product_id, movement_type, quantity, stock_after, reason, user_id)
    VALUES (p_product_id, p_type, v_qty, v_stock + v_qty, left(p_reason, 255), p_user_id);

    RETURN v_stock + v_qty;
END;
$$;

-- 7. Permisos (los GRANT anteriores no cubren objetos nuevos)
REVOKE EXECUTE ON FUNCTION cancel_sale(BIGINT, BIGINT) FROM PUBLIC;
REVOKE EXECUTE ON FUNCTION adjust_stock(BIGINT, BIGINT, NUMERIC, stock_movement_type, TEXT) FROM PUBLIC;

GRANT SELECT, INSERT ON stock_movement TO hardware_store_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA hardware_store TO hardware_store_app;
GRANT EXECUTE ON FUNCTION cancel_sale(BIGINT, BIGINT) TO hardware_store_app;
GRANT EXECUTE ON FUNCTION adjust_stock(BIGINT, BIGINT, NUMERIC, stock_movement_type, TEXT) TO hardware_store_app;

COMMIT;
