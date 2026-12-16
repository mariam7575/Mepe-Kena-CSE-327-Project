import { restorePreview } from "./previewAuth";
import { AccountRequestError } from "./accountApi";
import type { SessionAccount } from "./accountApi";
import type { Address, AddressFields, Cart, CartItem, PantryItem } from "./memberApi";

export const uiPreview = import.meta.env.MODE !== "app";

export const previewAccount: SessionAccount = (uiPreview && restorePreview()) || {
  id: "preview",
  displayName: "Mepe Kena",
  email: "mepekena@gmail.com",
  role: "CUSTOMER",
};

let addresses: Address[] = [];
let pantry: PantryItem[] = [];
let cart: Cart = { id: null, recipeName: null, servings: null, items: [], pantryExclusions: [], subtotal: 0 };
let nextId = 1;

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
  cart = { ...next, subtotal: roundedMoney(next.items.reduce((sum, item) => sum + item.lineTotal, 0)) };
  return cart;
}

function priceLine(item: CartItem, quantity: number, packPrice: number): CartItem {
  const packs = item.soldLoose ? quantity / item.packSize : quantity;
  return { ...item, quantity, lineTotal: roundedMoney(packs * packPrice) };
}

export const previewData = {
  renameProfile(displayName: string): SessionAccount {
    return { ...previewAccount, displayName };
  },
  listAddresses() {
    return addresses;
  },
  saveAddress(fields: AddressFields, id?: string) {
    const saved = { ...fields, id: id ?? String(nextId++) };
    addresses = id ? addresses.map(address => address.id === id ? saved : address) : [...addresses, saved];
    return saved;
  },
  removeAddress(id: string) {
    addresses = addresses.filter(address => address.id !== id);
  },
  listPantry() {
    return pantry;
  },
  addPantryItem(value: string) {
    const ingredient = value.trim().replace(/\s+/g, " ").toLowerCase();
    if (pantry.some(item => item.ingredient === ingredient)) {
      throw new AccountRequestError("That ingredient is already in your pantry.");
    }
    const item = { id: String(nextId++), ingredient };
    pantry = [...pantry, item].sort((a, b) => a.ingredient.localeCompare(b.ingredient));
    return item;
  },
  removePantryItem(id: string) {
    pantry = pantry.filter(item => item.id !== id);
  },
  readCart() {
    return cart;
  },
  buildDemoCart(servings: number) {
    const onHand = new Set(pantry.map(item => item.ingredient));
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
    const items = cart.items.map(item => item.id === id ? priceLine(item, quantity, product.packPrice) : item);
    return saveCart({ ...cart, items });
  },
  removeCartItem(id: string) {
    return saveCart({ ...cart, items: cart.items.filter(item => item.id !== id) });
  },
};
