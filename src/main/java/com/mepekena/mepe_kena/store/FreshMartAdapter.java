package com.mepekena.mepe_kena.store;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import com.mepekena.mepe_kena.store.external.FreshMartApi;
import com.mepekena.mepe_kena.store.external.FreshMartItem;
import org.springframework.stereotype.Component;

/**
 * Adapter: makes FreshMart's API look like our StoreGateway.
 * Converts FreshMartItem (whole Taka) into our standard Product.
 */
@Component
public class FreshMartAdapter implements StoreGateway {

    private final FreshMartApi api;

    public FreshMartAdapter() {
        this(new FreshMartApi());
    }

    FreshMartAdapter(FreshMartApi api) {
        this.api = api;
    }

    @Override
    public String storeName() {
        return "FreshMart";
    }

    @Override
    public List<Product> search(String ingredient) {
        String key = ingredient.trim().toLowerCase(Locale.ROOT);
        return api.findItems(key).stream()
                .map(item -> toProduct(item, key))
                .toList();
    }

    private Product toProduct(FreshMartItem item, String ingredient) {
        return new Product(
                storeName(),
                item.title(),
                ingredient,
                item.size(),
                item.sizeUnit(),
                BigDecimal.valueOf(item.priceTaka()).setScale(2),  // 120 -> 120.00 Tk
                item.byWeight()
        );
    }
}
