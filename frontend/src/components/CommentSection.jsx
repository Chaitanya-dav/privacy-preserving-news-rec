import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Send, Trash2 } from 'lucide-react';
import { commentsApi } from '../services/api';
import { useToast } from '../context/ToastContext';
import { extractErrorMessage, formatRelativeTime } from '../utils/formatters';
import UserAvatar from './UserAvatar';

export default function CommentSection({ targetType, targetId, onCountChange }) {
  const { addToast } = useToast();
  const [comments, setComments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [content, setContent] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const load = async () => {
    setLoading(true);
    try {
      const data = await commentsApi.list(targetType, targetId, 1);
      setComments(data.items || []);
    } catch (err) {
      addToast(extractErrorMessage(err, 'Could not load comments'), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, [targetType, targetId]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!content.trim()) return;
    setSubmitting(true);
    try {
      const created = await commentsApi.create({ targetType, targetId, content: content.trim() });
      setComments((prev) => [created, ...prev]);
      setContent('');
      onCountChange?.(1);
    } catch (err) {
      addToast(extractErrorMessage(err, 'Failed to post comment'), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (commentId) => {
    try {
      await commentsApi.remove(commentId);
      setComments((prev) => prev.filter((c) => c.id !== commentId));
      onCountChange?.(-1);
    } catch (err) {
      addToast(extractErrorMessage(err, 'Failed to delete comment'), 'error');
    }
  };

  return (
    <div className="mt-3 border-t border-stone-100 pt-3 dark:border-zinc-800">
      <form onSubmit={handleSubmit} className="flex items-center gap-2">
        <input
          type="text"
          value={content}
          onChange={(e) => setContent(e.target.value)}
          placeholder="Write a thoughtful comment…"
          maxLength={1000}
          className="flex-1 rounded-full border border-stone-200 bg-stone-50 px-3.5 py-2 text-sm text-stone-900 placeholder-stone-400 focus:border-brand-500 focus:bg-white focus:outline-none dark:border-zinc-700 dark:bg-zinc-800 dark:text-zinc-100"
        />
        <button
          type="submit"
          disabled={submitting || !content.trim()}
          aria-label="Post comment"
          className="inline-flex h-9 w-9 items-center justify-center rounded-full bg-brand-600 text-white transition hover:bg-brand-700 disabled:opacity-40"
        >
          <Send className="h-4 w-4" />
        </button>
      </form>

      {loading ? (
        <p className="mt-3 text-xs text-stone-400">Loading comments…</p>
      ) : comments.length === 0 ? (
        <p className="mt-3 text-xs text-stone-500 dark:text-zinc-400">No comments yet. Start the discussion.</p>
      ) : (
        <ul className="mt-3 space-y-2.5">
          {comments.map((c) => (
            <li key={c.id} className="flex items-start gap-2.5 text-sm">
              <Link to={`/profile/${c.authorUsername}`}>
                <UserAvatar name={c.authorName} username={c.authorUsername} imageUrl={c.authorAvatarUrl} size="sm" />
              </Link>
              <div className="flex-1 rounded-xl bg-stone-100/80 px-3 py-2 dark:bg-zinc-800/80">
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-1.5 min-w-0">
                    <Link
                      to={`/profile/${c.authorUsername}`}
                      className="font-semibold text-stone-900 hover:underline truncate dark:text-zinc-100"
                    >
                      {c.authorName}
                    </Link>
                    <span className="text-xs text-stone-400">· {formatRelativeTime(c.createdAt)}</span>
                  </div>
                  {c.ownedByMe && (
                    <button
                      type="button"
                      onClick={() => handleDelete(c.id)}
                      aria-label="Delete comment"
                      className="text-stone-400 hover:text-rose-600"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  )}
                </div>
                <p className="mt-0.5 text-stone-700 dark:text-zinc-300 break-words">{c.content}</p>
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

