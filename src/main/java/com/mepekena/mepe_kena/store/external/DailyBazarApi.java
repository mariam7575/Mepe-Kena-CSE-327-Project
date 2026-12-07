package com.mepekena.mepe_kena.store.external;
import java.util.List;
import java.util.Locale;
public class DailyBazarApi {

    private static final List<DailyBazarRecord> CATALOG = List.of(
            new DailyBazarRecord("Chicken (loose)", 0.1, 3200, "LOOSE"),
            new DailyBazarRecord("Basmati Rice 1kg", 1.0, 15000, "PACK")
    );

    /** Returns every record whose name contains the given text, ignoring case. */
    public List<DailyBazarRecord> lookup(String name) {
        String wanted = name.trim().toLowerCase(Locale.ROOT);
        return CATALOG.stream()
                .filter(r -> r.productName().toLowerCase(Locale.ROOT).contains(wanted))
                .toList();
    }






}
