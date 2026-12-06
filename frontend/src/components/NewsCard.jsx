import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Bookmark, ExternalLink, Heart, MessageCircle, Share2, Sparkles } from 'lucide-react';
import { bookmarksApi, likesApi, recommendationsApi, resolveMediaUrl } from '../services/api';
import { useToast } from '../context/ToastContext';
import { capitalize, extractErrorMessage } from '../utils/formatters';
import CommentSection from './CommentSection';

export default function NewsCard({ article, onShareToPost, onBookmarkChange }) {
  const { addToast } = useToast();
  const [liked, setLiked] = useState(Boolean(article.likedByMe));
  const [likesCount, setLikesCount] = useState(article.likesCount || 0);
  const [bookmarked, setBookmarked] = useState(Boolean(article.bookmarkedByMe));
  const [commentsCount, setCommentsCount] = useState(article.commentsCount || 0);
  const [showComments, setShowComments] = useState(false);
  const [imgFailed, setImgFailed] = useState(false);

  const imageUrl = resolveMediaUrl(article.imageUrl);

  const recordClick = () => {
    recommendationsApi.recordInteraction(article.newsId, 'CLICK').catch(() => {});
  };

  const toggleLike = async () => {
    const next = !liked;
    setLiked(next);
    setLikesCount((c) => Math.max(0, c + (next ? 1 : -1)));
    try {
      const res = next
        ? await likesApi.like('NEWS', article.newsId)
        : await likesApi.unlike('NEWS', article.newsId);
      setLikesCount(res.likesCount ?? likesCount);
      if (next) recommendationsApi.recordInteraction(article.newsId, 'LIKE').catch(() => {});
    } catch (err) {
      setLiked(!next);
      setLikesCount((c) => Math.max(0, c + (next ? -1 : 1)));
      addToast(extractErrorMessage(err, 'Could not update like'), 'error');
    }
  };

  const toggleBookmark = async () => {
    const next = !bookmarked;
    setBookmarked(next);
    try {
      if (next) {
        await bookmarksApi.add(article.newsId);
        recommendationsApi.recordInteraction(article.newsId, 'BOOKMARK').catch(() => {});
        addToast('Saved to bookmarks', 'success');
      } else {
        await bookmarksApi.remove(article.newsId);
        addToast('Removed from bookmarks', 'info');
      }
      onBookmarkChange?.(article.newsId, next);
    } catch (err) {
      setBookmarked(!next);
      addToast(extractErrorMessage(err, 'Bookmark update failed'), 'error');
    }
  };

  return (
    <article className="overflow-hidden rounded-2xl border border-stone-200 bg-white transition hover:border-stone-300 dark:border-zinc-800 dark:bg-zinc-900 dark:hover:border-zinc-700">
      <div className="p-4 sm:p-5">
        <div className="mb-2.5 flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <span className="inline-flex items-center rounded-full bg-brand-50 px-2.5 py-0.5 text-xs font-semibold text-brand-700 dark:bg-indigo-950/60 dark:text-indigo-300">
              {capitalize(article.category || 'News')}
            </span>
            {article.subcategory && (
              <span className="text-xs text-stone-500 dark:text-zinc-400">{capitalize(article.subcategory)}</span>
            )}
            <span className="text-xs text-stone-400 dark:text-zinc-500">· {article.source || 'MIND dataset'}</span>
          </div>
          {article.recommendationMode && (
            <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2 py-0.5 text-[11px] font-medium text-emerald-700 dark:bg-emerald-950/50 dark:text-emerald-300">
              <Sparkles className="h-3 w-3" />
              {article.recommendationMode === 'model' ? 'ML Ranked' : 'Topic Match'}
            </span>
          )}
        </div>

        <div className="flex flex-col gap-3 sm:flex-row sm:items-start">
          <div className="flex-1 min-w-0">
            <Link
              to={`/news/${encodeURIComponent(article.newsId)}`}
              onClick={recordClick}
              className="block group"
            >
              <h2 className="font-serif text-lg sm:text-xl font-bold leading-snug text-stone-900 group-hover:text-brand-600 dark:text-zinc-50 dark:group-hover:text-indigo-400">
                {article.title}
              </h2>
            </Link>
            {article.summary && (
              <p className="mt-1.5 line-clamp-3 text-sm leading-relaxed text-stone-600 dark:text-zinc-300">
                {article.summary}
              </p>
            )}
          </div>

          {imageUrl && !imgFailed ? (
            <Link
              to={`/news/${encodeURIComponent(article.newsId)}`}
              onClick={recordClick}
              className="block shrink-0 overflow-hidden rounded-xl bg-stone-100 dark:bg-zinc-800 sm:w-36 sm:h-28 w-full h-44"
            >
              <img
                src={imageUrl}
                alt={article.title}
                loading="lazy"
                onError={() => setImgFailed(true)}
                className="h-full w-full object-cover transition duration-300 hover:scale-105"
              />
            </Link>
          ) : null}
        </div>

        <div className="mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-stone-100 pt-3 dark:border-zinc-800">
          <div className="flex items-center gap-1 sm:gap-2">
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

            <button
              type="button"
              onClick={toggleBookmark}
              aria-label={bookmarked ? 'Remove bookmark' : 'Bookmark article'}
              className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-medium transition ${
                bookmarked
                  ? 'bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-300'
                  : 'text-stone-600 hover:bg-stone-100 dark:text-zinc-400 dark:hover:bg-zinc-800'
              }`}
            >
              <Bookmark className={`h-4 w-4 ${bookmarked ? 'fill-current' : ''}`} />
              <span className="hidden sm:inline">{bookmarked ? 'Saved' : 'Save'}</span>
            </button>

            {onShareToPost && (
              <button
                type="button"
                onClick={() => onShareToPost(article)}
                className="inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-medium text-stone-600 transition hover:bg-stone-100 dark:text-zinc-400 dark:hover:bg-zinc-800"
              >
                <Share2 className="h-4 w-4" />
                <span className="hidden sm:inline">Discuss</span>
              </button>
            )}
          </div>

          {article.url && (
            <a
              href={article.url}
              target="_blank"
              rel="noopener noreferrer"
              onClick={recordClick}
              className="inline-flex items-center gap-1 text-xs font-medium text-brand-600 hover:underline dark:text-indigo-400"
            >
              Source <ExternalLink className="h-3.5 w-3.5" />
            </a>
          )}
        </div>

        {showComments && (
          <CommentSection
            targetType="NEWS"
            targetId={article.newsId}
            onCountChange={(delta) => setCommentsCount((c) => Math.max(0, c + delta))}
          />
        )}
      </div>
    </article>
  );
}

