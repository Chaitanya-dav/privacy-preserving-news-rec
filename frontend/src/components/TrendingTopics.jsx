import { Hash } from 'lucide-react';
import { capitalize } from '../utils/formatters';

export default function TrendingTopics({ categories = [], activeCategory = '', onSelectCategory }) {
  return (
    <section className="rounded-2xl border border-stone-200 bg-white p-4 dark:border-zinc-800 dark:bg-zinc-900">
      <div className="mb-3 flex items-center justify-between">
        <h3 className="text-sm font-bold text-stone-900 dark:text-zinc-100">Popular Categories</h3>
        {activeCategory && (
          <button
            type="button"
            onClick={() => onSelectCategory('')}
            className="text-xs font-medium text-brand-600 hover:underline dark:text-indigo-400"
          >
            Reset
          </button>
        )}
      </div>
      {categories.length === 0 ? (
        <p className="text-xs text-stone-500 dark:text-zinc-400">Categories load when the news catalogue is online.</p>
      ) : (
        <div className="space-y-1">
          {categories.map((item) => {
            const selected = activeCategory.toLowerCase() === item.category.toLowerCase();
            return (
              <button
                key={item.category}
                type="button"
                onClick={() => onSelectCategory(selected ? '' : item.category)}
                className={`flex w-full items-center justify-between rounded-xl px-3 py-2 text-left text-sm transition ${
                  selected
                    ? 'bg-brand-50 text-brand-700 font-semibold dark:bg-indigo-950/60 dark:text-indigo-300'
                    : 'text-stone-700 hover:bg-stone-100 dark:text-zinc-300 dark:hover:bg-zinc-800'
                }`}
              >
                <span className="inline-flex items-center gap-2">
                  <Hash className="h-3.5 w-3.5 text-stone-400" />
                  {capitalize(item.category)}
                </span>
                <span className="text-xs text-stone-400 dark:text-zinc-500">{item.count} stories</span>
              </button>
            );
          })}
        </div>
      )}
    </section>
  );
}

