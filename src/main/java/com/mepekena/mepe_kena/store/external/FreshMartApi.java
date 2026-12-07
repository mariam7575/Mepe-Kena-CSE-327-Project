package com.mepekena.mepe_kena.store.external;
import java.util.List;
import java.util.Locale;
public class FreshMartApi {
    private static final List<FreshMartItem> CATALOG = List.of(
            new FreshMartItem("Mustard Oil 250ml", 250, "ml", 120, false),
            new FreshMartItem("Mustard Oil 500ml", 500, "ml", 220, false),
            new FreshMartItem("Onion (loose)", 100, "g", 6, true)
    );


    public List<FreshMartItem> findItems(String keyword) {
        String wanted = keyword.trim().toLowerCase(Locale.ROOT);
        return CATALOG.stream()
                .filter(item -> item.title().toLowerCase(Locale.ROOT).contains(wanted))
                .toList();
    }
}
