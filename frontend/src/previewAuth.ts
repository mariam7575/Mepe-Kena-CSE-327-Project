import { AccountRequestError } from "./accountApi";
import type { SessionAccount } from "./accountApi";

const sessionKey = "mepe.preview.session";
const shared: SessionAccount = {
  id: "preview", displayName: "Mepe Kena", email: "mepekena@gmail.com", role: "CUSTOMER",
};
const userKey = (email: string) => "mepe.preview.user." + email.toLowerCase();

// Preview only. Spring handles authentication in app mode.
async function fingerprint(password: string, salt: string) {
  const bytes = new TextEncoder().encode(salt + password);
  return Array.from(new Uint8Array(await crypto.subtle.digest("SHA-256", bytes))).join(".");
}

export function restorePreview(): SessionAccount | null {
  const saved = sessionStorage.getItem(sessionKey);
  return saved ? JSON.parse(saved) : null;
}

export function rememberPreview(account: SessionAccount) {
  sessionStorage.setItem(sessionKey, JSON.stringify(account));
}

export function endPreview() {
  sessionStorage.removeItem(sessionKey);
}

export async function registerPreview(displayName: string, email: string, password: string) {
  if (!displayName) throw new AccountRequestError("Enter your name.");
  if (email.toLowerCase() === shared.email || sessionStorage.getItem(userKey(email))) {
    throw new AccountRequestError("That email is already registered. Sign in instead.");
  }
  const id = crypto.randomUUID();
  const account: SessionAccount = { id, displayName, email, role: "CUSTOMER" };
  sessionStorage.setItem(userKey(email), JSON.stringify({ account, hash: await fingerprint(password, id) }));
}

export async function loginPreview(email: string, password: string): Promise<SessionAccount> {
  if (email.toLowerCase() === shared.email && password === "1234") return { ...shared };
  const saved = sessionStorage.getItem(userKey(email));
  if (saved) {
    const { account, hash } = JSON.parse(saved);
    if (hash === await fingerprint(password, account.id)) return account;
  }
  throw new AccountRequestError("The email or password is incorrect.");
}
