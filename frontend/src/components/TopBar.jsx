import { Link } from 'react-router-dom';
import { Bookmark, Moon, Settings, ShieldCheck, Sun } from 'lucide-react';
import { useTheme } from '../context/ThemeContext';

export default function TopBar({ title }) {
  const { dark, toggleTheme } = useTheme();

  return (
    <header className="sticky top-0 z-30 flex items-center justify-between border-b border-stone-200 bg-white/95 px-4 py-3 backdrop-blur md:hidden dark:border-zinc-800 dark:bg-zinc-950/95">
      <Link to="/" className="flex items-center gap-2">
        <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-brand-600 text-white">
          <ShieldCheck className="h-4 w-4" />
        </div>
        <span className="font-serif text-lg font-bold text-stone-950 dark:text-white">
          {title || 'PulseWire'}
        </span>
      </Link>

      <div className="flex items-center gap-1.5">
        <Link
          to="/bookmarks"
          aria-label="Bookmarks"
          className="rounded-lg p-2 text-stone-600 hover:bg-stone-100 dark:text-zinc-300 dark:hover:bg-zinc-800"
        >
          <Bookmark className="h-5 w-5" />
        </Link>
        <button
          type="button"
          onClick={toggleTheme}
          aria-label="Toggle theme"
          className="rounded-lg p-2 text-stone-600 hover:bg-stone-100 dark:text-zinc-300 dark:hover:bg-zinc-800"
        >
          {dark ? <Sun className="h-5 w-5" /> : <Moon className="h-5 w-5" />}
        </button>
        <Link
          to="/settings"
          aria-label="Settings"
          className="rounded-lg p-2 text-stone-600 hover:bg-stone-100 dark:text-zinc-300 dark:hover:bg-zinc-800"
        >
          <Settings className="h-5 w-5" />
        </Link>
      </div>
    </header>
  );
}

