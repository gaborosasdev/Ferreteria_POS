package com.hardwarestore.pos.reports.dto;

import java.math.BigDecimal;

public record LowStockRow(String sku, String name, BigDecimal stock, BigDecimal minStock, String unit,
                          String supplier, String supplierPhone) {
}
