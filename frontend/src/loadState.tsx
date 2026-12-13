import { useEffect, useState } from "react";
import { messageFor } from "./accountApi";

export function useLoad<T>(load: (signal: AbortSignal) => Promise<T>, enabled = true) {
  const [data, setData] = useState<T>();
  const [error, setError] = useState("");
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    if (!enabled) {
      setData(undefined);
      setError("");
      return;
    }
    const controller = new AbortController();
    load(controller.signal).then(value => {
      if (!controller.signal.aborted) setData(value);
    }).catch(failure => {
      if (!controller.signal.aborted) setError(messageFor(failure));
    });
    return () => controller.abort();
  }, [attempt, enabled, load]);

  function retry() {
    setError("");
    setAttempt(value => value + 1);
  }

  return { data, setData, error, retry };
}

export function LoadNotice({ error, retry, children }: { error: string; retry: () => void; children: string }) {
  if (!error) return <p role="status">{children}</p>;
  return (
    <div className="retry-state">
      <p className="form-error" role="alert">{error}</p>
      <button type="button" onClick={retry}>Retry</button>
    </div>
  );
}
