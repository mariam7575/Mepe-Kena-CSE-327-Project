package com.mepekena.mepe_kena.cart;

import java.math.BigDecimal;

public record CartItem(
        String productName,
        double quantity,
        String unit,
        BigDecimal price,
        String rule
) {
}
