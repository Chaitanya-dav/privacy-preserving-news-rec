import { AlertTriangle, RefreshCw } from 'lucide-react';

export default function ErrorState({ message = 'Could not load data.', onRetry }) {
  return (
    <div className="flex flex-col items-center justify-center rounded-2xl border border-rose-200 bg-rose-50/70 px-6 py-10 text-center dark:border-rose-900/50 dark:bg-rose-950/20">
      <AlertTriangle className="h-7 w-7 text-rose-600 dark:text-rose-400 mb-2" />
      <p className="text-sm font-medium text-rose-900 dark:text-rose-200">{message}</p>
      {onRetry && (
        <button
          type="button"
          onClick={onRetry}
          className="mt-3 inline-flex items-center gap-1.5 rounded-lg bg-rose-600 px-3.5 py-2 text-xs font-medium text-white hover:bg-rose-700"
        >
          <RefreshCw className="h-3.5 w-3.5" />
          Try again
        </button>
      )}
    </div>
  );
}

