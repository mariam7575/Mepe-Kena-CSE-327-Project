package com.mepekena.mepe_kena.store;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import com.mepekena.mepe_kena.store.external.DailyBazarApi;
import com.mepekena.mepe_kena.store.external.DailyBazarRecord;
import org.springframework.stereotype.Component;

/**
 * Adapter: makes DailyBazar's API look like our StoreGateway.
 * Converts kg to g and paisa to Taka, then builds our standard Product.
 */
@Component
public class DailyBazarAdapter implements StoreGateway {

    private final DailyBazarApi api;

    public DailyBazarAdapter() {
        this(new DailyBazarApi());
    }

    DailyBazarAdapter(DailyBazarApi api) {
        this.api = api;
    }

    @Override
    public String storeName() {
        return "DailyBazar";
    }

    @Override
    public List<Product> search(String ingredient) {
        String key = ingredient.trim().toLowerCase(Locale.ROOT);
        return api.lookup(key).stream()
                .map(r -> toProduct(r, key))
                .toList();
    }

    private Product toProduct(DailyBazarRecord r, String ingredient) {
        double grams = BigDecimal.valueOf(r.weightKg()).movePointRight(3).doubleValue(); // 0.1 kg -> 100 g
        BigDecimal taka = BigDecimal.valueOf(r.pricePaisa(), 2);                          // 3200 paisa -> 32.00 Tk
        return new Product(
                storeName(),
                r.productName(),
                ingredient,
                grams,
                "g",
                taka,
                "LOOSE".equals(r.saleType())
        );
    }
}
