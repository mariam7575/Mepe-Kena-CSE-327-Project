package com.mepekena.mepe_kena.store;

import java.util.List;

public interface StoreGateway {
    String storeName();

    List<Product> search(String ingredient);
}
