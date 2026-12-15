import { useEffect, useRef, useState } from "react";
import { Link, useParams } from "react-router-dom";
import * as L from "leaflet";
import "leaflet/dist/leaflet.css";
import { csrfRequest } from "./accountApi";
import { uiPreview } from "./uiPreview";
import "./orders.css";

const stages = ["Placed", "Preparing", "Dispatched", "Delivered"];
type Update = {
  eventId: string;
  status: string;
  at: string;
  lat?: number;
  lng?: number;
};
type Order = {
  id: string;
  recipe: string;
  address: string;
  total: number;
  history: Update[];
};
const latest = (o: Order) => o.history[o.history.length - 1];
const date = (at: string) =>
  new Date(at).toLocaleString("en-GB", {
    day: "numeric",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
    timeZone: "Asia/Dhaka",
  }) + " BST";
const key = "mepe.demo.orders.v1";
function sample(): Order[] {
  const stored = localStorage.getItem(key);
  if (stored) return JSON.parse(stored);
  const orders = [
    "Chicken curry",
    "Vegetable khichuri",
    "Beef tehari",
    "Masoor dal",
  ].map((recipe, i) => ({
    recipe,
    id: String(1048 - i),
    address: ["Dhanmondi", "Banani", "Uttara", "Mirpur"][i] + ", Dhaka",
    total: [428, 285, 760, 215][i],
    history: stages.slice(0, [2, 3, 1, 4][i]).map((status, j) => ({
      status,
      eventId: i + "-" + j,
      at: new Date(
        Date.now() - ([20, 42, 4, 1560][i] - j * 9) * 60000,
      ).toISOString(),
      ...(j === 2 ? { lat: 23.789, lng: 90.404 } : {}),
    })),
  }));
  localStorage.setItem(key, JSON.stringify(orders));
  return orders;
}

function announce(order: Order) {
  window.dispatchEvent(new CustomEvent("delivery", { detail: order }));
}

export function DeliveryFeed() {
  const [notice, setNotice] = useState<Order>();
  const [offline, setOffline] = useState(false);
  useEffect(() => {
    const seen = new Set<string>();
    function receive(e: Event) {
      const order = (e as CustomEvent<Order>).detail;
      const id = latest(order).eventId;
      if (seen.has(id)) return;
      seen.add(id);
      setNotice(order);
      window.dispatchEvent(new Event("reloadOrders"));
    }
    function storage(e: StorageEvent) {
      if (e.key !== key || !e.newValue) return;
      const old: Order[] = JSON.parse(e.oldValue || "[]");
      for (const o of JSON.parse(e.newValue) as Order[])
        if (
          old.some(
            (x) => x.id === o.id && latest(x).eventId !== latest(o).eventId,
          )
        )
          announce(o);
    }
    window.addEventListener("delivery", receive);
    window.addEventListener("storage", storage);
    const stream = uiPreview ? null : new EventSource("/api/orders/events");
    if (stream) {
      stream.onmessage = (e) => {
        try {
          announce(JSON.parse(e.data));
        } catch {
          setOffline(true);
        }
      };
      stream.onerror = () => setOffline(true);
      stream.onopen = () => {
        setOffline(false);
        window.dispatchEvent(new Event("reloadOrders"));
      };
    }
    return () => {
      stream?.close();
      window.removeEventListener("delivery", receive);
      window.removeEventListener("storage", storage);
    };
  }, []);
  return (
    <div aria-live="polite">
      {offline && (
        <div className="delivery-note">
          Live updates interrupted. Reconnecting…
        </div>
      )}
      {notice && (
        <div className="delivery-note">
          <Link
            to={"/orders/" + notice.id}
            onClick={() => setNotice(undefined)}
          >
            Order #{notice.id} · {latest(notice).status}
          </Link>
          <button
            className="secondary-button"
            onClick={() => setNotice(undefined)}
          >
            Dismiss
          </button>
        </div>
      )}
    </div>
  );
}

function LocationMap({ update }: { update: Update }) {
  const ref = useRef<HTMLDivElement>(null);
  const { lat, lng } = update;
  const valid =
    typeof lat === "number" &&
    typeof lng === "number" &&
    Math.abs(lat) <= 90 &&
    Math.abs(lng) <= 180;
  const [failed, setFailed] = useState(false);
  const [retry, setRetry] = useState(0);
  useEffect(() => {
    if (!valid || !ref.current) return;
    const map = L.map(ref.current, { scrollWheelZoom: false }).setView(
      [lat, lng],
      15,
    );
    L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
      attribution:
        '© <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
    })
      .on("tileerror", () => setFailed(true))
      .addTo(map);
    L.circleMarker([lat, lng], {
      radius: 10,
      color: "#fff",
      weight: 4,
      fillColor: "#075b54",
      fillOpacity: 1,
    }).addTo(map);
    return () => {
      map.remove();
    };
  }, [lat, lng, retry, valid]);
  return (
    <section className="panel">
      <h2>Delivery location</h2>
      {valid ? (
        <>
          <div
            className="tracking-map"
            ref={ref}
            aria-label="Last reported courier location"
          />
          <p>
            {lat}, {lng}
          </p>
          {failed && (
            <div>
              Map unavailable.{" "}
              <button
                onClick={() => {
                  setFailed(false);
                  setRetry(retry + 1);
                }}
              >
                Retry
              </button>
            </div>
          )}
        </>
      ) : (
        <p>
          {update.status === "Delivered"
            ? "Delivery complete."
            : "No courier location available yet."}
        </p>
      )}
      <small>Last updated {date(update.at)}</small>
    </section>
  );
}

function Editor({
  order,
  save,
}: {
  order: Order;
  save: (order: Order) => void;
}) {
  const current = latest(order);
  const options = stages.slice(stages.indexOf(current.status) + 1);
  const [status, setStatus] = useState(options[0]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  async function submit() {
    if (
      status === "Dispatched" &&
      !window.confirm(
        "Dispatch order #" + order.id + " to " + order.address + "?",
      )
    )
      return;
    setBusy(true);
    try {
      let next: Order;
      if (uiPreview) {
        const orders = sample();
        if (
          !orders.some(
            (o) => o.id === order.id && latest(o).eventId === current.eventId,
          )
        )
          throw Error();
        const update = {
          eventId: crypto.randomUUID(),
          at: new Date().toISOString(),
          status,
          ...(status === "Dispatched" ? { lat: 23.746, lng: 90.374 } : {}),
        };
        next = { ...order, history: [...order.history, update] };
        localStorage.setItem(
          key,
          JSON.stringify(orders.map((o) => (o.id === next.id ? next : o))),
        );
        announce(next);
      } else {
        const res = await csrfRequest(
          "/api/admin/orders/" + encodeURIComponent(order.id) + "/status",
          {
            method: "PATCH",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ status, previousEventId: current.eventId }),
          },
        );
        if (!res.ok) throw Error();
        next = await res.json();
      }
      save(next);
    } catch {
      setError("Could not save this update.");
    } finally {
      setBusy(false);
    }
  }
  return options.length ? (
    <div className="delivery-actions">
      <select
        disabled={busy}
        aria-label={"New status for #" + order.id}
        value={status}
        onChange={(e) => setStatus(e.target.value)}
      >
        {options.map((s) => (
          <option key={s}>{s}</option>
        ))}
      </select>
      <button disabled={busy} onClick={submit}>
        {busy ? "Saving…" : error ? "Retry" : "Save status"}
      </button>
      {error && <span role="alert">{error}</span>}
    </div>
  ) : (
    <strong>Completed</strong>
  );
}

export function Orders({ admin = false }: { admin?: boolean }) {
  const { id } = useParams();
  const [orders, setOrders] = useState<Order[]>();
  const [filter, setFilter] = useState("All");
  const [error, setError] = useState(false);
  const [saved, setSaved] = useState("");
  const [retry, setRetry] = useState(0);
  useEffect(() => {
    let controller: AbortController;
    async function load() {
      controller?.abort();
      controller = new AbortController();
      const { signal } = controller;
      try {
        let data: Order[];
        if (uiPreview) data = sample();
        else {
          const res = await fetch(admin ? "/api/admin/orders" : "/api/orders", {
            signal,
            cache: "no-store",
          });
          if (!res.ok) throw Error();
          data = await res.json();
        }
        if (!Array.isArray(data) || data.some((o) => !o.history?.length))
          throw Error();
        if (!signal.aborted) {
          setOrders(data);
          setError(false);
        }
      } catch {
        if (!signal.aborted) setError(true);
      }
    }
    load();
    window.addEventListener("reloadOrders", load);
    return () => {
      controller.abort();
      window.removeEventListener("reloadOrders", load);
    };
  }, [admin, retry, id]);
  const shown = orders?.filter((o) =>
    id ? o.id === id : filter === "All" || latest(o).status === filter,
  );
  return (
    <div className="feature-page delivery">
      {id && (
        <Link className="text-link" to="/orders">
          ← All orders
        </Link>
      )}
      <div className="delivery-heading">
        <h1>{admin ? "Manage orders" : id ? "Order #" + id : "Your orders"}</h1>
        {uiPreview && <small>Demo data</small>}
      </div>
      {admin && (
        <div className="delivery-actions">
          {["All", ...stages].map((s) => (
            <button
              key={s}
              aria-pressed={s === filter}
              className={filter === s ? "" : "secondary-button"}
              onClick={() => setFilter(s)}
            >
              {s}
            </button>
          ))}
        </div>
      )}
      <div role="status">{saved}</div>
      {error ? (
        <div role="alert">
          Could not refresh orders.{" "}
          <button onClick={() => setRetry(retry + 1)}>Retry</button>
        </div>
      ) : (
        !orders && <p role="status">Loading orders…</p>
      )}
      {shown?.length === 0 && (
        <p>{id ? "Order unavailable." : "No orders to show."}</p>
      )}
      {shown?.map((o) => {
        const update = latest(o);
        return (
          <article key={o.id}>
            <div className="panel delivery-row">
              <div>
                <small>
                  #{o.id} · {date(o.history[0].at)}
                </small>
                <h2>{o.recipe}</h2>
                {o.address}
              </div>
              <div>
                <span
                  className={
                    "delivery-badge stage" + stages.indexOf(update.status)
                  }
                >
                  {update.status}
                </span>
                <div className="delivery-total">Tk {o.total.toFixed(2)}</div>
              </div>
              {admin ? (
                <Editor
                  key={update.eventId}
                  order={o}
                  save={(next) => {
                    setOrders((rows) =>
                      rows?.map((row) => (row.id === next.id ? next : row)),
                    );
                    setSaved("Saved #" + next.id + " · " + latest(next).status);
                  }}
                />
              ) : (
                !id && (
                  <Link className="button-link" to={"/orders/" + o.id}>
                    Track order
                  </Link>
                )
              )}
            </div>
            {id && (
              <div className="delivery-grid">
                <section className="panel">
                  <h2>Order progress</h2>
                  <ol>
                    {stages.map((s) => {
                      const entry = o.history.find((e) => e.status === s);
                      return (
                        <li
                          key={s}
                          className={entry ? "reached" : ""}
                          aria-current={
                            s === update.status ? "step" : undefined
                          }
                        >
                          <strong>{s}</strong>
                          <small>
                            {entry
                              ? date(entry.at)
                              : stages.indexOf(s) >
                                  stages.indexOf(update.status)
                                ? "Pending"
                                : "No recorded time"}
                          </small>
                        </li>
                      );
                    })}
                  </ol>
                </section>
                <LocationMap key={update.eventId} update={update} />
              </div>
            )}
          </article>
        );
      })}
    </div>
  );
}
