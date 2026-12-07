package com.hardwarestore.pos.sales.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record SaleRow(Long id, OffsetDateTime saleDate, String customerName, String sellerName,
                      String paymentMethod, String status, BigDecimal total) {

    public boolean isCancelled() {
        return "cancelled".equals(status);
    }
}
