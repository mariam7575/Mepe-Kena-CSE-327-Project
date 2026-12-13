package com.mepekena.mepe_kena.ingredient;

public enum PurchaseType {
    /** Sold in fixed packs: buy the smallest pack that covers the need. */
    PACKAGED,
    /** Packed to the exact weight by a vendor or hub. */
    LOOSE,
    /** Not bought from a store, e.g. water. */
    NOT_SOLD
}
