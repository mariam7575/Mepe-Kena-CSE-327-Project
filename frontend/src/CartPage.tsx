import { useState } from "react";
import type { FormEvent } from "react";
import { Link } from "react-router-dom";
import { messageFor } from "./accountApi";
import { LoadNotice } from "./loadState";
import { removeCartItem, saveCartQuantity } from "./memberApi";
import type { Cart, CartItem } from "./memberApi";

const money = new Intl.NumberFormat("en-BD", { minimumFractionDigits: 2, maximumFractionDigits: 2 });

export default function CartPage({ cart, loadError, retry, onCart }: {
  cart?: Cart;
  loadError: string;
  retry: () => void;
  onCart: (cart: Cart) => void;
}) {
  const [edits, setEdits] = useState<Record<string, string>>({});
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");
  const [status, setStatus] = useState("");

  const hasEdit = (item: CartItem) => edits[item.id] !== undefined && Number(edits[item.id]) !== item.quantity;

  async function update(item: CartItem, action: () => Promise<Cart>, feedback: string) {
    setPending(true);
    setError("");
    setStatus("");
    try {
      onCart(await action());
      setEdits(current => {
        const next = { ...current };
        delete next[item.id];
        return next;
      });
      setStatus(feedback);
    } catch (failure) {
      setError(messageFor(failure));
    } finally {
      setPending(false);
    }
  }

  function save(event: FormEvent<HTMLFormElement>, item: CartItem) {
    event.preventDefault();
    if (!hasEdit(item)) return;
    void update(item, () => saveCartQuantity(item.id, Number(edits[item.id])),
      `Quantity for ${item.productName} saved.`);
  }

  const dirty = cart?.items.some(hasEdit) ?? false;
  const canCheckout = !!cart?.items.length && !dirty && !pending;

  return (
    <div className="feature-page">
      <h1>Cart</h1>
      {cart === undefined ? (
        <section className="panel"><LoadNotice error={loadError} retry={retry}>Loading cart...</LoadNotice></section>
      ) : (
        <div className="cart-layout">
          <div className="cart-content">
            <section className="panel" aria-labelledby="cart-items">
              <div className="section-heading">
                <h2 id="cart-items">{cart.recipeName ?? "Items"}</h2>
                {cart.servings && <span className="muted">{cart.servings} {cart.servings === 1 ? "serving" : "servings"}</span>}
              </div>
              {cart.items.length === 0 ? (
                <>
                  <p className="muted">Your cart is empty.</p>
                  <Link className="text-link" to="/recipes">Browse recipes</Link>
                </>
              ) : (
                <ul className="record-list cart-lines">
                  {cart.items.map(item => (
                    <li key={item.id} className="cart-row">
                      <div>
                        <strong>{item.productName}</strong>
                        <p className="muted">{item.storeName}{item.soldLoose ? "" : ` · ${item.packSize} ${item.productUnit} per pack`}</p>
                      </div>
                      <strong className="line-price">{money.format(item.lineTotal)} Tk</strong>
                      <form className="cart-edit" onSubmit={event => save(event, item)}>
                        <label>
                          Quantity ({item.soldLoose ? item.unit : "packs"})
                          <input type="number" value={edits[item.id] ?? item.quantity}
                            min={item.soldLoose ? 0.001 : 1} step={item.soldLoose ? 0.001 : 1} max={999999999}
                            aria-label={`Quantity for ${item.productName} (${item.unit})`} required disabled={pending}
                            onChange={event => setEdits(current => ({ ...current, [item.id]: event.target.value }))} />
                        </label>
                        <button className="secondary-button" type="submit" disabled={!hasEdit(item) || pending}>Save quantity</button>
                        <button className="danger-button" type="button" disabled={pending}
                          aria-label={`Remove ${item.productName} from cart`}
                          onClick={() => update(item, () => removeCartItem(item.id), `Removed ${item.productName} from your cart.`)}>Remove</button>
                      </form>
                    </li>
                  ))}
                </ul>
              )}
              {error && <p className="form-error panel-message" role="alert">{error}</p>}
              {status && <p className="panel-message" role="status">{status}</p>}
            </section>
            <section className="panel" aria-labelledby="pantry-exclusions">
              <h2 id="pantry-exclusions">Skipped from your pantry</h2>
              {cart.pantryExclusions.length ? (
                <ul className="ingredient-list">{cart.pantryExclusions.map(name => <li key={name}>{name}</li>)}</ul>
              ) : <p className="muted">No pantry exclusions for this cart.</p>}
              <Link className="text-link" to="/pantry">Manage pantry</Link>
            </section>
          </div>
          <aside className="panel cart-summary" aria-labelledby="cart-summary">
            <h2 id="cart-summary">Cart summary</h2>
            <p className="subtotal" aria-live="polite"><span>Subtotal</span><strong>{money.format(cart.subtotal)} Tk</strong></p>
            {dirty && <p className="muted">Save your quantity changes to continue.</p>}
            {canCheckout
              ? <Link className="button-link" to="/checkout">Checkout</Link>
              : <button type="button" disabled>Checkout</button>}
          </aside>
        </div>
      )}
    </div>
  );
}
