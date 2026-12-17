import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { csrfRequest, messageFor } from "./accountApi";
import { LoadNotice } from "./loadState";
import { listAddresses } from "./memberApi";
import type { Address, Cart } from "./memberApi";
import { uiPreview } from "./uiPreview";

type PaymentMethod = "BKASH" | "CARD" | "CASH_ON_DELIVERY";

const PAYMENT_OPTIONS: { value: PaymentMethod; label: string; hint: string }[] = [
  { value: "BKASH", label: "bKash", hint: "Demo payment: no real money is taken." },
  { value: "CARD", label: "Card", hint: "Demo payment: no card details are asked for or stored." },
  { value: "CASH_ON_DELIVERY", label: "Cash on delivery", hint: "Pay the rider when your order arrives." },
];

const DELIVERY_FEE = 50;
const money = new Intl.NumberFormat("en-BD", { minimumFractionDigits: 2, maximumFractionDigits: 2 });

type PlacedOrder = { id: string };

async function placeOrder(addressId: string, paymentMethod: PaymentMethod): Promise<PlacedOrder> {
  const response = await csrfRequest("/api/checkout", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ addressId: Number(addressId), paymentMethod }),
  });
  if (!response.ok) {
    const problem = await response.json().catch(() => null) as { detail?: string } | null;
    throw new Error(problem?.detail ?? "Could not place your order. Try again.");
  }
  return response.json();
}

export default function CheckoutPage({ cart, loadError, retry, onPlaced }: {
  cart?: Cart;
  loadError: string;
  retry: () => void;
  onPlaced: () => void;
}) {
  const navigate = useNavigate();
  const [addresses, setAddresses] = useState<Address[]>();
  const [addressError, setAddressError] = useState("");
  const [addressId, setAddressId] = useState("");
  const [payment, setPayment] = useState<PaymentMethod>("CASH_ON_DELIVERY");
  const [placing, setPlacing] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (uiPreview) return;
    const controller = new AbortController();
    listAddresses(controller.signal).then((list) => {
      setAddresses(list);
      if (list.length) setAddressId(list[0].id);
    }).catch((failure: unknown) => {
      if (!controller.signal.aborted) setAddressError(messageFor(failure));
    });
    return () => controller.abort();
  }, []);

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
          <p>Your cart is empty.</p>
          <Link className="text-link" to="/recipes">Browse recipes</Link>
        </section>
      </div>
    );
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPlacing(true);
    setError("");
    try {
      const order = await placeOrder(addressId, payment);
      onPlaced();
      navigate(`/orders/${order.id}`, { replace: true });
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : "Could not place your order. Try again.");
      setPlacing(false);
    }
  }

  const total = cart.subtotal + DELIVERY_FEE;
  const leftovers = [...new Set(cart.items.filter((item) => !item.soldLoose).map((item) => item.ingredient))];

  return (
    <div className="feature-page">
      <Link className="text-link" to="/cart">← Back to cart</Link>
      <h1>Checkout</h1>
      <form className="checkout-layout" onSubmit={submit}>
        <div>
          <section className="panel" aria-labelledby="address-title">
            <h2 id="address-title">Delivery address</h2>
            {addressError && <p className="form-error" role="alert">{addressError}</p>}
            {!addressError && addresses === undefined && <p role="status">Loading addresses…</p>}
            {addresses?.length === 0 && (
              <p>You have no saved addresses yet. <Link className="text-link" to="/profile">Add one in your profile</Link>.</p>
            )}
            <div className="choice-list">
              {addresses?.map((address) => (
                <label key={address.id} className="choice">
                  <input type="radio" name="address" value={address.id} checked={addressId === address.id}
                         onChange={() => setAddressId(address.id)} />
                  <span>
                    <strong>{address.recipientName}</strong> · {address.phoneNumber}<br />
                    <span className="muted">{address.streetAddress}, {address.city} {address.postalCode ?? ""}</span>
                  </span>
                </label>
              ))}
            </div>
          </section>

          <section className="panel" aria-labelledby="payment-title">
            <h2 id="payment-title">Payment</h2>
            <div className="choice-list">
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
          <button type="submit" disabled={placing || !addressId}>
            {placing ? "Placing order…" : "Place order"}
          </button>
        </section>
      </form>
    </div>
  );
}
