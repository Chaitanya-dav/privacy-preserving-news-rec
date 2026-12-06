import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Bell, CheckCheck } from 'lucide-react';
import { notificationsApi } from '../services/api';
import { formatRelativeTime } from '../utils/formatters';
import AppLayout from '../layouts/AppLayout';
import UserAvatar from '../components/UserAvatar';
import LoadingSkeleton from '../components/LoadingSkeleton';
import EmptyState from '../components/EmptyState';
import ErrorState from '../components/ErrorState';

export default function NotificationsPage() {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await notificationsApi.list(1);
      setItems(res.items || []);
    } catch {
      setError('Could not load notifications.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const markAll = async () => {
    try {
      await notificationsApi.markAllRead();
      setItems((prev) => prev.map((n) => ({ ...n, read: true })));
    } catch {
      // ignore
    }
  };

  const markOne = async (id) => {
    try {
      await notificationsApi.markRead(id);
      setItems((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)));
    } catch {
      // ignore
    }
  };

  return (
    <AppLayout title="Notifications">
      <div className="mb-4 flex items-center justify-between">
        <div>
          <h1 className="font-serif text-2xl font-bold text-stone-950 dark:text-white">Notifications</h1>
          <p className="text-sm text-stone-500 dark:text-zinc-400">Likes, comments, and new followers</p>
        </div>
        {items.some((n) => !n.read) && (
          <button
            type="button"
            onClick={markAll}
            className="inline-flex items-center gap-1.5 rounded-full border border-stone-200 bg-white px-3.5 py-1.5 text-xs font-semibold text-stone-700 hover:bg-stone-50 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-200"
          >
            <CheckCheck className="h-4 w-4" /> Mark all read
          </button>
        )}
      </div>

      {loading ? (
        <LoadingSkeleton count={3} />
      ) : error ? (
        <ErrorState message={error} onRetry={load} />
      ) : items.length === 0 ? (
        <EmptyState
          icon={Bell}
          title="You're all caught up"
          description="Notifications appear when people follow you, like your posts, or leave comments."
        />
      ) : (
        <ul className="divide-y divide-stone-100 overflow-hidden rounded-2xl border border-stone-200 bg-white dark:divide-zinc-800 dark:border-zinc-800 dark:bg-zinc-900">
          {items.map((n) => (
            <li
              key={n.id}
              onClick={() => !n.read && markOne(n.id)}
              className={`flex items-center gap-3 p-4 transition cursor-pointer ${
                !n.read ? 'bg-brand-50/40 dark:bg-indigo-950/20' : 'hover:bg-stone-50 dark:hover:bg-zinc-800/40'
              }`}
            >
              <Link to={`/profile/${n.actorUsername}`}>
                <UserAvatar name={n.actorName} username={n.actorUsername} imageUrl={n.actorAvatarUrl} />
              </Link>
              <div className="min-w-0 flex-1">
                <p className="text-sm text-stone-800 dark:text-zinc-200">{n.message}</p>
                <span className="text-xs text-stone-400">{formatRelativeTime(n.createdAt)}</span>
              </div>
              {!n.read && <span className="h-2 w-2 rounded-full bg-brand-600 shrink-0" />}
            </li>
          ))}
        </ul>
      )}
    </AppLayout>
  );
}

