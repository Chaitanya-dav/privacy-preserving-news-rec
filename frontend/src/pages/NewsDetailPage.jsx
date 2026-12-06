import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Bookmark, ExternalLink, Heart, Share2 } from 'lucide-react';
import { bookmarksApi, likesApi, newsApi, recommendationsApi, resolveMediaUrl } from '../services/api';
import { useToast } from '../context/ToastContext';
import { capitalize, extractErrorMessage } from '../utils/formatters';
import AppLayout from '../layouts/AppLayout';
import CommentSection from '../components/CommentSection';
import CreatePostDialog from '../components/CreatePostDialog';
import LoadingSkeleton from '../components/LoadingSkeleton';
import ErrorState from '../components/ErrorState';

export default function NewsDetailPage() {
  const { id } = useParams();
  const { addToast } = useToast();
  const [article, setArticle] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [shareOpen, setShareOpen] = useState(false);

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await newsApi.getById(id);
      setArticle(data);
      recommendationsApi.recordInteraction(data.newsId, 'VIEW').catch(() => {});
    } catch (err) {
      setError(extractErrorMessage(err, 'Article not found'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, [id]);

  const toggleLike = async () => {
    if (!article) return;
    const next = !article.likedByMe;
    setArticle((prev) => ({
      ...prev,
      likedByMe: next,
      likesCount: Math.max(0, (prev.likesCount || 0) + (next ? 1 : -1)),
    }));
    try {
      const res = next
        ? await likesApi.like('NEWS', article.newsId)
        : await likesApi.unlike('NEWS', article.newsId);
      setArticle((prev) => ({ ...prev, likesCount: res.likesCount ?? prev.likesCount }));
    } catch (err) {
      addToast(extractErrorMessage(err, 'Failed to update like'), 'error');
    }
  };

  const toggleBookmark = async () => {
    if (!article) return;
    const next = !article.bookmarkedByMe;
    setArticle((prev) => ({ ...prev, bookmarkedByMe: next }));
    try {
      if (next) {
        await bookmarksApi.add(article.newsId);
        addToast('Saved to bookmarks', 'success');
      } else {
        await bookmarksApi.remove(article.newsId);
        addToast('Removed from bookmarks', 'info');
      }
    } catch (err) {
      setArticle((prev) => ({ ...prev, bookmarkedByMe: !next }));
      addToast(extractErrorMessage(err, 'Bookmark failed'), 'error');
    }
  };

  return (
    <AppLayout title="Story">
      <Link
        to="/"
        className="mb-4 inline-flex items-center gap-1.5 text-sm font-medium text-stone-600 hover:text-stone-950 dark:text-zinc-400 dark:hover:text-white"
      >
        <ArrowLeft className="h-4 w-4" /> Back to feed
      </Link>

      {loading ? (
        <LoadingSkeleton count={2} />
      ) : error ? (
        <ErrorState message={error} onRetry={load} />
      ) : article ? (
        <article className="overflow-hidden rounded-2xl border border-stone-200 bg-white p-5 sm:p-7 dark:border-zinc-800 dark:bg-zinc-900">
          <div className="mb-3 flex flex-wrap items-center gap-2 text-xs">
            <span className="rounded-full bg-brand-50 px-3 py-1 font-semibold text-brand-700 dark:bg-indigo-950/60 dark:text-indigo-300">
              {capitalize(article.category)}
            </span>
            {article.subcategory && (
              <span className="text-stone-500 dark:text-zinc-400">{capitalize(article.subcategory)}</span>
            )}
            <span className="text-stone-400">· {article.source}</span>
          </div>

          <h1 className="font-serif text-2xl sm:text-3xl font-bold leading-tight text-stone-950 dark:text-white">
            {article.title}
          </h1>

          {article.imageUrl && (
            <div className="mt-5 overflow-hidden rounded-2xl bg-stone-100 dark:bg-zinc-800">
              <img
                src={resolveMediaUrl(article.imageUrl)}
                alt={article.title}
                className="max-h-96 w-full object-cover"
              />
            </div>
          )}

          <p className="mt-5 text-base leading-relaxed text-stone-700 dark:text-zinc-300">
            {article.summary || 'No summary provided in catalogue metadata.'}
          </p>

          <div className="mt-6 flex flex-wrap items-center justify-between gap-3 border-y border-stone-100 py-3.5 dark:border-zinc-800">
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={toggleLike}
                className={`inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs font-semibold ${
                  article.likedByMe
                    ? 'bg-rose-50 text-rose-600 dark:bg-rose-950/40 dark:text-rose-400'
                    : 'bg-stone-100 text-stone-700 dark:bg-zinc-800 dark:text-zinc-300'
                }`}
              >
                <Heart className={`h-4 w-4 ${article.likedByMe ? 'fill-current' : ''}`} />
                {article.likesCount || 0}
              </button>

              <button
                type="button"
                onClick={toggleBookmark}
                className={`inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs font-semibold ${
                  article.bookmarkedByMe
                    ? 'bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-300'
                    : 'bg-stone-100 text-stone-700 dark:bg-zinc-800 dark:text-zinc-300'
                }`}
              >
                <Bookmark className={`h-4 w-4 ${article.bookmarkedByMe ? 'fill-current' : ''}`} />
                {article.bookmarkedByMe ? 'Saved' : 'Save'}
              </button>

              <button
                type="button"
                onClick={() => setShareOpen(true)}
                className="inline-flex items-center gap-1.5 rounded-full bg-stone-100 px-3.5 py-1.5 text-xs font-semibold text-stone-700 dark:bg-zinc-800 dark:text-zinc-300"
              >
                <Share2 className="h-4 w-4" /> Discuss
              </button>
            </div>

            {article.url && (
              <a
                href={article.url}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1 text-xs font-semibold text-brand-600 hover:underline dark:text-indigo-400"
              >
                Read original source <ExternalLink className="h-3.5 w-3.5" />
              </a>
            )}
          </div>

          <CommentSection targetType="NEWS" targetId={article.newsId} />
        </article>
      ) : null}

      <CreatePostDialog open={shareOpen} initialArticle={article} onClose={() => setShareOpen(false)} />
    </AppLayout>
  );
}

