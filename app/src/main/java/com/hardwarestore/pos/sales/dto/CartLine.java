package com.hardwarestore.pos.sales.dto;

import java.math.BigDecimal;

public record CartLine(Long productId, String sku, String name, String unit,
                       BigDecimal quantity, BigDecimal unitPrice, BigDecimal subtotal) {
}
