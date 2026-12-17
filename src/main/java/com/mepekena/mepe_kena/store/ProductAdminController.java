package com.mepekena.mepe_kena.store;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import com.mepekena.mepe_kena.ingredient.Ingredient;
import com.mepekena.mepe_kena.ingredient.IngredientRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Admin management of stores, products and stock (Member B). ADMIN only.
 *
 * GET   /api/admin/stores                  list stores
 * PATCH /api/admin/stores/{code}           take a store offline / back online
 * GET   /api/admin/products                every product with its stock
 * POST  /api/admin/products                add a product (and its starting stock)
 * PUT   /api/admin/products/{id}           edit name, pack, price, loose/packed, active
 * PATCH /api/admin/products/{id}/stock     set how many units are in stock
 */
@RestController
@RequestMapping("/api/admin")
class ProductAdminController {

    private final StoreRepository stores;
    private final StoreProductRepository products;
    private final InventoryRepository inventory;
    private final IngredientRepository ingredients;

    ProductAdminController(StoreRepository stores, StoreProductRepository products, InventoryRepository inventory,
                           IngredientRepository ingredients) {
        this.stores = stores;
        this.products = products;
        this.inventory = inventory;
        this.ingredients = ingredients;
    }

    // ---------- stores ----------

    record StoreRow(String code, String name, StoreType storeType, String area, boolean online) {
        static StoreRow from(Store s) {
            return new StoreRow(s.getCode(), s.getName(), s.getStoreType(), s.getArea(), s.isOnline());
        }
    }

    record OnlineForm(boolean online) {
    }

    @GetMapping("/stores")
    @Transactional(readOnly = true)
    List<StoreRow> stores() {
        return stores.findAll(Sort.by("name")).stream().map(StoreRow::from).toList();
    }

    @PatchMapping("/stores/{code}")
    @Transactional
    StoreRow setOnline(@PathVariable String code, @RequestBody OnlineForm form) {
        Store store = stores.findByCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found."));
        store.setOnline(form.online());
        return StoreRow.from(store);
    }

    // ---------- products and stock ----------

    record ProductForm(
            @NotBlank String storeCode,
            @NotBlank @Size(max = 100) String ingredient,
            @NotBlank @Size(max = 150) String name,
            @NotNull @DecimalMin("0.001") @Digits(integer = 7, fraction = 3) BigDecimal packSize,
            @NotNull @Pattern(regexp = "g|ml") String packUnit,
            @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
            boolean soldLoose,
            boolean active,
            @Min(0) @Max(100000) int stockUnits) {
    }

    record StockForm(@Min(0) @Max(100000) int stockUnits) {
    }

    record ProductRow(long id, String storeCode, String storeName, String ingredient, String name,
                      BigDecimal packSize, String packUnit, BigDecimal price, boolean soldLoose, boolean active,
                      int stockUnits) {
    }

    @GetMapping("/products")
    @Transactional(readOnly = true)
    List<ProductRow> products() {
        return products.findAllByOrderByStore_NameAscNameAsc().stream().map(this::row).toList();
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    ProductRow addProduct(@Valid @RequestBody ProductForm form) {
        Store store = stores.findByCode(form.storeCode())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a store."));
        if (products.findByStore_CodeOrderByName(store.getCode()).stream()
                .anyMatch(p -> p.getName().equalsIgnoreCase(form.name().trim()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, store.getName() + " already sells " + form.name().trim() + ".");
        }
        StoreProduct product = new StoreProduct(store, ingredientFor(form));
        apply(product, form);
        products.saveAndFlush(product);
        inventory.saveAndFlush(new Inventory(product, form.stockUnits()));
        return row(product);
    }

    @PutMapping("/products/{id}")
    @Transactional
    ProductRow editProduct(@PathVariable long id, @Valid @RequestBody ProductForm form) {
        StoreProduct product = required(id);
        if (!product.getIngredient().getName().equals(ingredientFor(form).getName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A product's ingredient can't change. Add a new product instead.");
        }
        apply(product, form);
        stockFor(product).setStockUnits(form.stockUnits());
        return row(product);
    }

    @PatchMapping("/products/{id}/stock")
    @Transactional
    ProductRow setStock(@PathVariable long id, @Valid @RequestBody StockForm form) {
        StoreProduct product = required(id);
        stockFor(product).setStockUnits(form.stockUnits());
        return row(product);
    }

    private Ingredient ingredientFor(ProductForm form) {
        String name = form.ingredient().trim().toLowerCase(Locale.ROOT);
        Ingredient ingredient = ingredients.findByName(name).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Unknown ingredient: " + name + "."));
        // The cart only matches products sold in the ingredient's own unit (g or ml).
        if (!ingredient.getRetailUnit().equals(form.packUnit())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    name + " is sold in " + ingredient.getRetailUnit() + ", so the pack unit must be "
                            + ingredient.getRetailUnit() + ".");
        }
        return ingredient;
    }

    private static void apply(StoreProduct product, ProductForm form) {
        product.update(form.name().trim(), form.packSize(), form.packUnit(), form.price(),
                form.soldLoose(), form.active());
    }

    private StoreProduct required(long id) {
        return products.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));
    }

    /** Every product should have a stock row; create one at 0 for any that doesn't. */
    private Inventory stockFor(StoreProduct product) {
        return inventory.findByProduct_Id(product.getId())
                .orElseGet(() -> inventory.save(new Inventory(product, 0)));
    }

    private ProductRow row(StoreProduct p) {
        int stock = inventory.findByProduct_Id(p.getId()).map(Inventory::getStockUnits).orElse(0);
        return new ProductRow(p.getId(), p.getStore().getCode(), p.getStore().getName(), p.getIngredient().getName(),
                p.getName(), p.getPackSize(), p.getPackUnit(), p.getPrice(), p.isSoldLoose(), p.isActive(), stock);
    }
}
