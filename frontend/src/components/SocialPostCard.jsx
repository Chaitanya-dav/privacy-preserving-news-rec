import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Edit3, Heart, MessageCircle, Newspaper, Trash2, Check, X } from 'lucide-react';
import { likesApi, postsApi, resolveMediaUrl } from '../services/api';
import { useToast } from '../context/ToastContext';
import { capitalize, extractErrorMessage, formatRelativeTime } from '../utils/formatters';
import UserAvatar from './UserAvatar';
import CommentSection from './CommentSection';

export default function SocialPostCard({ post, onUpdated, onDeleted }) {
  const { addToast } = useToast();
  const [liked, setLiked] = useState(Boolean(post.likedByMe));
  const [likesCount, setLikesCount] = useState(post.likesCount || 0);
  const [commentsCount, setCommentsCount] = useState(post.commentsCount || 0);
  const [showComments, setShowComments] = useState(false);
  const [editing, setEditing] = useState(false);
  const [draftCaption, setDraftCaption] = useState(post.caption);
  const [saving, setSaving] = useState(false);

  const toggleLike = async () => {
    const next = !liked;
    setLiked(next);
    setLikesCount((c) => Math.max(0, c + (next ? 1 : -1)));
    try {
      const res = next
        ? await likesApi.like('POST', post.id)
        : await likesApi.unlike('POST', post.id);
      setLikesCount(res.likesCount ?? likesCount);
    } catch (err) {
      setLiked(!next);
      setLikesCount((c) => Math.max(0, c + (next ? -1 : 1)));
      addToast(extractErrorMessage(err, 'Failed to update like'), 'error');
    }
  };

  const saveEdit = async () => {
    if (!draftCaption.trim()) return;
    setSaving(true);
    try {
      const updated = await postsApi.update(post.id, { caption: draftCaption.trim() });
      setEditing(false);
      onUpdated?.(updated);
      addToast('Post updated', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err, 'Failed to update post'), 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    try {
      await postsApi.remove(post.id);
      onDeleted?.(post.id);
      addToast('Post deleted', 'info');
    } catch (err) {
      addToast(extractErrorMessage(err, 'Failed to delete post'), 'error');
    }
  };

  const postImg = resolveMediaUrl(post.imageUrl);
  const refImg = resolveMediaUrl(post.referencedNews?.imageUrl);

  return (
    <article className="rounded-2xl border border-stone-200 bg-white p-4 sm:p-5 dark:border-zinc-800 dark:bg-zinc-900">
      <div className="flex items-start justify-between gap-3">
        <div className="flex items-center gap-3 min-w-0">
          <Link to={`/profile/${post.authorUsername}`}>
            <UserAvatar name={post.authorName} username={post.authorUsername} imageUrl={post.authorAvatarUrl} />
          </Link>
          <div className="min-w-0">
            <div className="flex items-center gap-1.5 flex-wrap">
              <Link
                to={`/profile/${post.authorUsername}`}
                className="font-semibold text-sm text-stone-900 hover:underline truncate dark:text-zinc-100"
              >
                {post.authorName}
              </Link>
              <span className="text-xs text-stone-500 dark:text-zinc-400">@{post.authorUsername}</span>
              <span className="text-xs text-stone-400">· {formatRelativeTime(post.createdAt)}</span>
            </div>
            {post.visibility === 'FOLLOWERS' && (
              <span className="text-[11px] font-medium text-amber-600 dark:text-amber-400">Followers only</span>
            )}
          </div>
        </div>

        {post.ownedByMe && (
          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={() => {
                setDraftCaption(post.caption);
                setEditing((v) => !v);
              }}
              aria-label="Edit post"
              className="rounded-lg p-1.5 text-stone-400 hover:bg-stone-100 hover:text-stone-700 dark:hover:bg-zinc-800 dark:hover:text-zinc-200"
            >
              <Edit3 className="h-4 w-4" />
            </button>
            <button
              type="button"
              onClick={handleDelete}
              aria-label="Delete post"
              className="rounded-lg p-1.5 text-stone-400 hover:bg-rose-50 hover:text-rose-600 dark:hover:bg-rose-950/30"
            >
              <Trash2 className="h-4 w-4" />
            </button>
          </div>
        )}
      </div>

      {editing ? (
        <div className="mt-3 space-y-2">
          <textarea
            value={draftCaption}
            onChange={(e) => setDraftCaption(e.target.value)}
            rows={3}
            maxLength={2000}
            className="w-full rounded-xl border border-stone-200 bg-stone-50 p-3 text-sm text-stone-900 focus:border-brand-500 focus:bg-white focus:outline-none dark:border-zinc-700 dark:bg-zinc-800 dark:text-zinc-100"
          />
          <div className="flex justify-end gap-2">
            <button
              type="button"
              onClick={() => setEditing(false)}
              className="inline-flex items-center gap-1 rounded-lg border border-stone-200 px-3 py-1.5 text-xs font-medium text-stone-700 dark:border-zinc-700 dark:text-zinc-300"
            >
              <X className="h-3.5 w-3.5" /> Cancel
            </button>
            <button
              type="button"
              onClick={saveEdit}
              disabled={saving}
              className="inline-flex items-center gap-1 rounded-lg bg-brand-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-brand-700"
            >
              <Check className="h-3.5 w-3.5" /> Save
            </button>
          </div>
        </div>
      ) : (
        <p className="mt-3 whitespace-pre-wrap text-sm sm:text-[15px] leading-relaxed text-stone-800 dark:text-zinc-200 break-words">
          {post.caption}
        </p>
      )}

      {postImg && (
        <div className="mt-3 overflow-hidden rounded-xl border border-stone-100 dark:border-zinc-800">
          <img
            src={postImg}
            alt="Post attachment"
            loading="lazy"
            className="max-h-96 w-full object-cover"
          />
        </div>
      )}

      {post.referencedNews && (
        <Link
          to={`/news/${encodeURIComponent(post.referencedNews.newsId)}`}
          className="mt-3 flex items-center gap-3 rounded-xl border border-stone-200 bg-stone-50 p-3 transition hover:border-brand-500/50 dark:border-zinc-800 dark:bg-zinc-800/60"
        >
          {refImg ? (
            <img src={refImg} alt="" className="h-14 w-16 shrink-0 rounded-lg object-cover" />
          ) : (
            <div className="flex h-14 w-16 shrink-0 items-center justify-center rounded-lg bg-stone-200 dark:bg-zinc-700">
              <Newspaper className="h-5 w-5 text-stone-500" />
            </div>
          )}
          <div className="min-w-0 flex-1">
            <span className="text-[11px] font-semibold uppercase tracking-wide text-brand-600 dark:text-indigo-400">
              {capitalize(post.referencedNews.category || 'News')}
            </span>
            <p className="line-clamp-2 text-sm font-semibold text-stone-900 dark:text-zinc-100">
              {post.referencedNews.title}
            </p>
          </div>
        </Link>
      )}

      <div className="mt-3 flex items-center gap-2 border-t border-stone-100 pt-2.5 dark:border-zinc-800">
        <button
          type="button"
          onClick={toggleLike}
          className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-medium transition ${
            liked
              ? 'bg-rose-50 text-rose-600 dark:bg-rose-950/40 dark:text-rose-400'
              : 'text-stone-600 hover:bg-stone-100 dark:text-zinc-400 dark:hover:bg-zinc-800'
          }`}
        >
          <Heart className={`h-4 w-4 ${liked ? 'fill-current' : ''}`} />
          <span>{likesCount}</span>
        </button>

        <button
          type="button"
          onClick={() => setShowComments((v) => !v)}
          className="inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-medium text-stone-600 transition hover:bg-stone-100 dark:text-zinc-400 dark:hover:bg-zinc-800"
        >
          <MessageCircle className="h-4 w-4" />
          <span>{commentsCount}</span>
        </button>
      </div>

      {showComments && (
        <CommentSection
          targetType="POST"
          targetId={post.id}
          onCountChange={(delta) => setCommentsCount((c) => Math.max(0, c + delta))}
        />
      )}
    </article>
  );
}

