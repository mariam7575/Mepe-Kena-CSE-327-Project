import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { csrfRequest, messageFor } from "./accountApi";
import { LoadNotice } from "./loadState";
import { listAddresses, saveAddress } from "./memberApi";
import type { Address, AddressFields, Cart } from "./memberApi";
import { AddressForm } from "./ProfilePage";
import { uiPreview } from "./uiPreview";

type PaymentMethod = "BKASH" | "CARD" | "CASH_ON_DELIVERY";

const PAYMENT_OPTIONS: { value: PaymentMethod; label: string; hint: string }[] = [
  { value: "BKASH", label: "bKash", hint: "Demo payment: no real money is taken." },
  { value: "CARD", label: "Card", hint: "Demo payment: no card details are asked for or stored." },
  { value: "CASH_ON_DELIVERY", label: "Cash on delivery", hint: "Pay the rider when your order arrives." },
];

const DELIVERY_FEE = 50;
const money = new Intl.NumberFormat("en-BD", { minimumFractionDigits: 2, maximumFractionDigits: 2 });

type PlacedOrder = {
  id: string;
  recipe: string;
  subtotal: number;
  deliveryFee: number;
  total: number;
  paymentMethod: PaymentMethod;
  paymentStatus: string;
};

/** 409 = the server rechecked prices/stock and updated the cart: the customer must look again. */
class CartChanged extends Error {}

async function placeOrder(addressId: string, paymentMethod: PaymentMethod): Promise<PlacedOrder> {
  const response = await csrfRequest("/api/checkout", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ addressId: Number(addressId), paymentMethod }),
  });
  if (!response.ok) {
    const problem = await response.json().catch(() => null) as { detail?: string } | null;
    const message = problem?.detail ?? "Could not place your order. Try again.";
    throw response.status === 409 ? new CartChanged(message) : new Error(message);
  }
  return response.json();
}

function addressLine(address: Address) {
  return `${address.streetAddress}, ${address.city}${address.postalCode ? " " + address.postalCode : ""}`;
}

/** Shown after the order is placed: the order number, what was paid and where to track it. */
function OrderPlaced({ order, address, leftovers }: { order: PlacedOrder; address?: Address; leftovers: string[] }) {
  const payment = PAYMENT_OPTIONS.find((option) => option.value === order.paymentMethod)?.label ?? order.paymentMethod;
  return (
    <div className="feature-page">
      <section className="panel order-placed" aria-labelledby="placed-title">
        <p className="eyebrow">Order confirmed</p>
        <h1 id="placed-title">Thank you! Order #{order.id} is placed.</h1>
        <p>We've sent the ingredients for <strong>{order.recipe}</strong> to the shops. You can follow every step on the tracking page.</p>
        <dl className="placed-facts">
          <div><dt>Total</dt><dd>{money.format(order.total)} Tk</dd></div>
          <div><dt>Payment</dt><dd>{payment} · {order.paymentStatus.toLowerCase()}</dd></div>
          {address && <div><dt>Delivering to</dt><dd>{address.recipientName}, {addressLine(address)}</dd></div>}
        </dl>
        {leftovers.length > 0 && (
          <p className="pantry-note">Once it's delivered, these go into your Pantry: {leftovers.join(", ")}.</p>
        )}
        <div className="actions">
          <Link className="button-link" to={`/orders/${order.id}`}>Track this order</Link>
          <Link className="button-link secondary" to="/recipes">Cook something else</Link>
        </div>
      </section>
    </div>
  );
}

export default function CheckoutPage({ cart, loadError, retry, onPlaced }: {
  cart?: Cart;
  loadError: string;
  retry: () => void;
  onPlaced: () => void;
}) {
  const [addresses, setAddresses] = useState<Address[]>();
  const [addressError, setAddressError] = useState("");
  const [addressId, setAddressId] = useState("");
  const [editing, setEditing] = useState<"new" | string | null>(null);
  const [payment, setPayment] = useState<PaymentMethod>("CASH_ON_DELIVERY");
  const [reviewing, setReviewing] = useState(false);
  const [placing, setPlacing] = useState(false);
  const [error, setError] = useState("");
  const [placed, setPlaced] = useState<{ order: PlacedOrder; address?: Address; leftovers: string[] }>();

  useEffect(() => {
    if (uiPreview) return;
    const controller = new AbortController();
    listAddresses(controller.signal).then((list) => {
      setAddresses(list);
      if (list.length) setAddressId(list[0].id);
      else setEditing("new");
    }).catch((failure: unknown) => {
      if (!controller.signal.aborted) setAddressError(messageFor(failure));
    });
    return () => controller.abort();
  }, []);

  if (placed) return <OrderPlaced {...placed} />;

  if (uiPreview) {
    return (
      <div className="feature-page">
        <h1>Checkout</h1>
        <section className="panel">
          <p>Checkout needs the real backend. Start the website with <code>npm run dev -- --mode app</code>.</p>
          <Link className="text-link" to="/cart">Back to cart</Link>
        </section>
      </div>
    );
  }

  if (cart === undefined) {
    return <div className="feature-page"><LoadNotice error={loadError} retry={retry}>Loading your cart...</LoadNotice></div>;
  }

  if (!cart.items.length) {
    return (
      <div className="feature-page">
        <h1>Checkout</h1>
        <section className="panel">
          {error && <p className="form-error" role="alert">{error}</p>}
          <p>Your cart is empty.</p>
          <Link className="text-link" to="/recipes">Browse recipes</Link>
        </section>
      </div>
    );
  }

  const total = cart.subtotal + DELIVERY_FEE;
  const leftovers = [...new Set(cart.items.filter((item) => !item.soldLoose).map((item) => item.ingredient))];
  const chosenAddress = addresses?.find((address) => address.id === addressId);
  const paymentLabel = PAYMENT_OPTIONS.find((option) => option.value === payment)?.label;

  /** Saves a new or edited address and selects it for this order. */
  async function storeAddress(fields: AddressFields, id?: string) {
    const saved = await saveAddress(fields, id);
    setAddresses((list = []) => id ? list.map((address) => address.id === id ? saved : address) : [...list, saved]);
    setAddressId(saved.id);
    setEditing(null);
  }

  async function confirm() {
    setPlacing(true);
    setError("");
    try {
      const order = await placeOrder(addressId, payment);
      setPlaced({ order, address: chosenAddress, leftovers });
      onPlaced();
    } catch (failure) {
      if (failure instanceof CartChanged) retry();   // reload the cart to show the new prices and items
      setError(failure instanceof Error ? failure.message : "Could not place your order. Try again.");
      setReviewing(false);
    } finally {
      setPlacing(false);
    }
  }

  return (
    <div className="feature-page">
      <Link className="text-link" to="/cart">← Back to cart</Link>
      <h1>Checkout</h1>
      <div className="checkout-layout">
        <div>
          <section className="panel" aria-labelledby="address-title">
            <div className="section-heading">
              <h2 id="address-title">Delivery address</h2>
              {addresses && editing === null && (
                <button type="button" className="secondary-button" onClick={() => setEditing("new")}>Add a new address</button>
              )}
            </div>
            {addressError && <p className="form-error" role="alert">{addressError}</p>}
            {!addressError && addresses === undefined && <p role="status">Loading addresses…</p>}
            {editing === "new" && (
              <>
                {addresses?.length === 0 && <p>Where should we deliver? Add an address to continue.</p>}
                <AddressForm onSave={storeAddress} onCancel={() => setEditing(null)} />
              </>
            )}
            <div className="choice-list" role="radiogroup" aria-labelledby="address-title">
              {addresses?.map((address) => editing === address.id ? (
                <AddressForm key={address.id} address={address} onSave={storeAddress} onCancel={() => setEditing(null)} />
              ) : (
                <div key={address.id} className="address-choice">
                  <label className="choice">
                    <input type="radio" name="address" value={address.id} checked={addressId === address.id}
                           onChange={() => setAddressId(address.id)} />
                    <span>
                      <strong>{address.recipientName}</strong> · {address.phoneNumber}<br />
                      <span className="muted">{addressLine(address)}</span>
                    </span>
                  </label>
                  <button type="button" className="secondary-button" onClick={() => setEditing(address.id)}
                          aria-label={`Edit address: ${address.recipientName}, ${address.streetAddress}`}>Edit</button>
                </div>
              ))}
            </div>
          </section>

          <section className="panel" aria-labelledby="payment-title">
            <h2 id="payment-title">Payment</h2>
            <div className="choice-list" role="radiogroup" aria-labelledby="payment-title">
              {PAYMENT_OPTIONS.map((option) => (
                <label key={option.value} className="choice">
                  <input type="radio" name="payment" value={option.value} checked={payment === option.value}
                         onChange={() => setPayment(option.value)} />
                  <span><strong>{option.label}</strong><br /><span className="muted">{option.hint}</span></span>
                </label>
              ))}
            </div>
          </section>
        </div>

        <section className="panel checkout-summary" aria-labelledby="summary-title">
          <h2 id="summary-title">{cart.recipeName ?? "Your order"}</h2>
          <ul className="summary-lines">
            {cart.items.map((item) => (
              <li key={item.id}>
                <span>{item.productName} <span className="muted">· {item.storeName}</span></span>
                <span>{money.format(item.lineTotal)}</span>
              </li>
            ))}
          </ul>
          <p className="summary-row"><span>Subtotal</span><span>{money.format(cart.subtotal)} Tk</span></p>
          <p className="summary-row"><span>Delivery</span><span>{money.format(DELIVERY_FEE)} Tk</span></p>
          <p className="summary-row summary-total"><span>Total</span><strong>{money.format(total)} Tk</strong></p>
          {leftovers.length > 0 && (
            <p className="pantry-note">
              <strong>Added to your Pantry once delivered:</strong> {leftovers.join(", ")}.
              These come in whole packs, so you'll have some left. Next time a recipe needs them, they won't be bought again.
            </p>
          )}
          {error && <p className="form-error" role="alert">{error}</p>}

          {reviewing ? (
            <div className="confirm-box" role="group" aria-labelledby="confirm-title">
              <h3 id="confirm-title">Confirm your order</h3>
              <p>
                {cart.items.length} {cart.items.length === 1 ? "item" : "items"} for <strong>{money.format(total)} Tk</strong>,
                paid by {paymentLabel}.
              </p>
              {chosenAddress && <p className="muted">Delivering to {chosenAddress.recipientName}, {addressLine(chosenAddress)}.</p>}
              <p className="muted">Prices and stock are checked again when you confirm.</p>
              <button type="button" onClick={confirm} disabled={placing}>
                {placing ? "Placing order…" : "Confirm and place order"}
              </button>
              <button type="button" className="secondary-button" onClick={() => setReviewing(false)} disabled={placing}>
                Go back
              </button>
            </div>
          ) : (
            <button type="button" disabled={!addressId || editing !== null}
                    onClick={() => { setError(""); setReviewing(true); }}>Review order</button>
          )}
        </section>
      </div>
    </div>
  );
}
