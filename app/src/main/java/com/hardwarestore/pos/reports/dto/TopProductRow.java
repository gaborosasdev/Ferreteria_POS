package com.hardwarestore.pos.reports.dto;

import java.math.BigDecimal;

public record TopProductRow(String sku, String name, BigDecimal quantitySold, BigDecimal revenue) {
}
