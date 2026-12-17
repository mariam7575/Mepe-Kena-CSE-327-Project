import { buildCatalogCart, type Cart } from "./memberApi";
import { messageFor as cartMessage } from "./accountApi";
import { LoadNotice } from "./loadState";
import { useEffect, useState } from "react";
import { Link, useNavigate, useParams, useSearchParams } from "react-router-dom";
import type { SessionAccount } from "./accountApi";
import { DIETARY_TAGS, formatAmount, formatUnit, getRecipe, listRecipes, RecipeRequestError, tagLabel } from "./recipeApi";
import type { DietaryTag, RecipeDetail, RecipeSummary } from "./recipeApi";

function messageFor(error: unknown) {
  return error instanceof RecipeRequestError ? error.message : "Could not connect. Try again.";
}

function RecipeCard({ recipe }: { recipe: RecipeSummary }) {
  return (
    <Link className="recipe-card" to={`/recipes/${recipe.slug}`}>
      <span className="recipe-card-art" aria-hidden="true">{recipe.title.charAt(0)}</span>
      <span className="recipe-card-body">
        <span className="recipe-cuisine">{recipe.cuisine}</span>
        <span className="recipe-card-title">{recipe.title}</span>
        <span className="recipe-card-text">{recipe.description}</span>
        <span className="recipe-meta">{recipe.totalMinutes} min · {recipe.ingredientCount} ingredients</span>
        <span className="tag-row">
          {recipe.dietaryTags.map((tag) => <span key={tag} className="tag">{tagLabel(tag)}</span>)}
        </span>
      </span>
    </Link>
  );
}

export function HomePage({ account, loginLink }: { account: SessionAccount | null; loginLink: string }) {
  const [featured, setFeatured] = useState<RecipeSummary[]>([]);

  useEffect(() => {
    const controller = new AbortController();
    listRecipes("", null, controller.signal).then(setFeatured).catch(() => setFeatured([]));
    return () => controller.abort();
  }, []);

  return (
    <div className="page">
      <section className="hero">
        <p className="eyebrow">{account ? `Welcome back, ${account.displayName}` : "Cook it. We'll shop it."}</p>
        <h1>Pick a recipe. Choose your servings. Get exactly what you need.</h1>
        <p className="hero-text">
          Mepe Kena scales every recipe to the number of people you are cooking for and turns it into a grocery list.
        </p>
        <div className="hero-actions">
          <Link className="button-link" to="/recipes">Browse recipes</Link>
          {!account && <Link className="button-link secondary" to={loginLink}>Sign in</Link>}
          <Link className="button-link secondary" to="/cart-demo">Try the cart demo</Link>
        </div>
      </section>

      {featured.length > 0 && (
        <section aria-labelledby="featured-title">
          <div className="section-heading">
            <h2 id="featured-title">Featured recipes</h2>
            <Link to="/recipes">See all</Link>
          </div>
          <div className="recipe-grid">
            {featured.map((recipe) => <RecipeCard key={recipe.slug} recipe={recipe} />)}
          </div>
        </section>
      )}
    </div>
  );
}

export function RecipeListPage() {
  const [params, setParams] = useSearchParams();
  const query = params.get("q") ?? "";
  const tagParam = params.get("tag");
  const tag = DIETARY_TAGS.includes(tagParam as DietaryTag) ? tagParam as DietaryTag : null;
  const [search, setSearch] = useState(query);
  const [recipes, setRecipes] = useState<RecipeSummary[]>();
  const [error, setError] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    setError("");
    listRecipes(query, tag, controller.signal).then(setRecipes).catch((failure: unknown) => {
      if (!controller.signal.aborted) setError(messageFor(failure));
    });
    return () => controller.abort();
  }, [query, tag]);

  useEffect(() => {
    const timer = setTimeout(() => {
      if (search === query) return;
      const next = new URLSearchParams(params);
      if (search.trim()) next.set("q", search.trim()); else next.delete("q");
      setParams(next, { replace: true });
    }, 300);
    return () => clearTimeout(timer);
  }, [search, query, params, setParams]);

  function chooseTag(next: DietaryTag | null) {
    const updated = new URLSearchParams(params);
    if (next) updated.set("tag", next); else updated.delete("tag");
    setParams(updated, { replace: true });
  }

  return (
    <div className="page">
      <h1>Recipes</h1>
      <div className="recipe-filters">
        <label className="search-label">
          <span className="visually-hidden">Search recipes</span>
          <input
            type="search"
            placeholder="Search by name, cuisine or ingredient"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
          />
        </label>
        <div className="chip-row" role="group" aria-label="Filter by diet">
          <button className={`chip${tag === null ? " active" : ""}`} aria-pressed={tag === null} onClick={() => chooseTag(null)}>All</button>
          {DIETARY_TAGS.map((option) => (
            <button key={option} className={`chip${tag === option ? " active" : ""}`} aria-pressed={tag === option}
                    onClick={() => chooseTag(tag === option ? null : option)}>
              {tagLabel(option)}
            </button>
          ))}
        </div>
      </div>

      {error && <p className="form-error" role="alert">{error}</p>}
      {!error && recipes === undefined && <p role="status">Loading recipes…</p>}
      {recipes?.length === 0 && <p role="status">No recipes match. Try another word or filter.</p>}
      {recipes && recipes.length > 0 && (
        <div className="recipe-grid">
          {recipes.map((recipe) => <RecipeCard key={recipe.slug} recipe={recipe} />)}
        </div>
      )}
    </div>
  );
}

const SERVING_OPTIONS = [1, 2];

export function RecipeDetailPage({ signedIn, loginLink, cart, onCart, cartError, retry }: {
  signedIn: boolean;
  loginLink: string;
  cart?: Cart;
  onCart: (next: Cart) => boolean;
  cartError: string;
  retry: () => void;
}) {
  const navigate = useNavigate();
  const [saving, setSaving] = useState(false);
  const [failure, setFailure] = useState("");
  const { slug = "" } = useParams();
  const [params, setParams] = useSearchParams();
  const servings = SERVING_OPTIONS.includes(Number(params.get("servings"))) ? Number(params.get("servings")) : 1;
  const [recipe, setRecipe] = useState<RecipeDetail | null>();
  const [error, setError] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    setError("");
    setFailure("");
    setRecipe(undefined);
    getRecipe(slug, servings, controller.signal).then(next => {
      if (!controller.signal.aborted) setRecipe(next);
    }).catch((failure: unknown) => {
      if (!controller.signal.aborted) setError(messageFor(failure));
    });
    return () => controller.abort();
  }, [slug, servings]);

  async function addRecipe() {
    if (cart?.items.length && !window.confirm("Replace your current cart with this recipe?")) return;
    setSaving(true);
    setFailure("");
    try {
      if (onCart(await buildCatalogCart(slug, servings))) navigate("/cart");
    } catch (error) {
      setFailure(cartMessage(error));
    } finally {
      setSaving(false);
    }
  }

  if (error) return <div className="page"><p className="form-error" role="alert">{error}</p></div>;
  if (recipe === undefined) return <div className="page"><p role="status">Loading recipe…</p></div>;
  if (recipe === null) {
    return (
      <div className="page">
        <h1>Recipe not found</h1>
        <Link className="button-link" to="/recipes">Back to recipes</Link>
      </div>
    );
  }

  return (
    <div className="page">
      <Link className="back-link" to="/recipes">← All recipes</Link>
      <article className="recipe-detail">
        <header className="recipe-header">
          <span className="recipe-cuisine">{recipe.cuisine}</span>
          <h1>{recipe.title}</h1>
          <p className="hero-text">{recipe.description}</p>
          <p className="recipe-meta">
            Prep {recipe.prepMinutes} min · Cook {recipe.cookMinutes} min · Total {recipe.prepMinutes + recipe.cookMinutes} min
          </p>
          <div className="tag-row">
            {recipe.dietaryTags.map((tag) => <span key={tag} className="tag">{tagLabel(tag)}</span>)}
          </div>
        </header>

        <div className="recipe-columns">
          <section className="ingredients-panel" aria-labelledby="ingredients-title">
            <div className="section-heading">
              <h2 id="ingredients-title">Ingredients</h2>
              <div className="segmented" role="group" aria-label="Servings">
                {SERVING_OPTIONS.map((option) => (
                  <button disabled={saving} key={option} className={servings === option ? "active" : ""} aria-pressed={servings === option}
                          onClick={() => setParams({ servings: String(option) }, { replace: true })}>
                    {option} {option === 1 ? "serving" : "servings"}
                  </button>
                ))}
              </div>
            </div>
            <ul className="ingredient-list">
              {recipe.ingredients.map((line) => (
                <li key={line.name}>
                  <span className="amount">{formatAmount(line.quantity)} {formatUnit(line.unit, line.quantity)}</span>
                  <span>
                    {line.name}
                    {line.preparation && <span className="muted">, {line.preparation}</span>}
                    {line.optional && <span className="muted"> (optional)</span>}
                  </span>
                </li>
              ))}
            </ul>
            <p>Optional ingredients, water and items in your pantry are excluded.</p>
            {!signedIn ? <Link className="button-link" to={loginLink}>Sign in to add to cart</Link>
              : !cart ? <LoadNotice error={cartError} retry={retry}>Loading cart…</LoadNotice>
              : <button disabled={saving || recipe.servings !== servings || recipe.slug !== slug} onClick={addRecipe}>
                  {saving ? "Checking stock…" : failure ? "Retry" : cart.items.length ? "Replace cart" : "Add to cart"}
                </button>}
            {failure && <p className="form-error" role="alert">{failure}</p>}
          </section>

          <section aria-labelledby="steps-title">
            <h2 id="steps-title">Method</h2>
            <ol className="step-list">
              {recipe.steps.map((step, index) => <li key={index}>{step}</li>)}
            </ol>
          </section>
        </div>
      </article>
    </div>
  );
}
