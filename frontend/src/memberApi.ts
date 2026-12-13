import { AccountRequestError, csrfRequest } from "./accountApi";
import type { SessionAccount } from "./accountApi";

export type AddressFields = {
  recipientName: string;
  phoneNumber: string;
  streetAddress: string;
  city: string;
  postalCode: string | null;
};
export type Address = AddressFields & { id: string };
export type PantryItem = { id: string; ingredient: string };

export type CartItem = {
  id: string;
  ingredient: string;
  productName: string;
  storeName: string;
  quantity: number;
  unit: string;
  soldLoose: boolean;
  packSize: number;
  productUnit: string;
  lineTotal: number;
};

export type Cart = {
  id: string | null;
  recipeName: string | null;
  servings: number | null;
  items: CartItem[];
  pantryExclusions: string[];
  subtotal: number;
};

const addresses = "/api/profile/addresses";
const pantry = "/api/pantry/items";
const cart = "/api/cart";

async function checked(response: Response, fallback: string) {
  if (response.ok) return response;
  if (response.status === 401) {
    throw new AccountRequestError("Your sign-in expired. Sign in again to continue.");
  }
  const type = response.headers.get("Content-Type");
  if (type?.includes("application/problem+json")) {
    const { detail } = await response.json() as { detail?: string };
    if (detail) throw new AccountRequestError(detail);
  }
  throw new AccountRequestError(fallback);
}

async function load<T>(path: string, fallback: string, signal: AbortSignal): Promise<T> {
  return (await checked(await fetch(path, { signal }), fallback)).json();
}

function mutate(path: string, method: string, body?: object) {
  return csrfRequest(path, {
    method,
    ...(body && { headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) }),
  });
}

export async function renameProfile(displayName: string): Promise<SessionAccount> {
  return (await checked(await mutate("/api/profile", "PATCH", { displayName }), "Could not save your name. Try again.")).json();
}

export function listAddresses(signal: AbortSignal) {
  return load<Address[]>(addresses, "Could not load your addresses.", signal);
}

export async function saveAddress(fields: AddressFields, id?: string): Promise<Address> {
  return (await checked(await mutate(id ? `${addresses}/${id}` : addresses, id ? "PUT" : "POST", fields),
    "Could not save the address. Check the fields and try again.")).json();
}

export async function removeAddress(id: string) {
  await checked(await mutate(`${addresses}/${id}`, "DELETE"), "Could not remove the address. Try again.");
}

export function listPantry(signal: AbortSignal) {
  return load<PantryItem[]>(pantry, "Could not load your pantry.", signal);
}

export async function addPantryItem(ingredient: string): Promise<PantryItem> {
  const response = await mutate(pantry, "POST", { ingredient });
  if (response.status === 409) throw new AccountRequestError("That ingredient is already in your pantry.");
  return (await checked(response, "Could not add the ingredient. Try again.")).json();
}

export async function removePantryItem(id: string) {
  await checked(await mutate(`${pantry}/${id}`, "DELETE"), "Could not remove the ingredient. Try again.");
}

export function readCart(signal: AbortSignal) {
  return load<Cart>(cart, "Could not load your cart.", signal);
}

export async function buildDemoCart(servings: number): Promise<Cart> {
  return (await checked(await mutate(`${cart}/demo-recipe?servings=${servings}`, "PUT"),
    "Could not load the recipe into your cart. Try again.")).json();
}

export async function saveCartQuantity(id: string, quantity: number): Promise<Cart> {
  return (await checked(await mutate(`${cart}/items/${id}`, "PATCH", { quantity }),
    "Could not save the quantity. Check the amount and try again.")).json();
}

export async function removeCartItem(id: string): Promise<Cart> {
  return (await checked(await mutate(`${cart}/items/${id}`, "DELETE"), "Could not remove the item. Try again.")).json();
}
