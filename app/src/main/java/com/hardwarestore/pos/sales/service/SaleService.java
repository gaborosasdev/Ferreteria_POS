package com.hardwarestore.pos.sales.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hardwarestore.pos.chat.repository.CustomerRepository;
import com.hardwarestore.pos.entity.AppUser;
import com.hardwarestore.pos.inventory.entity.Product;
import com.hardwarestore.pos.inventory.repository.ProductRepository;
import com.hardwarestore.pos.repository.AppUserRepository;
import com.hardwarestore.pos.sales.dto.CartLine;
import com.hardwarestore.pos.sales.dto.CartView;
import com.hardwarestore.pos.sales.dto.DaySummary;
import com.hardwarestore.pos.sales.dto.SaleLine;
import com.hardwarestore.pos.sales.dto.SaleRow;

@Service
public class SaleService {

    private static final ZoneId MX = ZoneId.of("America/Mexico_City");

    public static final Map<String, String> PAYMENT_LABELS = paymentLabels();

    private static Map<String, String> paymentLabels() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("cash", "Efectivo");
        m.put("card", "Tarjeta");
        m.put("transfer", "Transferencia");
        return m;
    }

    private static final String SALE_SELECT =
            "SELECT s.id, s.sale_date, COALESCE(c.name, '—') AS customer_name, u.name AS seller_name, "
          + "       CAST(s.payment_method AS text) AS payment_method, CAST(s.status AS text) AS status, s.total "
          + "FROM hardware_store.sale s "
          + "JOIN hardware_store.app_user u ON u.id = s.user_id "
          + "LEFT JOIN hardware_store.customer c ON c.id = s.customer_id ";

    private final JdbcTemplate jdbc;
    private final ProductRepository products;
    private final AppUserRepository users;
    private final CustomerRepository customers;

    public SaleService(JdbcTemplate jdbc, ProductRepository products, AppUserRepository users,
                       CustomerRepository customers) {
        this.jdbc = jdbc;
        this.products = products;
        this.users = users;
        this.customers = customers;
    }

    // ---------- carrito (vive en la sesión; aquí solo se valida y se calcula) ----------

    @Transactional(readOnly = true)
    public void addToCart(Map<Long, BigDecimal> cart, Long productId, BigDecimal quantity) {
        if (productId == null || quantity == null) {
            throw new IllegalArgumentException("Indica el producto y la cantidad.");
        }
        BigDecimal qty = quantity.setScale(3, RoundingMode.HALF_UP);
        if (qty.signum() <= 0 || qty.compareTo(new BigDecimal("999999")) > 0) {
            throw new IllegalArgumentException("Cantidad inválida.");
        }
        Product p = products.findById(productId).filter(Product::isActive)
                .orElseThrow(() -> new IllegalArgumentException("El producto no existe o está inactivo."));

        BigDecimal wanted = cart.getOrDefault(productId, BigDecimal.ZERO).add(qty);
        if (wanted.compareTo(p.getStock()) > 0) {
            throw new IllegalArgumentException("Solo hay " + p.getStock().stripTrailingZeros().toPlainString()
                    + " " + p.getUnit() + " disponibles de " + p.getName() + ".");
        }
        cart.put(productId, wanted);
    }

    /** Resta una unidad; si queda en cero o menos, quita el renglón. */
    public void decrease(Map<Long, BigDecimal> cart, Long productId) {
        BigDecimal current = cart.get(productId);
        if (current == null) {
            return;
        }
        BigDecimal left = current.subtract(BigDecimal.ONE);
        if (left.signum() <= 0) {
            cart.remove(productId);
        } else {
            cart.put(productId, left);
        }
    }

    /** Fija la cantidad exacta (0 o menos quita el renglón). Si no alcanza el stock, deja la cantidad anterior. */
    public void setQuantity(Map<Long, BigDecimal> cart, Long productId, BigDecimal quantity) {
        if (quantity == null || quantity.signum() <= 0) {
            cart.remove(productId);
            return;
        }
        BigDecimal previous = cart.remove(productId);
        try {
            addToCart(cart, productId, quantity);
        } catch (IllegalArgumentException ex) {
            if (previous != null) {
                cart.put(productId, previous);
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public CartView view(Map<Long, BigDecimal> cart) {
        if (cart.isEmpty()) {
            return new CartView(List.of(), BigDecimal.ZERO);
        }
        Map<Long, Product> byId = products.findAllById(cart.keySet()).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<CartLine> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, BigDecimal> e : cart.entrySet()) {
            Product p = byId.get(e.getKey());
            if (p == null) {
                continue;
            }
            // Mismo redondeo que la base de datos: round(cantidad * precio, 2)
            BigDecimal subtotal = e.getValue().multiply(p.getPrice()).setScale(2, RoundingMode.HALF_UP);
            lines.add(new CartLine(p.getId(), p.getSku(), p.getName(), p.getUnit(), e.getValue(), p.getPrice(), subtotal));
            total = total.add(subtotal);
        }
        return new CartView(lines, total);
    }

    // ---------- cobro ----------

    /** Registra la venta con register_sale (descuenta stock y deja los movimientos). Devuelve el id. */
    @Transactional
    public Long checkout(String userEmail, Map<Long, BigDecimal> cart, Long customerId, String paymentMethod) {
        if (cart.isEmpty()) {
            throw new IllegalArgumentException("El carrito está vacío.");
        }
        if (!PAYMENT_LABELS.containsKey(paymentMethod)) {
            throw new IllegalArgumentException("Forma de pago no válida.");
        }
        if (customerId != null && !customers.existsById(customerId)) {
            throw new IllegalArgumentException("El cliente no existe.");
        }
        AppUser user = users.findByEmailIgnoreCase(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));

        try {
            return jdbc.queryForObject(
                    "SELECT hardware_store.register_sale(?, ?, CAST(? AS hardware_store.payment_method), CAST(? AS jsonb))",
                    Long.class, user.getId(), customerId, paymentMethod, itemsJson(cart));
        } catch (DataAccessException ex) {
            throw new IllegalArgumentException(DbErrors.clean(ex));
        }
    }

    /** Solo números (ids y cantidades), así que no hay nada que escapar. */
    private String itemsJson(Map<Long, BigDecimal> cart) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Map.Entry<Long, BigDecimal> e : cart.entrySet()) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append("{\"product_id\":").append(e.getKey())
              .append(",\"quantity\":").append(e.getValue().toPlainString()).append('}');
        }
        return sb.append(']').toString();
    }

    @Transactional
    public void cancel(String userEmail, Long saleId) {
        AppUser user = users.findByEmailIgnoreCase(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        try {
            jdbc.queryForList("SELECT hardware_store.cancel_sale(?, ?)", saleId, user.getId());
        } catch (DataAccessException ex) {
            throw new IllegalArgumentException(DbErrors.clean(ex));
        }
    }

    // ---------- consultas ----------

    @Transactional(readOnly = true)
    public List<SaleRow> recent(int limit) {
        return jdbc.query(SALE_SELECT + "ORDER BY s.id DESC LIMIT ?", this::mapSale, limit);
    }

    @Transactional(readOnly = true)
    public List<SaleRow> recentByCustomer(Long customerId, int limit) {
        return jdbc.query(SALE_SELECT + "WHERE s.customer_id = ? ORDER BY s.id DESC LIMIT ?", this::mapSale,
                customerId, limit);
    }

    /** Ventas de hoy: completadas, monto y canceladas. */
    @Transactional(readOnly = true)
    public DaySummary today() {
        return jdbc.queryForObject(
                "SELECT count(*) FILTER (WHERE status = 'completed') AS completed, "
              + "       COALESCE(sum(total) FILTER (WHERE status = 'completed'), 0) AS total, "
              + "       count(*) FILTER (WHERE status = 'cancelled') AS cancelled "
              + "FROM hardware_store.sale "
              + "WHERE (sale_date AT TIME ZONE 'America/Mexico_City')::date = (now() AT TIME ZONE 'America/Mexico_City')::date",
                (rs, n) -> new DaySummary(rs.getLong("completed"), rs.getBigDecimal("total"), rs.getLong("cancelled")));
    }

    @Transactional(readOnly = true)
    public SaleRow get(Long id) {
        List<SaleRow> rows = jdbc.query(SALE_SELECT + "WHERE s.id = ?", this::mapSale, id);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("La venta no existe.");
        }
        return rows.get(0);
    }

    @Transactional(readOnly = true)
    public List<SaleLine> lines(Long saleId) {
        return jdbc.query(
                "SELECT p.sku, p.name, p.unit, d.quantity, d.unit_price, d.subtotal "
              + "FROM hardware_store.sale_detail d JOIN hardware_store.product p ON p.id = d.product_id "
              + "WHERE d.sale_id = ? ORDER BY d.id",
                (rs, n) -> new SaleLine(rs.getString("sku"), rs.getString("name"), rs.getString("unit"),
                        rs.getBigDecimal("quantity"), rs.getBigDecimal("unit_price"), rs.getBigDecimal("subtotal")),
                saleId);
    }

    private SaleRow mapSale(ResultSet rs, int n) throws SQLException {
        OffsetDateTime date = rs.getObject("sale_date", OffsetDateTime.class)
                .atZoneSameInstant(MX).toOffsetDateTime();
        return new SaleRow(rs.getLong("id"), date, rs.getString("customer_name"), rs.getString("seller_name"),
                rs.getString("payment_method"), rs.getString("status"), rs.getBigDecimal("total"));
    }
}
