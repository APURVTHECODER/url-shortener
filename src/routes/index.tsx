import { createFileRoute } from "@tanstack/react-router";
import { useState } from "react";

export const Route = createFileRoute("/")({
  head: () => ({
    meta: [
      { title: "Shorten URLs · High-Throughput URL Mapper" },
      {
        name: "description",
        content:
          "Create short links and test redirects against the Spring Boot URL mapping & analytics service.",
      },
      { property: "og:title", content: "High-Throughput URL Mapper" },
      {
        property: "og:description",
        content:
          "Base62 short codes, Redis read-through cache, async telemetry.",
      },
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary" },
    ],
  }),
  component: Index,
});

// Default to local Spring Boot backend; override with VITE_SHORTENER_API_URL.
const API_BASE =
  (import.meta.env.VITE_SHORTENER_API_URL as string | undefined)?.replace(
    /\/$/,
    "",
  ) ?? "http://localhost:8088";

type CreateResponse = {
  shortCode: string;
  shortUrl?: string;
  longUrl?: string;
};

function Index() {
  const [longUrl, setLongUrl] = useState("");
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState<CreateResponse | null>(null);
  const [error, setError] = useState<string | null>(null);

  const shortUrl = result
    ? result.shortUrl ?? `${API_BASE}/${result.shortCode}`
    : null;

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setResult(null);
    setLoading(true);
    try {
      const res = await fetch(`${API_BASE}/api/urls`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ longUrl }),
      });
      if (!res.ok) {
        throw new Error(`Backend returned ${res.status} ${res.statusText}`);
      }
      const data = (await res.json()) as CreateResponse;
      setResult(data);
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err);
      setError(
        `${msg}. Make sure the Spring Boot service is running at ${API_BASE} and CORS allows this origin.`,
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100">
      <div className="mx-auto max-w-2xl px-6 py-16">
        <header className="mb-10">
          <p className="mb-2 text-xs font-mono uppercase tracking-widest text-emerald-400">
            url mapping & analytics
          </p>
          <h1 className="text-3xl font-semibold tracking-tight sm:text-4xl">
            High-Throughput URL Shortener
          </h1>
          <p className="mt-3 text-sm text-slate-400">
            Talks directly to the Spring Boot backend at{" "}
            <code className="rounded bg-slate-800 px-1.5 py-0.5 text-emerald-300">
              {API_BASE}
            </code>
            . Base62 codes, Redis read-through cache, async click telemetry.
          </p>
        </header>

        <form
          onSubmit={handleSubmit}
          className="rounded-xl border border-slate-800 bg-slate-900/60 p-5 shadow-lg"
        >
          <label
            htmlFor="longUrl"
            className="mb-2 block text-sm font-medium text-slate-300"
          >
            Long URL
          </label>
          <div className="flex flex-col gap-3 sm:flex-row">
            <input
              id="longUrl"
              type="url"
              required
              placeholder="https://example.com/some/very/long/path"
              value={longUrl}
              onChange={(e) => setLongUrl(e.target.value)}
              className="flex-1 rounded-md border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-slate-100 placeholder:text-slate-500 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500"
            />
            <button
              type="submit"
              disabled={loading || !longUrl}
              className="rounded-md bg-emerald-500 px-4 py-2 text-sm font-semibold text-slate-950 transition hover:bg-emerald-400 disabled:cursor-not-allowed disabled:opacity-50"
            >
              {loading ? "Shortening…" : "Shorten"}
            </button>
          </div>
        </form>

        {error && (
          <div className="mt-6 rounded-lg border border-red-800 bg-red-950/40 p-4 text-sm text-red-200">
            {error}
          </div>
        )}

        {result && shortUrl && (
          <div className="mt-6 rounded-xl border border-emerald-800/60 bg-emerald-950/30 p-5">
            <p className="text-xs uppercase tracking-wider text-emerald-400">
              Short URL
            </p>
            <div className="mt-2 flex items-center justify-between gap-3">
              <a
                href={shortUrl}
                target="_blank"
                rel="noreferrer"
                className="truncate font-mono text-lg text-emerald-300 hover:underline"
              >
                {shortUrl}
              </a>
              <button
                type="button"
                onClick={() => navigator.clipboard.writeText(shortUrl)}
                className="rounded border border-emerald-700 px-3 py-1 text-xs text-emerald-200 hover:bg-emerald-900/40"
              >
                Copy
              </button>
            </div>
            <p className="mt-3 text-xs text-slate-400">
              Code:{" "}
              <span className="font-mono text-slate-200">
                {result.shortCode}
              </span>
              {result.longUrl && (
                <>
                  {" · "}
                  Target:{" "}
                  <span className="font-mono text-slate-300">
                    {result.longUrl}
                  </span>
                </>
              )}
            </p>
          </div>
        )}

        <section className="mt-12 rounded-xl border border-slate-800 bg-slate-900/40 p-5 text-sm text-slate-300">
          <h2 className="mb-3 text-base font-semibold text-slate-100">
            Run the backend
          </h2>
          <ol className="list-inside list-decimal space-y-1 text-slate-400">
            <li>
              <code className="text-slate-200">cd url-shortener-service</code>
            </li>
            <li>
              Start Redis + Postgres (or point{" "}
              <code className="text-slate-200">application.yml</code> at your
              own instances).
            </li>
            <li>
              <code className="text-slate-200">./mvnw spring-boot:run</code>
            </li>
            <li>
              Ensure CORS allows this app's origin (add{" "}
              <code className="text-slate-200">@CrossOrigin</code> on the
              controller or a global{" "}
              <code className="text-slate-200">WebMvcConfigurer</code>).
            </li>
          </ol>
        </section>
      </div>
    </div>
  );
}
