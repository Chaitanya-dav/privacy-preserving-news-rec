export default function FeedTabs({ activeTab, onChange, tabs }) {
  const items = tabs || [
    { id: 'for-you', label: 'For You' },
    { id: 'following', label: 'Following' },
    { id: 'latest', label: 'Latest' },
  ];

  return (
    <div
      role="tablist"
      aria-label="Feed view"
      className="flex items-center border-b border-stone-200 bg-white/95 backdrop-blur dark:border-zinc-800 dark:bg-zinc-950/95"
    >
      {items.map((tab) => {
        const active = tab.id === activeTab;
        return (
          <button
            key={tab.id}
            role="tab"
            type="button"
            aria-selected={active}
            onClick={() => onChange(tab.id)}
            className={`relative flex-1 py-3 text-center text-sm font-semibold transition ${
              active
                ? 'text-stone-950 dark:text-white'
                : 'text-stone-500 hover:text-stone-800 dark:text-zinc-400 dark:hover:text-zinc-200'
            }`}
          >
            {tab.label}
            {active && (
              <span className="absolute bottom-0 left-1/2 h-0.5 w-12 -translate-x-1/2 rounded-full bg-brand-600" />
            )}
          </button>
        );
      })}
    </div>
  );
}

