import { useState } from "react";
import type { FormEvent } from "react";
import { messageFor } from "./accountApi";
import { LoadNotice, useLoad } from "./loadState";
import { addPantryItem, listPantry, removePantryItem } from "./memberApi";

export default function PantryPage() {
  const pantry = useLoad(listPantry);
  const [ingredient, setIngredient] = useState("");
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");
  const [status, setStatus] = useState("");

  async function add(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPending(true);
    setError("");
    setStatus("");
    try {
      const item = await addPantryItem(ingredient.trim());
      pantry.setData(list => [...(list ?? []), item].sort((a, b) => a.ingredient.localeCompare(b.ingredient)));
      setIngredient("");
      setStatus(`Added ${item.ingredient} to your pantry.`);
    } catch (failure) {
      setError(messageFor(failure));
    } finally {
      setPending(false);
    }
  }

  async function remove(id: string, name: string) {
    setPending(true);
    setError("");
    setStatus("");
    try {
      await removePantryItem(id);
      pantry.setData(list => list?.filter(item => item.id !== id));
      setStatus(`Removed ${name} from your pantry.`);
    } catch (failure) {
      setError(messageFor(failure));
    } finally {
      setPending(false);
    }
  }

  return (
    <div className="feature-page">
      <h1>Pantry</h1>
      <section className="panel" aria-labelledby="pantry-heading">
        <h2 id="pantry-heading">Ingredients you have</h2>
        <p className="muted">Ingredients on this list are skipped when you load a recipe into your cart.</p>
        {pantry.data === undefined ? (
          <LoadNotice error={pantry.error} retry={pantry.retry}>Loading pantry...</LoadNotice>
        ) : (
          <>
            <form className="inline-form" onSubmit={add}>
              <label>
                Ingredient
                <input value={ingredient} onChange={event => setIngredient(event.target.value)}
                  placeholder="e.g. mustard oil" maxLength={100} required disabled={pending} />
              </label>
              <button type="submit" disabled={pending || !ingredient.trim()}>Add ingredient</button>
            </form>
            {pantry.data.length === 0 && <p className="muted panel-message">Your pantry is empty.</p>}
            <ul className="record-list">
              {pantry.data.map(item => (
                <li key={item.id} className="record-row">
                  <strong>{item.ingredient}</strong>
                  <button className="danger-button" type="button" disabled={pending}
                    aria-label={`Remove ${item.ingredient} from pantry`}
                    onClick={() => remove(item.id, item.ingredient)}>Remove</button>
                </li>
              ))}
            </ul>
          </>
        )}
        {error && <p className="form-error panel-message" role="alert">{error}</p>}
        {status && <p className="panel-message" role="status">{status}</p>}
      </section>
    </div>
  );
}
