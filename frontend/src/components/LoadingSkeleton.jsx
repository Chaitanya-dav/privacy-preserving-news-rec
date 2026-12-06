export default function LoadingSkeleton({ count = 3 }) {
  return (
    <div className="space-y-4" aria-busy="true" aria-label="Loading content">
      {Array.from({ length: count }).map((_, idx) => (
        <div
          key={idx}
          className="animate-pulse rounded-2xl border border-stone-200 bg-white p-4 dark:border-zinc-800 dark:bg-zinc-900"
        >
          <div className="flex items-center gap-3 mb-3">
            <div className="h-9 w-9 rounded-full bg-stone-200 dark:bg-zinc-800" />
            <div className="space-y-1.5 flex-1">
              <div className="h-3.5 w-32 rounded bg-stone-200 dark:bg-zinc-800" />
              <div className="h-2.5 w-20 rounded bg-stone-100 dark:bg-zinc-800/70" />
            </div>
          </div>
          <div className="h-4 w-3/4 rounded bg-stone-200 dark:bg-zinc-800 mb-2" />
          <div className="h-3.5 w-full rounded bg-stone-100 dark:bg-zinc-800/70 mb-3" />
          <div className="h-44 w-full rounded-xl bg-stone-200 dark:bg-zinc-800" />
        </div>
      ))}
    </div>
  );
}

