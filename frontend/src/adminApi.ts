import { AccountRequestError, csrfRequest } from "./accountApi";
import type { DietaryTag, RecipeSummary } from "./recipeApi";

/** Admin catalog API (Member B): recipes, ingredients, stores, products and stock. ADMIN accounts only. */

export const CATEGORIES = ["MEAT", "VEGETABLE", "HERB", "DAIRY", "SPICE", "OIL", "PULSE", "GRAIN", "PANTRY"] as const;
export const PURCHASE_TYPES = ["PACKAGED", "LOOSE", "NOT_SOLD"] as const;
export const RECIPE_UNITS = ["g", "ml", "tsp", "tbsp", "cup", "piece", "clove", "pinch"] as const;

export type IngredientFields = {
  name: string;
  category: typeof CATEGORIES[number];
  purchaseType: typeof PURCHASE_TYPES[number];
  retailUnit: "g" | "ml";
  gramsPerTsp: number | null;
  gramsPerPiece: number | null;
  commonStaple: boolean;
};
export type IngredientRow = IngredientFields & { id: number };

export type RecipeLine = { ingredient: string; quantity: number; unit: string; preparation: string | null; optional: boolean };
export type RecipeFields = {
  slug: string;
  title: string;
  cuisine: string;
  description: string;
  prepMinutes: number;
  cookMinutes: number;
  baseServings: number;
  dietaryTags: DietaryTag[];
  ingredients: RecipeLine[];
  steps: string[];
};

export type StoreRow = { code: string; name: string; storeType: string; area: string; online: boolean };
export type ProductFields = {
  storeCode: string;
  ingredient: string;
  name: string;
  packSize: number;
  packUnit: "g" | "ml";
  price: number;
  soldLoose: boolean;
  active: boolean;
  stockUnits: number;
};
export type ProductRow = ProductFields & { id: number; storeName: string };

async function send<T>(path: string, method: string, body: unknown, fallback: string): Promise<T> {
  const response = await csrfRequest(path, {
    method,
    ...(body !== undefined && { headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) }),
  });
  if (!response.ok) {
    if (response.status === 401) throw new AccountRequestError("Your sign-in expired. Sign in again to continue.");
    const problem = await response.json().catch(() => null) as { detail?: string } | null;
    const detail = problem?.detail && problem.detail !== "Invalid request content." ? problem.detail : fallback;
    throw new AccountRequestError(detail);
  }
  return response.status === 204 ? undefined as T : response.json();
}

async function load<T>(path: string, signal?: AbortSignal): Promise<T> {
  const response = await fetch(path, { signal });
  if (!response.ok) throw new AccountRequestError("Could not load the catalog. Try again.");
  return response.json();
}

export const adminApi = {
  ingredients: (signal?: AbortSignal) => load<IngredientRow[]>("/api/admin/ingredients", signal),
  saveIngredient: (fields: IngredientFields, id?: number) =>
    send<IngredientRow>(id ? `/api/admin/ingredients/${id}` : "/api/admin/ingredients", id ? "PUT" : "POST", fields,
      "Could not save the ingredient. Check the fields and try again."),

  recipes: (signal?: AbortSignal) => load<RecipeSummary[]>("/api/admin/recipes", signal),
  recipe: (slug: string) => load<RecipeFields>(`/api/admin/recipes/${encodeURIComponent(slug)}`),
  saveRecipe: (fields: RecipeFields, slug?: string) =>
    send<RecipeFields>(slug ? `/api/admin/recipes/${encodeURIComponent(slug)}` : "/api/admin/recipes", slug ? "PUT" : "POST",
      fields, "Could not save the recipe. Check every field, ingredient and step, then try again."),
  deleteRecipe: (slug: string) =>
    send<void>(`/api/admin/recipes/${encodeURIComponent(slug)}`, "DELETE", undefined, "Could not delete the recipe."),

  stores: (signal?: AbortSignal) => load<StoreRow[]>("/api/admin/stores", signal),
  setOnline: (code: string, online: boolean) =>
    send<StoreRow>(`/api/admin/stores/${code}`, "PATCH", { online }, "Could not change the store."),
  products: (signal?: AbortSignal) => load<ProductRow[]>("/api/admin/products", signal),
  saveProduct: (fields: ProductFields, id?: number) =>
    send<ProductRow>(id ? `/api/admin/products/${id}` : "/api/admin/products", id ? "PUT" : "POST", fields,
      "Could not save the product. Check the fields and try again."),
  setStock: (id: number, stockUnits: number) =>
    send<ProductRow>(`/api/admin/products/${id}/stock`, "PATCH", { stockUnits }, "Stock must be a whole number from 0."),
};
