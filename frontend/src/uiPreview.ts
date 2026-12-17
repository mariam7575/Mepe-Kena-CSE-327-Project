import { restorePreview } from "./previewAuth";
import { previewCartFacade } from "./previewCartFacade";
import type { SessionAccount } from "./accountApi";
import type { Address, AddressFields } from "./memberApi";

export const uiPreview = import.meta.env.MODE !== "app";

export const previewAccount: SessionAccount = (uiPreview && restorePreview()) || {
  id: "preview",
  displayName: "Mepe Kena",
  email: "mepekena@gmail.com",
  role: "CUSTOMER",
};

let addresses: Address[] = [];
let nextId = 1;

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
  ...previewCartFacade,
};
