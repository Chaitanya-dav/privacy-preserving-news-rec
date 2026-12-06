import { useState } from 'react';
import { Link } from 'react-router-dom';
import { UserPlus, UserCheck } from 'lucide-react';
import { followsApi } from '../services/api';
import { useToast } from '../context/ToastContext';
import { extractErrorMessage } from '../utils/formatters';
import UserAvatar from './UserAvatar';

export default function RecommendedUsers({ users = [], onFollowToggle }) {
  const { addToast } = useToast();
  const [busy, setBusy] = useState({});

  const handleToggle = async (u) => {
    setBusy((prev) => ({ ...prev, [u.username]: true }));
    try {
      if (u.followingByMe) {
        await followsApi.unfollow(u.username);
        onFollowToggle?.(u.username, false);
      } else {
        await followsApi.follow(u.username);
        onFollowToggle?.(u.username, true);
      }
    } catch (err) {
      addToast(extractErrorMessage(err, 'Could not update follow status'), 'error');
    } finally {
      setBusy((prev) => ({ ...prev, [u.username]: false }));
    }
  };

  return (
    <section className="rounded-2xl border border-stone-200 bg-white p-4 dark:border-zinc-800 dark:bg-zinc-900">
      <h3 className="mb-3 text-sm font-bold text-stone-900 dark:text-zinc-100">Suggested Readers</h3>
      {users.length === 0 ? (
        <p className="text-xs text-stone-500 dark:text-zinc-400">
          More community members will appear here as users join.
        </p>
      ) : (
        <ul className="space-y-3">
          {users.map((u) => (
            <li key={u.id} className="flex items-center justify-between gap-2.5">
              <Link to={`/profile/${u.username}`} className="flex items-center gap-2.5 min-w-0 flex-1">
                <UserAvatar name={u.name} username={u.username} imageUrl={u.profileImageUrl} size="sm" />
                <div className="min-w-0">
                  <p className="truncate text-sm font-semibold text-stone-900 dark:text-zinc-100">{u.name}</p>
                  <p className="truncate text-xs text-stone-500 dark:text-zinc-400">@{u.username}</p>
                </div>
              </Link>
              <button
                type="button"
                disabled={busy[u.username]}
                onClick={() => handleToggle(u)}
                className={`inline-flex shrink-0 items-center gap-1 rounded-full px-3 py-1 text-xs font-semibold transition ${
                  u.followingByMe
                    ? 'border border-stone-300 text-stone-700 hover:bg-stone-100 dark:border-zinc-700 dark:text-zinc-300 dark:hover:bg-zinc-800'
                    : 'bg-stone-900 text-white hover:bg-stone-700 dark:bg-zinc-100 dark:text-zinc-900 dark:hover:bg-zinc-300'
                }`}
              >
                {u.followingByMe ? <UserCheck className="h-3.5 w-3.5" /> : <UserPlus className="h-3.5 w-3.5" />}
                {u.followingByMe ? 'Following' : 'Follow'}
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

