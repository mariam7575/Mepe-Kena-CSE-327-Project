import { endPreview, loginPreview, registerPreview, rememberPreview, restorePreview } from "./previewAuth";
import { StrictMode, useEffect, useRef, useState } from "react";
import type { FormEvent, ReactNode } from "react";
import { createRoot } from "react-dom/client";
import { BrowserRouter, Link, NavLink, Navigate, Route, Routes, useLocation, useNavigate, useSearchParams } from "react-router-dom";
import { AccountRequestError, messageFor, readSession, register, signIn, signOut } from "./accountApi";
import type { SessionAccount } from "./accountApi";
import CartPage from "./CartPage";
import { useLoad } from "./loadState";
import { readCart } from "./memberApi";
import type { Cart } from "./memberApi";
import PantryPage from "./PantryPage";
import ProfilePage from "./ProfilePage";
import RecipeDemoPage from "./RecipeDemoPage";
import { previewAccount, uiPreview } from "./uiPreview";
import { HomePage, RecipeDetailPage, RecipeListPage } from "./recipePages";
import "./styles.css";
import { Orders, DeliveryFeed } from "./Orders";

function accountLink(path: "/login" | "/register", returnTo: string, registered = false) {
  const params = new URLSearchParams({ returnTo });
  if (registered) params.set("registered", "true");
  return `${path}?${params}`;
}

function returnPath(value: string | null) {
  if (!value?.startsWith("/") || value.startsWith("//")) return "/";
  try {
    const url = new URL(value, window.location.origin);
    if (url.origin === window.location.origin && !url.pathname.startsWith("//")
        && !/^\/(?:api|login|register)(?:\/|$)/i.test(url.pathname)) {
      return url.pathname + url.search + url.hash;
    }
  } catch {
    return "/";
  }
  return "/";
}

function AccountForm({
  mode,
  account,
  onSignIn,
}: {
  mode: "login" | "register";
  account: SessionAccount | null;
  onSignIn: (account: SessionAccount) => void;
}) {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const destination = returnPath(params.get("returnTo"));
  const signingIn = mode === "login";

  if (account) return <Navigate to={destination} replace />;

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setSubmitting(true);
    const form = new FormData(event.currentTarget);
    const email = String(form.get("email")).trim();
    const password = String(form.get("password"));
    try {
      if (signingIn) {
        onSignIn(uiPreview ? await loginPreview(email, password) : await signIn(email, password));
        navigate(destination, { replace: true });
      } else {
        if (new TextEncoder().encode(password).length > 72) {
          throw new AccountRequestError("Use a shorter password. The limit is 72 UTF-8 bytes.");
        }
        if (uiPreview) await registerPreview(String(form.get("displayName")).trim(), email, password);
        else await register(String(form.get("displayName")).trim(), email, password);
        navigate(accountLink("/login", destination, true), { replace: true });
      }
    } catch (failure) {
      setError(messageFor(failure));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="account-card" aria-labelledby="account-title">
      <h1 id="account-title">{signingIn ? "Sign in" : "Create an account"}</h1>
      {signingIn && params.get("registered") === "true" && <p role="status">Your account is ready. Sign in to continue.</p>}
      {uiPreview && <p>Demo only. Use the shared account or register with fictional details for this tab.</p>}
      <form onSubmit={submit}>
        {!signingIn && (
          <label>
            Name
            <input name="displayName" autoComplete="name" maxLength={100} required />
          </label>
        )}
        <label>
          Email
          <input type="email" name="email" autoComplete="username" autoCapitalize="none" maxLength={254} required />
        </label>
        <label>
          Password
          <input
            type="password"
            name="password"
            autoComplete={signingIn ? "current-password" : "new-password"}
            aria-describedby={signingIn ? undefined : "password-hint"}
            minLength={signingIn ? undefined : 15}
            maxLength={signingIn ? undefined : 72}
            required
          />
        </label>
        {!signingIn && <p id="password-hint" className="hint">Use at least 15 characters.</p>}
        {error && <p className="form-error" role="alert">{error}</p>}
        <button type="submit" disabled={submitting}>
          {signingIn ? (submitting ? "Signing in…" : "Sign in") : (submitting ? "Creating account…" : "Create account")}
        </button>
      </form>
      <p className="account-switch">
        {signingIn ? "New to Mepe Kena? " : "Already have an account? "}
        <Link to={accountLink(signingIn ? "/register" : "/login", destination)}>
          {signingIn ? "Create an account" : "Sign in"}
        </Link>
      </p>
    </section>
  );
}

function AccountRoute({ account, children, adminOnly = false }: {
  account: SessionAccount | null; children: ReactNode; adminOnly?: boolean;
}) {
  const { pathname, search, hash } = useLocation();
  if (!account) {
    return <Navigate to={accountLink("/login", pathname + search + hash)} replace />;
  }
  if (adminOnly && account.role !== "ADMIN") {
    return <LinkedPage title="Access restricted" detail="This page requires an administrator account." />;
  }
  return children;
}

function LinkedPage({ title, detail, backTo = "/recipes", backLabel = "Browse recipes" }: {
  title: string; detail: string; backTo?: string; backLabel?: string;
}) {
  return (
    <div className="feature-page">
      <h1>{title}</h1>
      <section className="panel">
        <p>{detail}</p>
        <Link className="text-link" to={backTo}>{backLabel}</Link>
      </section>
    </div>
  );
}

function App() {
  const [account, setAccount] = useState<SessionAccount | null | undefined>(() => uiPreview ? restorePreview() : undefined);
  const [sessionError, setSessionError] = useState("");
  const [retry, setRetry] = useState(0);
  const [logoutError, setLogoutError] = useState("");
  const [signingOut, setSigningOut] = useState(false);
  const activeAccountId = useRef<string | null>(account?.id ?? null);
  const navigate = useNavigate();
  const { pathname, search, hash } = useLocation();
  const loginLink = accountLink("/login", returnPath(pathname + search));
  const cart = useLoad(readCart, !!account);
  const cartCount = account ? cart.data?.items.length ?? 0 : 0;

  function openSession(next: SessionAccount | null) {
    if (uiPreview && next) { Object.assign(previewAccount, next); rememberPreview(next); }
    activeAccountId.current = next?.id ?? null;
    setAccount(next);
  }

  function saveCart(next: Cart) {
    if (!account || activeAccountId.current !== account.id) return false;
    cart.setData(next);
    return true;
  }

  useEffect(() => {
    if (uiPreview) return;
    const controller = new AbortController();
    readSession(controller.signal).then(next => {
      if (!controller.signal.aborted) openSession(next);
    }).catch((error: unknown) => {
      if (!controller.signal.aborted) setSessionError(messageFor(error));
    });
    return () => controller.abort();
  }, [retry]);

  async function logOut() {
    setSigningOut(true);
    setLogoutError("");
    try {
      if (uiPreview) {
        endPreview();
        window.location.replace("/login");
        return;
      }
      await signOut();
      cart.setData(undefined);
      openSession(null);
      navigate("/login", { replace: true });
    } catch (error) {
      setLogoutError(messageFor(error));
    } finally {
      setSigningOut(false);
    }
  }

  const recipeDemo = <RecipeDemoPage signedIn={!!account} cart={cart.data} loadError={cart.error}
    retry={cart.retry} onCart={saveCart} loginUrl={path => accountLink("/login", path)} />;

  return (
    <>
      <header className="site-header">
        <div className="header-content">
          <Link className="brand" to="/">Mepe Kena</Link>
          <nav className="site-nav" aria-label="Main navigation">
            {!uiPreview && <NavLink to="/" end>Home</NavLink>}
            <NavLink to="/recipes">Recipes</NavLink>
            <NavLink to="/pantry">Pantry</NavLink>
            <NavLink to="/cart">Cart <span className="cart-count" aria-live="polite" aria-atomic="true">({cartCount})</span></NavLink>
            <NavLink to="/orders">Orders</NavLink>
            <NavLink to="/profile">Profile</NavLink>
            {account?.role === "ADMIN" && <NavLink to="/admin">Admin</NavLink>}
          </nav>
          {uiPreview && account?.id === "preview" && <button className="sign-out" onClick={() => {
            const admin = account.role !== "ADMIN";
            previewAccount.role = admin ? "ADMIN" : "CUSTOMER";
            openSession({...account,role:previewAccount.role});
            navigate(admin ? "/admin" : "/orders");
          }}>Preview as {account.role === "ADMIN" ? "shopper" : "admin"}</button>}
          {(account ? (
            <button className="sign-out" onClick={logOut} disabled={signingOut}>
              {signingOut ? "Signing out…" : "Sign out"}
            </button>
          ) : account === null && !/^\/(login|register)\/?$/i.test(pathname) ? (
            <Link className="header-sign-in" to={accountLink("/login", pathname + search + hash)}>Sign in</Link>
          ) : null)}
        </div>
      </header>
      {account && <DeliveryFeed key={account.id} />}
      <main>
        {logoutError && <p className="form-error logout-error" role="alert">{logoutError}</p>}
        {account === undefined ? (
          <section className="account-card">
            {sessionError ? (
              <>
                <p role="alert">{sessionError}</p>
                <button onClick={() => { setSessionError(""); setRetry(retry + 1); }}>Retry</button>
              </>
            ) : <p role="status">Checking your session…</p>}
          </section>
        ) : (
          uiPreview && !account && !/^\/(login|register)\/?$/i.test(pathname) ?
          <Navigate to={loginLink} replace /> :
          <Routes>
            <Route path="/login" element={
              <AccountForm key="login" mode="login" account={account} onSignIn={openSession} />} />
            <Route path="/register" element={
              <AccountForm key="register" mode="register" account={account} onSignIn={openSession} />} />
            <Route path="/" element={uiPreview ? <Navigate to="/recipes" replace /> :
              <HomePage account={account} loginLink={loginLink} />} />
            <Route path="/recipes" element={uiPreview ? recipeDemo : <RecipeListPage />} />
            <Route path="/recipes/:slug" element={uiPreview ? <Navigate to="/recipes" replace /> : <RecipeDetailPage
              signedIn={!!account} loginLink={loginLink} cart={cart.data} onCart={saveCart}
              cartError={cart.error} retry={cart.retry} />} />
            <Route path="/cart-demo" element={recipeDemo} />
            <Route path="/profile" element={<AccountRoute account={account}>
              {account && <ProfilePage key={account.id} account={account} onProfile={next => {
                if (next.id === activeAccountId.current) openSession(next);
              }} />}
            </AccountRoute>} />
            <Route path="/pantry" element={<AccountRoute account={account}><PantryPage /></AccountRoute>} />
            <Route path="/cart" element={<AccountRoute account={account}>
              <CartPage cart={cart.data} loadError={cart.error} retry={cart.retry} onCart={saveCart} />
            </AccountRoute>} />
            <Route path="/checkout" element={<AccountRoute account={account}>
              <LinkedPage title="Checkout" detail="Order placement will appear here when checkout is connected."
                backTo="/cart" backLabel="Back to cart" />
            </AccountRoute>} />
            <Route path="/orders/:id?" element={<AccountRoute account={account}>
              <Orders />
            </AccountRoute>} />
            <Route path="/admin" element={<AccountRoute account={account} adminOnly>
              <Orders admin />
            </AccountRoute>} />
            <Route path="*" element={<LinkedPage title="Page not found" detail="Check the address or return to Recipes." />} />
          </Routes>
        )}
      </main>
    </>
  );
}

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <BrowserRouter>
      <App />
    </BrowserRouter>
  </StrictMode>,
);
