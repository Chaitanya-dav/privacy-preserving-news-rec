import { useCallback, useEffect, useState } from 'react';
import { Info, Newspaper, PenSquare } from 'lucide-react';
import { Link } from 'react-router-dom';
import { feedApi } from '../services/api';
import AppLayout from '../layouts/AppLayout';
import FeedTabs from '../components/FeedTabs';
import NewsCard from '../components/NewsCard';
import SocialPostCard from '../components/SocialPostCard';
import LoadingSkeleton from '../components/LoadingSkeleton';
import EmptyState from '../components/EmptyState';
import ErrorState from '../components/ErrorState';
import CreatePostDialog from '../components/CreatePostDialog';

export default function FeedPage({ initialTab = 'for-you' }) {
  const [tab, setTab] = useState(initialTab);
  const [category, setCategory] = useState('');
  const [page, setPage] = useState(1);
  const [items, setItems] = useState([]);
  const [hasMore, setHasMore] = useState(false);
  const [recMode, setRecMode] = useState('');
  const [recNotice, setRecNotice] = useState('');
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState('');
  const [shareArticle, setShareArticle] = useState(null);

  useEffect(() => {
    setTab(initialTab);
  }, [initialTab]);

  const loadFeed = useCallback(
    async (targetPage = 1, append = false) => {
      if (append) setLoadingMore(true);
      else setLoading(true);
      setError('');
      try {
        const res = await feedApi.getFeed({ tab, category, page: targetPage, size: 14 });
        setItems((prev) => (append ? [...prev, ...(res.items || [])] : res.items || []));
        setHasMore(Boolean(res.hasMore));
        setRecMode(res.recommendationMode || '');
        setRecNotice(res.recommendationNotice || '');
        setPage(targetPage);
      } catch {
        setError('Unable to load your feed right now.');
      } finally {
        setLoading(false);
        setLoadingMore(false);
      }
    },
    [tab, category]
  );

  useEffect(() => {
    loadFeed(1, false);
  }, [loadFeed]);

  const handlePostCreated = (newPost) => {
    setItems((prev) => [{ id: `post-${newPost.id}`, itemType: 'POST', post: newPost }, ...prev]);
  };

  const handlePostUpdated = (updated) => {
    setItems((prev) =>
      prev.map((item) => (item.itemType === 'POST' && item.post?.id === updated.id ? { ...item, post: updated } : item))
    );
  };

  const handlePostDeleted = (postId) => {
    setItems((prev) => prev.filter((item) => !(item.itemType === 'POST' && item.post?.id === postId)));
  };

  return (
    <AppLayout
      title="Home"
      activeCategory={category}
      onSelectCategory={(c) => setCategory(c)}
      onPostCreated={handlePostCreated}
    >
      <div className="sticky top-[57px] md:top-0 z-20 -mx-3 sm:mx-0 mb-4 overflow-hidden sm:rounded-2xl border border-stone-200 dark:border-zinc-800">
        <FeedTabs activeTab={tab} onChange={setTab} />
      </div>

      {category && (
        <div className="mb-4 flex items-center justify-between rounded-xl border border-brand-500/20 bg-brand-50/70 px-3.5 py-2 text-xs font-medium text-brand-700 dark:bg-indigo-950/40 dark:text-indigo-300">
          <span>Filtering by topic: #{category}</span>
          <button type="button" onClick={() => setCategory('')} className="underline">
            Clear filter
          </button>
        </div>
      )}

      {tab === 'for-you' && recNotice && (
        <div className="mb-4 flex items-start gap-2.5 rounded-xl border border-stone-200 bg-white px-3.5 py-2.5 text-xs text-stone-600 dark:border-zinc-800 dark:bg-zinc-900 dark:text-zinc-300">
          <Info className="h-4 w-4 shrink-0 text-brand-600 mt-0.5" />
          <div>
            <span className="font-semibold text-stone-800 dark:text-zinc-100">
              Ranking mode ({recMode || 'fallback'}):{' '}
            </span>
            {recNotice}
          </div>
        </div>
      )}

      {loading ? (
        <LoadingSkeleton count={4} />
      ) : error ? (
        <ErrorState message={error} onRetry={() => loadFeed(1, false)} />
      ) : items.length === 0 ? (
        <EmptyState
          icon={Newspaper}
          title={tab === 'following' ? 'Your following feed is quiet' : 'No stories match this filter'}
          description={
            tab === 'following'
              ? 'Follow readers in Explore or publish a post to see updates here.'
              : 'Try clearing the topic filter or exploring the full catalogue.'
          }
          action={
            <Link
              to="/explore"
              className="inline-flex items-center gap-1.5 rounded-full bg-brand-600 px-4 py-2 text-xs font-semibold text-white hover:bg-brand-700"
            >
              <PenSquare className="h-3.5 w-3.5" /> Explore News &amp; Readers
            </Link>
          }
        />
      ) : (
        <div className="space-y-4">
          {items.map((item) =>
            item.itemType === 'POST' && item.post ? (
              <SocialPostCard
                key={item.id}
                post={item.post}
                onUpdated={handlePostUpdated}
                onDeleted={handlePostDeleted}
              />
            ) : item.news ? (
              <NewsCard
                key={item.id}
                article={item.news}
                onShareToPost={(art) => setShareArticle(art)}
              />
            ) : null
          )}

          {hasMore && (
            <div className="pt-2 text-center">
              <button
                type="button"
                disabled={loadingMore}
                onClick={() => loadFeed(page + 1, true)}
                className="rounded-full border border-stone-300 bg-white px-6 py-2 text-sm font-semibold text-stone-700 hover:bg-stone-50 disabled:opacity-50 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-200 dark:hover:bg-zinc-800"
              >
                {loadingMore ? 'Loading…' : 'Load more'}
              </button>
            </div>
          )}
        </div>
      )}

      <CreatePostDialog
        open={Boolean(shareArticle)}
        initialArticle={shareArticle}
        onClose={() => setShareArticle(null)}
        onCreated={handlePostCreated}
      />
    </AppLayout>
  );
}

