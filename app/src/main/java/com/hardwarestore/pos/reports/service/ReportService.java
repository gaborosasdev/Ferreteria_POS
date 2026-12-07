package com.hardwarestore.pos.reports.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hardwarestore.pos.reports.dto.DailyRow;
import com.hardwarestore.pos.reports.dto.LowStockRow;
import com.hardwarestore.pos.reports.dto.TopProductRow;

/** Todo sale de las vistas v_sales_daily, v_top_products y v_low_stock. */
@Service
public class ReportService {

    private final JdbcTemplate jdbc;

    public ReportService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<DailyRow> dailySales(int days) {
        record Raw(LocalDate day, long sales, BigDecimal total) { }
        List<Raw> raw = jdbc.query(
                "SELECT day, sales, total FROM hardware_store.v_sales_daily ORDER BY day DESC LIMIT ?",
                (rs, n) -> new Raw(rs.getObject("day", LocalDate.class), rs.getLong("sales"), rs.getBigDecimal("total")),
                days);

        BigDecimal max = raw.stream().map(Raw::total).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        return raw.stream().map(r -> new DailyRow(r.day(), r.sales(), r.total(),
                max.signum() == 0 ? 0
                        : r.total().multiply(BigDecimal.valueOf(100)).divide(max, 0, RoundingMode.HALF_UP).intValue()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TopProductRow> topProducts(int limit) {
        return jdbc.query(
                "SELECT sku, name, quantity_sold, revenue FROM hardware_store.v_top_products LIMIT ?",
                (rs, n) -> new TopProductRow(rs.getString("sku"), rs.getString("name"),
                        rs.getBigDecimal("quantity_sold"), rs.getBigDecimal("revenue")),
                limit);
    }

    @Transactional(readOnly = true)
    public List<LowStockRow> lowStock() {
        return jdbc.query(
                "SELECT sku, name, stock, min_stock, unit, supplier, supplier_phone FROM hardware_store.v_low_stock",
                (rs, n) -> new LowStockRow(rs.getString("sku"), rs.getString("name"), rs.getBigDecimal("stock"),
                        rs.getBigDecimal("min_stock"), rs.getString("unit"), rs.getString("supplier"),
                        rs.getString("supplier_phone")));
    }
}
