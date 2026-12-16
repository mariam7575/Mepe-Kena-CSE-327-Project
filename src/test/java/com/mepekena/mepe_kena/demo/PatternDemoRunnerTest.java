package com.mepekena.mepe_kena.demo;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mepekena.mepe_kena.cart.CartItem;
import com.mepekena.mepe_kena.cart.strategy.PurchaseStrategy;
import com.mepekena.mepe_kena.payment.BkashPaymentFactory;
import com.mepekena.mepe_kena.payment.CashOnDeliveryPaymentFactory;
import com.mepekena.mepe_kena.payment.PaymentFactoryRegistry;
import com.mepekena.mepe_kena.payment.PaymentType;
import com.mepekena.mepe_kena.store.Product;
import com.mepekena.mepe_kena.store.StoreGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(OutputCaptureExtension.class)
class PatternDemoRunnerTest {
    private static final Product OIL_250 = new Product(
            "FreshMart", "Mustard Oil 250ml", "mustard oil", 250, "ml", new BigDecimal("120.00"), false);
    private static final Product OIL_500 = new Product(
            "FreshMart", "Mustard Oil 500ml", "mustard oil", 500, "ml", new BigDecimal("220.00"), false);
    private static final Product CHICKEN = new Product(
            "DailyBazar", "Chicken (loose)", "chicken", 100, "g", new BigDecimal("32.00"), true);
    private static final Product ONION = new Product(
            "FreshMart", "Onion (loose)", "onion", 100, "g", new BigDecimal("6.00"), true);

    @Test
    void selectsTheSmallestPackAndPaysTheRecipeTotalWithBkash(CapturedOutput output) {
        runDemo(PaymentType.BKASH);

        assertThat(output.getOut()).contains(
                "mustard oil -> found at FreshMart: Mustard Oil 250ml (250 ml, 120.00 Tk)",
                "Smallest packet -> 1 pack = 120.00 Tk",
                "chicken -> found at DailyBazar: Chicken (loose) (100 g, 32.00 Tk)",
                "Exact weight -> 200 g = 64.00 Tk",
                "onion -> found at FreshMart: Onion (loose) (100 g, 6.00 Tk)",
                "Exact weight -> 150 g = 9.00 Tk",
                "Cart total: 193.00 Tk",
                "BKASH -> BkashPayment created",
                "193.00 Tk via bKash, status PAID, ref BK-");
    }

    @Test
    void reportsCashOnDeliveryAsPending(CapturedOutput output) {
        runDemo(PaymentType.CASH_ON_DELIVERY);

        assertThat(output.getOut()).contains(
                "Cart total: 193.00 Tk",
                "CASH_ON_DELIVERY -> CashOnDeliveryPayment created",
                "193.00 Tk via Cash on delivery, status PENDING, ref COD");
    }

    private void runDemo(PaymentType type) {
        List<StoreGateway> stores = List.of(
                new TestStore("FreshMart", Map.of("mustard oil", List.of(OIL_500, OIL_250), "onion", List.of(ONION))),
                new TestStore("DailyBazar", Map.of("chicken", List.of(CHICKEN))));
        PurchaseStrategy smallestPacket = (product, quantity) -> {
            assertEquals(OIL_250, product);
            assertEquals(15.0, quantity);
            return new CartItem(product.name(), 1, "pack", product.price(), "Smallest packet");
        };
        PurchaseStrategy exactWeight = (product, quantity) -> {
            assertEquals(product.equals(CHICKEN) ? 200.0 : 150.0, quantity);
            BigDecimal quantityInPacks = BigDecimal.valueOf(quantity).divide(BigDecimal.valueOf(product.packSize()));
            return new CartItem(product.name(), quantity, product.unit(),
                    product.price().multiply(quantityInPacks), "Exact weight");
        };
        PaymentFactoryRegistry paymentFactories = new PaymentFactoryRegistry(List.of(
                new BkashPaymentFactory(), new CashOnDeliveryPaymentFactory()));
        new PatternDemoRunner(stores, Optional.of(smallestPacket), Optional.of(exactWeight), paymentFactories, type).run();
    }

    private record TestStore(String storeName, Map<String, List<Product>> catalog) implements StoreGateway {
        @Override
        public List<Product> search(String ingredient) {
            return catalog.getOrDefault(ingredient, List.of());
        }
    }
}
