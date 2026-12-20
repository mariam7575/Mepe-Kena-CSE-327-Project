export type DietaryTag = "VEGETARIAN" | "VEGAN" | "HALAL" | "GLUTEN_FREE" | "DAIRY_FREE";

export const DIETARY_TAGS: DietaryTag[] = ["VEGETARIAN", "VEGAN", "HALAL", "GLUTEN_FREE", "DAIRY_FREE"];

export type RecipeSummary = {
  slug: string;
  title: string;
  cuisine: string;
  description: string;
  totalMinutes: number;
  dietaryTags: DietaryTag[];
  ingredientCount: number;
};

export type IngredientLine = {
  name: string;
  quantity: number;
  unit: string;
  preparation: string | null;
  optional: boolean;
};

export type RecipeDetail = {
  slug: string;
  title: string;
  cuisine: string;
  description: string;
  prepMinutes: number;
  cookMinutes: number;
  baseServings: number;
  servings: number;
  dietaryTags: DietaryTag[];
  ingredients: IngredientLine[];
  steps: string[];
};

export class RecipeRequestError extends Error {}

export async function listRecipes(query: string, tag: DietaryTag | null, cuisine: string | null,
                                  signal?: AbortSignal): Promise<RecipeSummary[]> {
  const params = new URLSearchParams();
  if (query.trim()) params.set("q", query.trim());
  if (tag) params.set("tag", tag);
  if (cuisine) params.set("cuisine", cuisine);
  const response = await fetch(`/api/recipes?${params}`, { signal });
  if (!response.ok) throw new RecipeRequestError("Could not load recipes. Try again.");
  return response.json();
}

/** Every cuisine that has a recipe, for the cuisine filter. */
export async function listCuisines(signal?: AbortSignal): Promise<string[]> {
  const response = await fetch("/api/recipes/cuisines", { signal });
  if (!response.ok) throw new RecipeRequestError("Could not load cuisines.");
  return response.json();
}

export async function getRecipe(slug: string, servings: number, signal?: AbortSignal): Promise<RecipeDetail | null> {
  const response = await fetch(`/api/recipes/${encodeURIComponent(slug)}?servings=${servings}`, { signal });
  if (response.status === 404) return null;
  if (!response.ok) throw new RecipeRequestError("Could not load this recipe. Try again.");
  return response.json();
}

export function tagLabel(tag: DietaryTag) {
  const label = tag.toLowerCase().replace("_", "-");
  return label.charAt(0).toUpperCase() + label.slice(1);
}

const FRACTIONS: [number, string][] = [[0.25, "¼"], [1 / 3, "⅓"], [0.5, "½"], [2 / 3, "⅔"], [0.75, "¾"]];

/** 0.25 -> "¼", 1.5 -> "1½", 350 -> "350". */
export function formatAmount(quantity: number) {
  const whole = Math.floor(quantity);
  const rest = quantity - whole;
  if (rest < 0.01) return String(whole);
  const fraction = FRACTIONS.find(([value]) => Math.abs(value - rest) < 0.01);
  if (fraction) return `${whole || ""}${fraction[1]}`;
  return String(Math.round(quantity * 10) / 10);
}

/** Units that are shown differently: [one, many]. Every other unit is shown as it is. */
const UNIT_WORDS: Record<string, [string, string]> = {
  piece: ["", ""],
  clove: ["clove", "cloves"],
  pinch: ["pinch", "pinches"],
  cup: ["cup", "cups"],
};

/** Unit as it should read after the amount; empty for whole pieces ("2 green chilli"). */
export function formatUnit(unit: string, quantity: number) {
  const [one, many] = UNIT_WORDS[unit] ?? [unit, unit];
  return quantity > 1 ? many : one;
}
