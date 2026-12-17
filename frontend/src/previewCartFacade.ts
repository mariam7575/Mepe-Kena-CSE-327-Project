import { AccountRequestError } from "./accountApi";
import type { Cart, CartItem, PantryItem } from "./memberApi";
import { restorePreview } from "./previewAuth";

// Resolve the shopper at request time because the module loads before sign-in.
function key(resource: "cart" | "pantry") {
  const account = restorePreview();
  if (!account) throw new AccountRequestError("Sign in to access your cart.");
  return "mepe.preview." + account.id + "." + resource;
}

function readPantry(): PantryItem[] {
  return JSON.parse(localStorage.getItem(key("pantry")) ?? "[]");
}

function savePantry(items: PantryItem[]) {
  localStorage.setItem(key("pantry"), JSON.stringify(items));
}

function readCart(): Cart {
  const saved = localStorage.getItem(key("cart"));
  return saved ? JSON.parse(saved) : {
    id: null, recipeName: null, servings: null, items: [], pantryExclusions: [], subtotal: 0,
  };
}

const ingredients = [
  { ingredient: "mustard oil", productName: "Mustard Oil 250ml", storeName: "FreshMart",
    baseQuantity: 15, packSize: 250, productUnit: "ml", soldLoose: false, packPrice: 120 },
  { ingredient: "chicken", productName: "Chicken (loose)", storeName: "DailyBazar",
    baseQuantity: 200, packSize: 100, productUnit: "g", soldLoose: true, packPrice: 32 },
  { ingredient: "onion", productName: "Onion (loose)", storeName: "FreshMart",
    baseQuantity: 150, packSize: 100, productUnit: "g", soldLoose: true, packPrice: 6 },
];

function roundedMoney(amount: number) {
  return Math.round(amount * 100) / 100;
}

function saveCart(next: Cart) {
  const cart = { ...next, subtotal: roundedMoney(next.items.reduce((sum, item) => sum + item.lineTotal, 0)) };
  localStorage.setItem(key("cart"), JSON.stringify(cart));
  return cart;
}

function priceLine(item: CartItem, quantity: number, packPrice: number): CartItem {
  const packs = item.soldLoose ? quantity / item.packSize : quantity;
  return { ...item, quantity, lineTotal: roundedMoney(packs * packPrice) };
}

export const previewCartFacade = {
  listPantry() {
    return readPantry();
  },
  addPantryItem(value: string) {
    const ingredient = value.trim().replace(/\s+/g, " ").toLowerCase();
    const pantry = readPantry();
    if (pantry.some(item => item.ingredient === ingredient)) {
      throw new AccountRequestError("That ingredient is already in your pantry.");
    }
    const item = { id: crypto.randomUUID(), ingredient };
    savePantry([...pantry, item].sort((a, b) => a.ingredient.localeCompare(b.ingredient)));
    return item;
  },
  removePantryItem(id: string) {
    savePantry(readPantry().filter(item => item.id !== id));
  },
  readCart,
  buildDemoCart(servings: number) {
    const onHand = new Set(readPantry().map(item => item.ingredient));
    const items: CartItem[] = [];
    const pantryExclusions: string[] = [];

    for (const { baseQuantity, packPrice, ...product } of ingredients) {
      if (onHand.has(product.ingredient)) {
        pantryExclusions.push(product.ingredient);
        continue;
      }
      const scaled = baseQuantity * servings / 2;
      const quantity = product.soldLoose ? scaled : Math.ceil(scaled / product.packSize);
      items.push(priceLine({
        ...product,
        id: product.ingredient,
        unit: product.soldLoose ? product.productUnit : "pack",
        quantity,
        lineTotal: 0,
      }, quantity, packPrice));
    }
    return saveCart({ id: "preview", recipeName: "Chicken Curry", servings, items, pantryExclusions, subtotal: 0 });
  },
  saveCartQuantity(id: string, quantity: number) {
    const product = ingredients.find(ingredient => ingredient.ingredient === id);
    if (!product) throw new AccountRequestError("Could not find that cart item.");
    const cart = readCart();
    const items = cart.items.map(item => item.id === id ? priceLine(item, quantity, product.packPrice) : item);
    return saveCart({ ...cart, items });
  },
  removeCartItem(id: string) {
    const cart = readCart();
    return saveCart({ ...cart, items: cart.items.filter(item => item.id !== id) });
  },
};
