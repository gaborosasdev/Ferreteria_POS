package com.hardwarestore.pos.sales.dto;

import java.math.BigDecimal;

public record SaleLine(String sku, String name, String unit, BigDecimal quantity,
                       BigDecimal unitPrice, BigDecimal subtotal) {
}
