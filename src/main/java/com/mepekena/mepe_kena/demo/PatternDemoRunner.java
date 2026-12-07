package com.mepekena.mepe_kena.demo;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.mepekena.mepe_kena.cart.CartItem;
import com.mepekena.mepe_kena.cart.strategy.PurchaseStrategy;
import com.mepekena.mepe_kena.payment.PaymentFactory;
import com.mepekena.mepe_kena.payment.PaymentMethod;
import com.mepekena.mepe_kena.payment.PaymentResult;
import com.mepekena.mepe_kena.payment.PaymentType;
import com.mepekena.mepe_kena.store.Product;
import com.mepekena.mepe_kena.store.StoreGateway;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class PatternDemoRunner implements CommandLineRunner {
    private static final List<RecipeIngredient> CHICKEN_CURRY = List.of(
            new RecipeIngredient("mustard oil", 15),
            new RecipeIngredient("chicken", 200),
            new RecipeIngredient("onion", 150)
    );

    private final List<StoreGateway> stores;
    private final Optional<PurchaseStrategy> smallestPacket;
    private final Optional<PurchaseStrategy> exactWeight;
    private final PaymentFactory paymentFactory;
    private final PaymentType paymentType;

    public PatternDemoRunner(
            List<StoreGateway> stores,
            @Qualifier("smallestPacketStrategy") Optional<PurchaseStrategy> smallestPacket,
            @Qualifier("exactWeightStrategy") Optional<PurchaseStrategy> exactWeight,
            PaymentFactory paymentFactory,
            @Value("${mepekena.demo.payment-type:BKASH}") PaymentType paymentType
    ) {
        this.stores = stores;
        this.smallestPacket = smallestPacket;
        this.exactWeight = exactWeight;
        this.paymentFactory = paymentFactory;
        this.paymentType = paymentType;
    }

    @Override
    public void run(String... args) {
        if (stores.isEmpty() || smallestPacket.isEmpty() || exactWeight.isEmpty()) {
            System.out.println("Pattern demo skipped: store adapters and both purchase strategies are required.");
            return;
        }

        System.out.println("=== Mepe Kena pattern demo: Chicken Curry (2 servings) ===");
        BigDecimal total = BigDecimal.ZERO;
        for (RecipeIngredient ingredient : CHICKEN_CURRY) {
            Optional<Product> match = findProduct(ingredient.name());
            if (match.isEmpty()) {
                System.out.printf("[Adapter]  %s -> unavailable. Checkout skipped.%n", ingredient.name());
                return;
            }

            Product product = match.get();
            System.out.printf(Locale.ROOT, "[Adapter]  %s -> found at %s: %s (%s %s, %.2f Tk)%n",
                    ingredient.name(), product.store(), product.name(), formatQuantity(product.packSize()),
                    product.unit(), product.price());

            PurchaseStrategy strategy = product.soldLoose() ? exactWeight.get() : smallestPacket.get();
            CartItem item = strategy.buy(product, ingredient.quantity());
            System.out.printf(Locale.ROOT, "[Strategy] %s -> %s %s = %.2f Tk%n",
                    item.rule(), formatQuantity(item.quantity()), item.unit(), item.price());
            total = total.add(item.price());
        }

        System.out.printf(Locale.ROOT, "Cart total: %.2f Tk%n", total);
        PaymentMethod payment = paymentFactory.create(paymentType);
        System.out.printf("[Factory]  %s -> %s created%n", paymentType, payment.getClass().getSimpleName());
        PaymentResult result = payment.pay(total);
        System.out.printf(Locale.ROOT, "[Factory]  %.2f Tk via %s, status %s, ref %s%n",
                total, payment.displayName(), result.status(), result.reference());
    }

    private Optional<Product> findProduct(String ingredient) {
        return stores.stream()
                .map(store -> store.search(ingredient).stream().min(Comparator.comparingDouble(Product::packSize)))
                .flatMap(Optional::stream)
                .findFirst();
    }

    private static String formatQuantity(double quantity) {
        return BigDecimal.valueOf(quantity).stripTrailingZeros().toPlainString();
    }

    private record RecipeIngredient(String name, double quantity) {
    }
}
