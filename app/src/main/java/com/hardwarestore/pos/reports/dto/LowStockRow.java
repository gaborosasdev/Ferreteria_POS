package com.hardwarestore.pos.reports.dto;

import java.math.BigDecimal;

public record LowStockRow(String sku, String name, BigDecimal stock, BigDecimal minStock, String unit,
                          String supplier, String supplierPhone) {

    /** Crítico = queda la mitad del mínimo o menos. */
    public boolean isCritical() {
        return stock.multiply(BigDecimal.valueOf(2)).compareTo(minStock) <= 0;
    }
}
