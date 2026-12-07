package com.mepekena.mepe_kena.store.external;

public record DailyBazarRecord(
        String productName,
        double weightKg,
        long pricePaisa,
        String saleType
) {
}
