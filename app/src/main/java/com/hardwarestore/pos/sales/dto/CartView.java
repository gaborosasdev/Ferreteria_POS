package com.hardwarestore.pos.sales.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartView(List<CartLine> lines, BigDecimal total) {

    public boolean isEmpty() {
        return lines.isEmpty();
    }
}
