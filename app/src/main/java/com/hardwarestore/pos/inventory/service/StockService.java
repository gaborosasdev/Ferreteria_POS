package com.hardwarestore.pos.inventory.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hardwarestore.pos.entity.AppUser;
import com.hardwarestore.pos.repository.AppUserRepository;
import com.hardwarestore.pos.inventory.dto.StockForm;
import com.hardwarestore.pos.inventory.dto.StockLogRow;
import com.hardwarestore.pos.inventory.dto.StockMovementRow;

@Service
public class StockService {

    private final JdbcTemplate jdbc;
    private final AppUserRepository users;

    public StockService(JdbcTemplate jdbc, AppUserRepository users) {
        this.jdbc = jdbc;
        this.users = users;
    }

    /** Compra o ajuste. Toda la validación real está en la función adjust_stock de la base de datos. */
    @Transactional
    public BigDecimal adjust(String userEmail, Long productId, StockForm form) {
        AppUser user = users.findByEmailIgnoreCase(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        String reason = form.getReason() == null || form.getReason().isBlank() ? null : form.getReason().trim();
        try {
            return jdbc.queryForObject(
                    "SELECT hardware_store.adjust_stock(?, ?, ?, CAST(? AS hardware_store.stock_movement_type), ?)",
                    BigDecimal.class,
                    user.getId(), productId, form.getQuantity(), form.getType(), reason);
        } catch (DataAccessException ex) {
            throw new IllegalArgumentException(cleanMessage(ex));
        }
    }

    @Transactional(readOnly = true)
    public List<StockMovementRow> lastMovements(Long productId, int limit) {
        return jdbc.query(
                "SELECT m.id, m.created_at, CAST(m.movement_type AS text) AS movement_type, m.quantity, "
              + "       m.stock_after, m.reason, u.name AS user_name "
              + "FROM hardware_store.stock_movement m "
              + "LEFT JOIN hardware_store.app_user u ON u.id = m.user_id "
              + "WHERE m.product_id = ? ORDER BY m.id DESC LIMIT ?",
                (rs, n) -> new StockMovementRow(
                        rs.getLong("id"),
                        rs.getObject("created_at", java.time.OffsetDateTime.class)
                                .atZoneSameInstant(java.time.ZoneId.of("America/Mexico_City")).toOffsetDateTime(),
                        rs.getString("movement_type"),
                        rs.getBigDecimal("quantity"),
                        rs.getBigDecimal("stock_after"),
                        rs.getString("reason"),
                        rs.getString("user_name")),
                productId, limit);
    }

    @Transactional(readOnly = true)
    public long movementsToday() {
        Long n = jdbc.queryForObject(
                "SELECT count(*) FROM hardware_store.stock_movement "
              + "WHERE created_at >= (date_trunc('day', now() AT TIME ZONE 'America/Mexico_City') AT TIME ZONE 'America/Mexico_City')",
                Long.class);
        return n == null ? 0 : n;
    }

    /** Últimos movimientos de todos los productos. */
    @Transactional(readOnly = true)
    public List<StockLogRow> recentMovements(int limit) {
        return jdbc.query(
                "SELECT m.created_at, CAST(m.movement_type AS text) AS movement_type, p.name AS product_name, p.unit, "
              + "       m.quantity, m.reason, u.name AS user_name "
              + "FROM hardware_store.stock_movement m "
              + "JOIN hardware_store.product p ON p.id = m.product_id "
              + "LEFT JOIN hardware_store.app_user u ON u.id = m.user_id "
              + "ORDER BY m.id DESC LIMIT ?",
                (rs, n) -> new StockLogRow(
                        rs.getObject("created_at", java.time.OffsetDateTime.class)
                                .atZoneSameInstant(java.time.ZoneId.of("America/Mexico_City")).toOffsetDateTime(),
                        rs.getString("movement_type"),
                        rs.getString("product_name"),
                        rs.getString("unit"),
                        rs.getBigDecimal("quantity"),
                        rs.getString("reason"),
                        rs.getString("user_name")),
                limit);
    }

    /** Deja solo el texto del RAISE EXCEPTION de la base, sin "ERROR:" ni el CONTEXT. */
    private String cleanMessage(Throwable ex) {
        Throwable root = ex;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        String m = root.getMessage() == null ? "No se pudo registrar el movimiento." : root.getMessage();
        int nl = m.indexOf('\n');
        if (nl > 0) {
            m = m.substring(0, nl);
        }
        return m.replaceFirst("^ERROR:\\s*", "");
    }
}
