SET search_path TO hardware_store, public, extensions;

-- Registra una venta completa.
-- p_items: '[{"product_id": 1, "quantity": 2}, {"product_id": 5, "quantity": 1.5}]'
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

        v_total := v_total + round(v_item.quantity * v_price, 2);
    END LOOP;

    UPDATE sale SET total = v_total WHERE id = v_sale_id;
    RETURN v_sale_id;
END;
$$;

-- Cancela una venta y devuelve el stock
CREATE OR REPLACE FUNCTION cancel_sale(p_sale_id BIGINT)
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

    UPDATE product p
    SET stock = p.stock + d.quantity
    FROM sale_detail d
    WHERE d.sale_id = p_sale_id AND d.product_id = p.id;

    UPDATE sale SET status = 'cancelled' WHERE id = p_sale_id;
END;
$$;
