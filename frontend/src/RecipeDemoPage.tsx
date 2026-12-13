import { useState } from "react";
import type { FormEvent } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { messageFor } from "./accountApi";
import { LoadNotice } from "./loadState";
import { buildDemoCart } from "./memberApi";
import type { Cart } from "./memberApi";

export default function RecipeDemoPage({ signedIn, cart, loadError, retry, onCart, loginUrl }: {
  signedIn: boolean;
  cart?: Cart;
  loadError: string;
  retry: () => void;
  onCart: (cart: Cart) => boolean;
  loginUrl: (path: string) => string;
}) {
  const [params] = useSearchParams();
  const initialServings = Number(params.get("servings"));
  const [servings, setServings] = useState(String(Number.isInteger(initialServings)
    && initialServings >= 1 && initialServings <= 100 ? initialServings : 2));
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");
  const navigate = useNavigate();

  async function loadRecipe(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!signedIn) {
      navigate(loginUrl(`/cart-demo?servings=${Number(servings)}`));
      return;
    }
    setPending(true);
    setError("");
    try {
      if (onCart(await buildDemoCart(Number(servings)))) navigate("/cart");
    } catch (failure) {
      setError(messageFor(failure));
    } finally {
      setPending(false);
    }
  }

  return (
    <div className="feature-page">
      <h1>Recipes</h1>
      <section className="panel recipe-demo" aria-labelledby="demo-recipe">
        <h2 id="demo-recipe">Chicken Curry</h2>
        <form onSubmit={loadRecipe} className="inline-form">
          <label>
            Servings
            <input type="number" min={1} max={100} step={1} required value={servings} disabled={pending}
              onChange={event => setServings(event.target.value)} />
          </label>
          <button type="submit" disabled={pending || (signedIn && cart === undefined)}>
            {!signedIn ? "Sign in to load cart" : cart?.items.length ? "Replace cart" : "Load into cart"}
          </button>
        </form>
        {signedIn && cart === undefined && <div className="panel-message">
          <LoadNotice error={loadError} retry={retry}>Loading cart...</LoadNotice>
        </div>}
        {error && <p className="form-error panel-message" role="alert">{error}</p>}
      </section>
    </div>
  );
}
