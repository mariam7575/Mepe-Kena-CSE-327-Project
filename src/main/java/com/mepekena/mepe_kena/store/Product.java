package com.mepekena.mepe_kena.store;

import java.math.BigDecimal;

public record Product(
        String store,
        String name,
        String ingredient,
        double packSize,
        String unit,
        BigDecimal price,
        boolean soldLoose
) {
}
