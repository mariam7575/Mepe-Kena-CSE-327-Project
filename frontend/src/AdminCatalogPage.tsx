import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import { messageFor } from "./accountApi";
import { adminApi, CATEGORIES, PURCHASE_TYPES, RECIPE_UNITS } from "./adminApi";
import type { IngredientFields, IngredientRow, ProductFields, ProductRow, RecipeFields, RecipeLine, StoreRow } from "./adminApi";
import { DIETARY_TAGS, tagLabel } from "./recipeApi";
import type { RecipeSummary } from "./recipeApi";

/** Admin catalog (Member B): manage products and stock, recipes and ingredients. */

type Tab = "products" | "recipes" | "ingredients";
const money = new Intl.NumberFormat("en-BD", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const label = (value: string) => value.charAt(0).toUpperCase() + value.slice(1).toLowerCase().replace("_", " ");
const numberOrNull = (value: FormDataEntryValue | null) => value === null || value === "" ? null : Number(value);

export default function AdminCatalogPage() {
  const [tab, setTab] = useState<Tab>("products");
  const [ingredients, setIngredients] = useState<IngredientRow[]>([]);
  const [error, setError] = useState("");

  useEffect(() => {
    adminApi.ingredients().then(setIngredients).catch((failure) => setError(messageFor(failure)));
  }, []);

  return (
    <div className="feature-page admin-catalog">
      <h1>Manage catalog</h1>
      <div className="segmented admin-tabs" role="tablist" aria-label="Catalog sections">
        {(["products", "recipes", "ingredients"] as Tab[]).map((name) => (
          <button key={name} role="tab" aria-selected={tab === name} className={tab === name ? "active" : ""}
                  onClick={() => setTab(name)}>
            {name === "products" ? "Products & stock" : label(name)}
          </button>
        ))}
      </div>
      {error && <p className="form-error" role="alert">{error}</p>}
      {tab === "products" && <ProductsTab ingredients={ingredients} />}
      {tab === "recipes" && <RecipesTab ingredients={ingredients} />}
      {tab === "ingredients" && <IngredientsTab ingredients={ingredients} onChange={setIngredients} />}
    </div>
  );
}

/* ---------------- products and stock ---------------- */

function ProductsTab({ ingredients }: { ingredients: IngredientRow[] }) {
  const [stores, setStores] = useState<StoreRow[]>([]);
  const [products, setProducts] = useState<ProductRow[]>();
  const [editing, setEditing] = useState<ProductRow | "new" | null>(null);
  const [filter, setFilter] = useState("");
  const [error, setError] = useState("");
  const [saved, setSaved] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    Promise.all([adminApi.stores(controller.signal), adminApi.products(controller.signal)])
      .then(([storeList, productList]) => { setStores(storeList); setProducts(productList); })
      .catch((failure) => { if (!controller.signal.aborted) setError(messageFor(failure)); });
    return () => controller.abort();
  }, []);

  function replace(row: ProductRow) {
    setProducts((list = []) => list.some((p) => p.id === row.id) ? list.map((p) => p.id === row.id ? row : p) : [...list, row]);
  }

  async function saveStock(row: ProductRow, value: string) {
    setError("");
    setSaved("");
    try {
      replace(await adminApi.setStock(row.id, Number(value)));
      setSaved(`Stock for ${row.name} saved.`);
    } catch (failure) {
      setError(messageFor(failure));
    }
  }

  async function toggleStore(store: StoreRow) {
    setError("");
    try {
      const next = await adminApi.setOnline(store.code, !store.online);
      setStores((list) => list.map((s) => s.code === next.code ? next : s));
    } catch (failure) {
      setError(messageFor(failure));
    }
  }

  const shown = products?.filter((p) =>
    !filter || `${p.name} ${p.ingredient} ${p.storeName}`.toLowerCase().includes(filter.toLowerCase()));

  return (
    <>
      <section className="panel" aria-labelledby="stores-title">
        <h2 id="stores-title">Stores</h2>
        <p className="muted">An offline store is skipped when carts are filled.</p>
        <ul className="record-list">
          {stores.map((store) => (
            <li key={store.code} className="record-row">
              <div><strong>{store.name}</strong> <span className="muted">· {store.area} · {store.online ? "online" : "offline"}</span></div>
              <button type="button" className="secondary-button" onClick={() => toggleStore(store)}>
                {store.online ? "Take offline" : "Bring online"}
              </button>
            </li>
          ))}
        </ul>
      </section>

      <section className="panel" aria-labelledby="products-title">
        <div className="section-heading">
          <h2 id="products-title">Products</h2>
          {editing === null && <button type="button" onClick={() => setEditing("new")}>Add a product</button>}
        </div>
        {error && <p className="form-error" role="alert">{error}</p>}
        {saved && <p role="status" className="muted">{saved}</p>}
        {editing !== null && (
          <ProductForm product={editing === "new" ? undefined : editing} stores={stores} ingredients={ingredients}
                       onCancel={() => setEditing(null)}
                       onSaved={(row) => { replace(row); setEditing(null); setSaved(`${row.name} saved.`); }} />
        )}
        <label className="admin-search">
          Find a product
          <input type="search" value={filter} onChange={(event) => setFilter(event.target.value)}
                 placeholder="Name, ingredient or store" />
        </label>
        {products === undefined && !error && <p role="status">Loading products…</p>}
        {shown && (
          <div className="table-scroll">
            <table className="admin-table">
              <thead>
                <tr><th>Product</th><th>Store</th><th>Ingredient</th><th>Pack</th><th>Price (Tk)</th><th>In stock</th><th>Status</th><th></th></tr>
              </thead>
              <tbody>
                {shown.map((product) => (
                  <tr key={product.id} className={product.stockUnits === 0 ? "sold-out" : undefined}>
                    <td>{product.name}</td>
                    <td>{product.storeName}</td>
                    <td>{product.ingredient}</td>
                    <td>{product.soldLoose ? `per ${product.packSize} ${product.packUnit}` : `${product.packSize} ${product.packUnit}`}</td>
                    <td className="number">{money.format(product.price)}</td>
                    <td>
                      <form className="stock-form" onSubmit={(event: FormEvent<HTMLFormElement>) => {
                        event.preventDefault();
                        saveStock(product, String(new FormData(event.currentTarget).get("stock")));
                      }}>
                        <input name="stock" type="number" min={0} step={1} defaultValue={product.stockUnits}
                               key={product.stockUnits} aria-label={`Units in stock for ${product.name}`} required />
                        <button type="submit" className="secondary-button">Save</button>
                      </form>
                    </td>
                    <td>{product.active ? (product.stockUnits === 0 ? "Sold out" : "On sale") : "Hidden"}</td>
                    <td><button type="button" className="secondary-button" onClick={() => setEditing(product)}
                                aria-label={`Edit ${product.name}`}>Edit</button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </>
  );
}

function ProductForm({ product, stores, ingredients, onSaved, onCancel }: {
  product?: ProductRow; stores: StoreRow[]; ingredients: IngredientRow[];
  onSaved: (row: ProductRow) => void; onCancel: () => void;
}) {
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const ingredient = String(form.get("ingredient"));
    const fields: ProductFields = {
      storeCode: String(form.get("storeCode")),
      ingredient,
      name: String(form.get("name")).trim(),
      packSize: Number(form.get("packSize")),
      packUnit: (ingredients.find((i) => i.name === ingredient)?.retailUnit ?? "g"),
      price: Number(form.get("price")),
      soldLoose: form.get("soldLoose") === "on",
      active: form.get("active") === "on",
      stockUnits: Number(form.get("stockUnits")),
    };
    setPending(true);
    setError("");
    try {
      onSaved(await adminApi.saveProduct(fields, product?.id));
    } catch (failure) {
      setError(messageFor(failure));
    } finally {
      setPending(false);
    }
  }

  return (
    <form className="admin-form" onSubmit={submit} aria-label={product ? `Edit ${product.name}` : "Add a product"}>
      <h3>{product ? `Edit ${product.name}` : "New product"}</h3>
      <div className="field-grid">
        <label>Store
          <select name="storeCode" defaultValue={product?.storeCode} disabled={!!product} required>
            {stores.map((s) => <option key={s.code} value={s.code}>{s.name}</option>)}
          </select>
          {product && <input type="hidden" name="storeCode" value={product.storeCode} />}
        </label>
        <label>Ingredient
          <select name="ingredient" defaultValue={product?.ingredient} disabled={!!product} required>
            {ingredients.filter((i) => i.purchaseType !== "NOT_SOLD").map((i) =>
              <option key={i.id} value={i.name}>{i.name} ({i.retailUnit})</option>)}
          </select>
          {product && <input type="hidden" name="ingredient" value={product.ingredient} />}
        </label>
        <label>Product name
          <input name="name" defaultValue={product?.name} maxLength={150} required placeholder="e.g. Turmeric Powder 200g" />
        </label>
        <label>Pack size (or priced portion for loose items)
          <input name="packSize" type="number" min={0.001} step="any" defaultValue={product?.packSize} required />
        </label>
        <label>Price (Tk)
          <input name="price" type="number" min={0} step={0.01} defaultValue={product?.price} required />
        </label>
        <label>Units in stock
          <input name="stockUnits" type="number" min={0} step={1} defaultValue={product?.stockUnits ?? 0} required />
        </label>
      </div>
      <div className="check-row">
        <label className="check"><input type="checkbox" name="soldLoose" defaultChecked={product?.soldLoose} /> Sold loose (by weight)</label>
        <label className="check"><input type="checkbox" name="active" defaultChecked={product?.active ?? true} /> On sale</label>
      </div>
      <p className="muted">The pack unit is the ingredient's own unit (g or ml), so the cart can match it.</p>
      {error && <p className="form-error" role="alert">{error}</p>}
      <div className="actions">
        <button type="submit" disabled={pending}>{pending ? "Saving…" : "Save product"}</button>
        <button type="button" className="secondary-button" onClick={onCancel} disabled={pending}>Cancel</button>
      </div>
    </form>
  );
}

/* ---------------- recipes ---------------- */

const EMPTY_RECIPE: RecipeFields = {
  slug: "", title: "", cuisine: "", description: "", prepMinutes: 10, cookMinutes: 20, baseServings: 1,
  dietaryTags: [], ingredients: [{ ingredient: "", quantity: 1, unit: "g", preparation: null, optional: false }], steps: [""],
};

function RecipesTab({ ingredients }: { ingredients: IngredientRow[] }) {
  const [recipes, setRecipes] = useState<RecipeSummary[]>();
  const [editing, setEditing] = useState<{ slug?: string; fields: RecipeFields } | null>(null);
  const [error, setError] = useState("");
  const [saved, setSaved] = useState("");

  function reload() {
    adminApi.recipes().then(setRecipes).catch((failure) => setError(messageFor(failure)));
  }
  useEffect(reload, []);

  async function edit(slug: string) {
    setError("");
    try {
      setEditing({ slug, fields: await adminApi.recipe(slug) });
    } catch (failure) {
      setError(messageFor(failure));
    }
  }

  async function remove(recipe: RecipeSummary) {
    if (!window.confirm(`Delete ${recipe.title}? Customers will no longer see it. This can't be undone.`)) return;
    setError("");
    try {
      await adminApi.deleteRecipe(recipe.slug);
      setSaved(`${recipe.title} deleted.`);
      reload();
    } catch (failure) {
      setError(messageFor(failure));
    }
  }

  if (editing) {
    return (
      <RecipeEditor key={editing.slug ?? "new"} slug={editing.slug} initial={editing.fields} ingredients={ingredients}
                    onCancel={() => setEditing(null)}
                    onSaved={(fields) => { setEditing(null); setSaved(`${fields.title} saved.`); reload(); }} />
    );
  }

  return (
    <section className="panel" aria-labelledby="recipes-title">
      <div className="section-heading">
        <h2 id="recipes-title">Recipes</h2>
        <button type="button" onClick={() => setEditing({ fields: EMPTY_RECIPE })}>Add a recipe</button>
      </div>
      {error && <p className="form-error" role="alert">{error}</p>}
      {saved && <p role="status" className="muted">{saved}</p>}
      {recipes === undefined && !error && <p role="status">Loading recipes…</p>}
      <ul className="record-list">
        {recipes?.map((recipe) => (
          <li key={recipe.slug} className="record-row">
            <div>
              <strong>{recipe.title}</strong>
              <span className="muted"> · {recipe.cuisine} · {recipe.ingredientCount} ingredients · {recipe.totalMinutes} min</span>
            </div>
            <div className="actions">
              <button type="button" className="secondary-button" onClick={() => edit(recipe.slug)}
                      aria-label={`Edit ${recipe.title}`}>Edit</button>
              <button type="button" className="danger-button" onClick={() => remove(recipe)}
                      aria-label={`Delete ${recipe.title}`}>Delete</button>
            </div>
          </li>
        ))}
      </ul>
    </section>
  );
}

function RecipeEditor({ slug, initial, ingredients, onSaved, onCancel }: {
  slug?: string; initial: RecipeFields; ingredients: IngredientRow[];
  onSaved: (fields: RecipeFields) => void; onCancel: () => void;
}) {
  const [recipe, setRecipe] = useState<RecipeFields>(initial);
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);

  const set = <K extends keyof RecipeFields>(key: K, value: RecipeFields[K]) => setRecipe((r) => ({ ...r, [key]: value }));
  const setLine = (index: number, change: Partial<RecipeLine>) =>
    set("ingredients", recipe.ingredients.map((line, i) => i === index ? { ...line, ...change } : line));
  const setStep = (index: number, text: string) => set("steps", recipe.steps.map((step, i) => i === index ? text : step));

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPending(true);
    setError("");
    try {
      onSaved(await adminApi.saveRecipe(recipe, slug));
    } catch (failure) {
      setError(messageFor(failure));
      setPending(false);
    }
  }

  return (
    <form className="panel admin-form" onSubmit={submit} aria-label={slug ? `Edit ${initial.title}` : "Add a recipe"}>
      <h2>{slug ? `Edit ${initial.title}` : "New recipe"}</h2>
      <div className="field-grid">
        <label>Title<input value={recipe.title} maxLength={150} required onChange={(e) => set("title", e.target.value)} /></label>
        <label>Web address (slug)
          <input value={recipe.slug} required disabled={!!slug} pattern="[a-z0-9]+(-[a-z0-9]+)*" maxLength={100}
                 title="Lower-case letters, numbers and dashes, e.g. chicken-korma"
                 onChange={(e) => set("slug", e.target.value)} />
        </label>
        <label>Cuisine<input value={recipe.cuisine} maxLength={50} required onChange={(e) => set("cuisine", e.target.value)} /></label>
        <label>Base servings
          <input type="number" min={1} max={10} value={recipe.baseServings} required
                 onChange={(e) => set("baseServings", Number(e.target.value))} />
        </label>
        <label>Prep minutes
          <input type="number" min={0} value={recipe.prepMinutes} required onChange={(e) => set("prepMinutes", Number(e.target.value))} />
        </label>
        <label>Cook minutes
          <input type="number" min={0} value={recipe.cookMinutes} required onChange={(e) => set("cookMinutes", Number(e.target.value))} />
        </label>
      </div>
      <label>Description
        <textarea value={recipe.description} maxLength={500} rows={2} required onChange={(e) => set("description", e.target.value)} />
      </label>
      <fieldset className="check-row">
        <legend>Dietary tags</legend>
        {DIETARY_TAGS.map((tag) => (
          <label key={tag} className="check">
            <input type="checkbox" checked={recipe.dietaryTags.includes(tag)}
                   onChange={(e) => set("dietaryTags", e.target.checked
                     ? [...recipe.dietaryTags, tag] : recipe.dietaryTags.filter((t) => t !== tag))} />
            {tagLabel(tag)}
          </label>
        ))}
      </fieldset>

      <fieldset>
        <legend>Ingredients (for the base servings)</legend>
        <datalist id="ingredient-names">{ingredients.map((i) => <option key={i.id} value={i.name} />)}</datalist>
        {recipe.ingredients.map((line, index) => (
          <div key={index} className="line-row">
            <label>Ingredient
              <input list="ingredient-names" value={line.ingredient} required
                     onChange={(e) => setLine(index, { ingredient: e.target.value })} />
            </label>
            <label>Amount
              <input type="number" min={0.001} step="any" value={line.quantity} required
                     onChange={(e) => setLine(index, { quantity: Number(e.target.value) })} />
            </label>
            <label>Unit
              <select value={line.unit} onChange={(e) => setLine(index, { unit: e.target.value })}>
                {RECIPE_UNITS.map((unit) => <option key={unit}>{unit}</option>)}
              </select>
            </label>
            <label>Preparation
              <input value={line.preparation ?? ""} maxLength={100} placeholder="e.g. finely chopped"
                     onChange={(e) => setLine(index, { preparation: e.target.value || null })} />
            </label>
            <label className="check"><input type="checkbox" checked={line.optional}
                   onChange={(e) => setLine(index, { optional: e.target.checked })} /> Optional</label>
            <button type="button" className="danger-button" disabled={recipe.ingredients.length === 1}
                    onClick={() => set("ingredients", recipe.ingredients.filter((_, i) => i !== index))}
                    aria-label={`Remove ingredient ${index + 1}`}>Remove</button>
          </div>
        ))}
        <button type="button" className="secondary-button"
                onClick={() => set("ingredients", [...recipe.ingredients, { ingredient: "", quantity: 1, unit: "g", preparation: null, optional: false }])}>
          Add an ingredient
        </button>
      </fieldset>

      <fieldset>
        <legend>Method</legend>
        <ol className="step-editor">
          {recipe.steps.map((step, index) => (
            <li key={index}>
              <textarea value={step} rows={2} maxLength={1000} required aria-label={`Step ${index + 1}`}
                        onChange={(e) => setStep(index, e.target.value)} />
              <button type="button" className="danger-button" disabled={recipe.steps.length === 1}
                      onClick={() => set("steps", recipe.steps.filter((_, i) => i !== index))}
                      aria-label={`Remove step ${index + 1}`}>Remove</button>
            </li>
          ))}
        </ol>
        <button type="button" className="secondary-button" onClick={() => set("steps", [...recipe.steps, ""])}>Add a step</button>
      </fieldset>

      {error && <p className="form-error" role="alert">{error}</p>}
      <div className="actions">
        <button type="submit" disabled={pending}>{pending ? "Saving…" : "Save recipe"}</button>
        <button type="button" className="secondary-button" onClick={onCancel} disabled={pending}>Cancel</button>
      </div>
    </form>
  );
}

/* ---------------- ingredients ---------------- */

function IngredientsTab({ ingredients, onChange }: { ingredients: IngredientRow[]; onChange: (list: IngredientRow[]) => void }) {
  const [editing, setEditing] = useState<IngredientRow | "new" | null>(null);
  const [saved, setSaved] = useState("");

  function store(row: IngredientRow) {
    const exists = ingredients.some((i) => i.id === row.id);
    onChange((exists ? ingredients.map((i) => i.id === row.id ? row : i) : [...ingredients, row])
      .sort((a, b) => a.name.localeCompare(b.name)));
    setEditing(null);
    setSaved(`${row.name} saved.`);
  }

  return (
    <section className="panel" aria-labelledby="ingredients-title">
      <div className="section-heading">
        <h2 id="ingredients-title">Ingredients</h2>
        {editing === null && <button type="button" onClick={() => setEditing("new")}>Add an ingredient</button>}
      </div>
      {saved && <p role="status" className="muted">{saved}</p>}
      {editing !== null && (
        <IngredientForm ingredient={editing === "new" ? undefined : editing} onSaved={store} onCancel={() => setEditing(null)} />
      )}
      <div className="table-scroll">
        <table className="admin-table">
          <thead><tr><th>Name</th><th>Category</th><th>Bought as</th><th>Sold in</th><th>g per tsp</th><th>g per piece</th><th></th></tr></thead>
          <tbody>
            {ingredients.map((i) => (
              <tr key={i.id}>
                <td>{i.name}{i.commonStaple && <span className="muted"> · staple</span>}</td>
                <td>{label(i.category)}</td>
                <td>{label(i.purchaseType)}</td>
                <td>{i.retailUnit}</td>
                <td className="number">{i.gramsPerTsp ?? "-"}</td>
                <td className="number">{i.gramsPerPiece ?? "-"}</td>
                <td><button type="button" className="secondary-button" onClick={() => setEditing(i)}
                            aria-label={`Edit ${i.name}`}>Edit</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}

function IngredientForm({ ingredient, onSaved, onCancel }: {
  ingredient?: IngredientRow; onSaved: (row: IngredientRow) => void; onCancel: () => void;
}) {
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const fields: IngredientFields = {
      name: ingredient?.name ?? String(form.get("name")).trim(),
      category: String(form.get("category")) as IngredientFields["category"],
      purchaseType: String(form.get("purchaseType")) as IngredientFields["purchaseType"],
      retailUnit: String(form.get("retailUnit")) as IngredientFields["retailUnit"],
      gramsPerTsp: numberOrNull(form.get("gramsPerTsp")),
      gramsPerPiece: numberOrNull(form.get("gramsPerPiece")),
      commonStaple: form.get("commonStaple") === "on",
    };
    setPending(true);
    setError("");
    try {
      onSaved(await adminApi.saveIngredient(fields, ingredient?.id));
    } catch (failure) {
      setError(messageFor(failure));
      setPending(false);
    }
  }

  return (
    <form className="admin-form" onSubmit={submit} aria-label={ingredient ? `Edit ${ingredient.name}` : "Add an ingredient"}>
      <h3>{ingredient ? `Edit ${ingredient.name}` : "New ingredient"}</h3>
      <div className="field-grid">
        <label>Name
          <input name="name" defaultValue={ingredient?.name} disabled={!!ingredient} maxLength={100} required
                 placeholder="e.g. potato" />
        </label>
        <label>Category
          <select name="category" defaultValue={ingredient?.category ?? "VEGETABLE"}>
            {CATEGORIES.map((c) => <option key={c} value={c}>{label(c)}</option>)}
          </select>
        </label>
        <label>Bought as
          <select name="purchaseType" defaultValue={ingredient?.purchaseType ?? "PACKAGED"}>
            {PURCHASE_TYPES.map((p) => <option key={p} value={p}>{label(p)}</option>)}
          </select>
        </label>
        <label>Sold in
          <select name="retailUnit" defaultValue={ingredient?.retailUnit ?? "g"}>
            <option value="g">grams (g)</option>
            <option value="ml">millilitres (ml)</option>
          </select>
        </label>
        <label>Grams per teaspoon (optional)
          <input name="gramsPerTsp" type="number" min={0.001} step="any" defaultValue={ingredient?.gramsPerTsp ?? ""} />
        </label>
        <label>Grams per piece or clove (optional)
          <input name="gramsPerPiece" type="number" min={0.001} step="any" defaultValue={ingredient?.gramsPerPiece ?? ""} />
        </label>
      </div>
      <label className="check"><input type="checkbox" name="commonStaple" defaultChecked={ingredient?.commonStaple} /> Common staple (most kitchens have it)</label>
      {error && <p className="form-error" role="alert">{error}</p>}
      <div className="actions">
        <button type="submit" disabled={pending}>{pending ? "Saving…" : "Save ingredient"}</button>
        <button type="button" className="secondary-button" onClick={onCancel} disabled={pending}>Cancel</button>
      </div>
    </form>
  );
}
