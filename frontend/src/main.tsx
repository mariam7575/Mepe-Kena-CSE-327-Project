import { StrictMode, useEffect, useState } from "react";
import type { FormEvent } from "react";
import { createRoot } from "react-dom/client";
import { BrowserRouter, Link, Navigate, NavLink, Route, Routes, useLocation, useNavigate, useSearchParams } from "react-router-dom";
import { AccountRequestError, readSession, register, signIn, signOut } from "./accountApi";
import type { SessionAccount } from "./accountApi";
import { HomePage, RecipeDetailPage, RecipeListPage } from "./recipePages";
import "./styles.css";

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

function messageFor(error: unknown) {
  return error instanceof AccountRequestError ? error.message : "Could not connect. Try again.";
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
        onSignIn(await signIn(email, password));
        navigate(destination, { replace: true });
      } else {
        if (new TextEncoder().encode(password).length > 72) {
          throw new AccountRequestError("Use a shorter password. The limit is 72 UTF-8 bytes.");
        }
        await register(String(form.get("displayName")).trim(), email, password);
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

function AccountLanding({ account }: { account: SessionAccount | null }) {
  const { pathname, search, hash } = useLocation();
  const currentPath = pathname + search + hash;

  if (!account && pathname !== "/") {
    return <Navigate to={accountLink("/login", currentPath)} replace />;
  }

  return (
    <section className="account-card">
      <h1>{account ? `Welcome, ${account.displayName}` : "Mepe Kena"}</h1>
      {account ? <p className="account-email">{account.email}</p> : (
        <Link className="button-link" to={accountLink("/login", currentPath)}>Sign in</Link>
      )}
    </section>
  );
}

function App() {
  const [account, setAccount] = useState<SessionAccount | null>();
  const [sessionError, setSessionError] = useState("");
  const [retry, setRetry] = useState(0);
  const [logoutError, setLogoutError] = useState("");
  const [signingOut, setSigningOut] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();
  const loginLink = accountLink("/login", returnPath(location.pathname + location.search));

  useEffect(() => {
    const controller = new AbortController();
    readSession(controller.signal).then(setAccount).catch((error: unknown) => {
      if (!controller.signal.aborted) setSessionError(messageFor(error));
    });
    return () => controller.abort();
  }, [retry]);

  async function logOut() {
    setSigningOut(true);
    setLogoutError("");
    try {
      await signOut();
      setAccount(null);
      navigate("/login", { replace: true });
    } catch (error) {
      setLogoutError(messageFor(error));
    } finally {
      setSigningOut(false);
    }
  }

  return (
    <>
      <header className="site-header">
        <div className="header-content">
          <Link className="brand" to="/">Mepe Kena</Link>
          <nav className="site-nav" aria-label="Main">
            <NavLink to="/" end>Home</NavLink>
            <NavLink to="/recipes">Recipes</NavLink>
            {account === null && <NavLink to={loginLink}>Sign in</NavLink>}
            {account && <button className="sign-out" onClick={logOut} disabled={signingOut}>
              {signingOut ? "Signing out…" : "Sign out"}
            </button>}
          </nav>
        </div>
      </header>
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
          <Routes>
            <Route path="/login" element={<AccountForm key="login" mode="login" account={account} onSignIn={setAccount} />} />
            <Route path="/register" element={<AccountForm key="register" mode="register" account={account} onSignIn={setAccount} />} />
            <Route path="/" element={<HomePage account={account} loginLink={loginLink} />} />
            <Route path="/recipes" element={<RecipeListPage />} />
            <Route path="/recipes/:slug" element={<RecipeDetailPage />} />
            <Route path="*" element={<AccountLanding account={account} />} />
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
