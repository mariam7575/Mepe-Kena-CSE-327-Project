export type SessionAccount = {
  id: string;
  displayName: string;
  email: string;
  role: "CUSTOMER" | "ADMIN";
};

export class AccountRequestError extends Error {}

export function messageFor(error: unknown) {
  return error instanceof AccountRequestError ? error.message : "Could not connect. Try again.";
}

export async function readSession(signal?: AbortSignal): Promise<SessionAccount | null> {
  const response = await fetch("/api/auth/session", { signal });
  if (response.status === 401) return null;
  if (!response.ok) throw new AccountRequestError("Could not check your sign-in session.");
  return response.json();
}

export async function csrfRequest(path: string, options: RequestInit) {
  const tokenResponse = await fetch("/api/auth/csrf");
  if (!tokenResponse.ok) throw new AccountRequestError("Could not connect. Try again.");
  const { headerName, token } = await tokenResponse.json() as { headerName: string; token: string };
  const headers = new Headers(options.headers);
  headers.set(headerName, token);

  const response = await fetch(path, { ...options, headers });
  if (response.status === 403) {
    throw new AccountRequestError("Your session changed. Try again.");
  }
  return response;
}

function post(action: string, body?: BodyInit, contentType?: string) {
  const headers = contentType ? { "Content-Type": contentType } : undefined;
  return csrfRequest(`/api/auth/${action}`, { method: "POST", headers, body });
}

export async function signIn(email: string, password: string): Promise<SessionAccount> {
  const response = await post("login", new URLSearchParams({ email, password }));
  if (response.status === 401) throw new AccountRequestError("The email or password is incorrect.");
  if (!response.ok) throw new AccountRequestError("Could not sign in. Try again.");

  const account = await readSession();
  if (!account) throw new AccountRequestError("Your session could not be started. Try again.");
  return account;
}

export async function register(displayName: string, email: string, password: string) {
  const response = await post("register", JSON.stringify({ displayName, email, password }), "application/json");
  if (response.status === 409) throw new AccountRequestError("This email is already registered. Sign in to continue.");
  if (response.status === 400) throw new AccountRequestError("Check your name, email, and password and try again.");
  if (!response.ok) throw new AccountRequestError("Could not create your account. Try again.");
}

export async function signOut() {
  const response = await post("logout");
  if (!response.ok) throw new AccountRequestError("Could not sign out. Try again.");
}
