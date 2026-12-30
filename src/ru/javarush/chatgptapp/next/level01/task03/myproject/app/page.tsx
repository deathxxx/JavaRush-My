import Link from "next/link";

export default function HomePage() {
  return (
    <main className="min-h-screen flex items-center justify-center p-6">
      <div className="w-full max-w-xl rounded-2xl border border-slate-200 dark:border-slate-800 bg-white/70 dark:bg-slate-950/40 shadow-sm p-6">
        <h1 className="text-xl font-semibold tracking-tight">myproject</h1>
        <p className="mt-2 text-sm text-slate-600 dark:text-slate-300">
          Откройте учебную страницу с вкладками.
        </p>

        <div className="mt-5">
          <Link
            href="/tabs"
            prefetch={false}
            className="inline-flex items-center justify-center rounded-xl bg-sky-600 text-white px-4 py-2.5 text-sm font-semibold hover:bg-sky-700"
          >
            Go to /tabs
          </Link>
        </div>
      </div>
    </main>
  );
}