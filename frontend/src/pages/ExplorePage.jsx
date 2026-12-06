import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Compass, UserPlus, UserCheck } from 'lucide-react';
import { followsApi, newsApi, usersApi } from '../services/api';
import { useToast } from '../context/ToastContext';
import { capitalize, extractErrorMessage } from '../utils/formatters';
import AppLayout from '../layouts/AppLayout';
import SearchBar from '../components/SearchBar';
import NewsCard from '../components/NewsCard';
import UserAvatar from '../components/UserAvatar';
import LoadingSkeleton from '../components/LoadingSkeleton';
import EmptyState from '../components/EmptyState';
import ErrorState from '../components/ErrorState';
import CreatePostDialog from '../components/CreatePostDialog';

export default function ExplorePage() {
  const { addToast } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();
  const [query, setQuery] = useState(searchParams.get('q') || '');
  const [category, setCategory] = useState(searchParams.get('category') || '');
  const [categories, setCategories] = useState([]);
  const [articles, setArticles] = useState([]);
  const [users, setUsers] = useState([]);
  const [page, setPage] = useState(1);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [shareArticle, setShareArticle] = useState(null);

  useEffect(() => {
    newsApi.categories().then((cats) => setCategories(cats || [])).catch(() => {});
  }, []);

  useEffect(() => {
    let active = true;
    const timer = setTimeout(async () => {
      setLoading(true);
      setError('');
      try {
        const [newsRes, usersRes] = await Promise.all([
          newsApi.list({ category, q: query, page, per_page: 12 }),
          query.trim() ? usersApi.search(query.trim()) : Promise.resolve([]),
        ]);
        if (!active) return;
        setArticles(newsRes.articles || []);
        setTotal(newsRes.total || 0);
        setUsers(usersRes || []);
      } catch {
        if (active) setError('Could not load news catalogue.');
      } finally {
        if (active) setLoading(false);
      }
    }, 250);
    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [query, category, page]);

  const updateFilters = (nextQ, nextCat) => {
    const params = {};
    if (nextQ) params.q = nextQ;
    if (nextCat) params.category = nextCat;
    setSearchParams(params);
    setPage(1);
  };

  const toggleFollow = async (u) => {
    try {
      if (u.followingByMe) {
        await followsApi.unfollow(u.username);
      } else {
        await followsApi.follow(u.username);
      }
      setUsers((prev) =>
        prev.map((item) => (item.username === u.username ? { ...item, followingByMe: !u.followingByMe } : item))
      );
    } catch (err) {
      addToast(extractErrorMessage(err, 'Follow update failed'), 'error');
    }
  };

  const totalPages = Math.max(1, Math.ceil(total / 12));

  return (
    <AppLayout
      title="Explore"
      activeCategory={category}
      onSelectCategory={(c) => {
        setCategory(c);
        updateFilters(query, c);
      }}
    >
      <div className="mb-4 space-y-3">
        <SearchBar
          value={query}
          onChange={(val) => {
            setQuery(val);
            updateFilters(val, category);
          }}
          placeholder="Search headlines, topics, or readers…"
        />

        <div className="flex gap-2 overflow-x-auto pb-1">
          <button
            type="button"
            onClick={() => {
              setCategory('');
              updateFilters(query, '');
            }}
            className={`shrink-0 rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
              !category
                ? 'bg-stone-900 text-white dark:bg-zinc-100 dark:text-zinc-900'
                : 'bg-white border border-stone-200 text-stone-700 hover:bg-stone-100 dark:border-zinc-800 dark:bg-zinc-900 dark:text-zinc-300'
            }`}
          >
            All ({categories.reduce((acc, c) => acc + c.count, 0) || '100'})
          </button>
          {categories.map((c) => (
            <button
              key={c.category}
              type="button"
              onClick={() => {
                const next = category === c.category ? '' : c.category;
                setCategory(next);
                updateFilters(query, next);
              }}
              className={`shrink-0 rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                category === c.category
                  ? 'bg-brand-600 text-white'
                  : 'bg-white border border-stone-200 text-stone-700 hover:bg-stone-100 dark:border-zinc-800 dark:bg-zinc-900 dark:text-zinc-300'
              }`}
            >
              {capitalize(c.category)} ({c.count})
            </button>
          ))}
        </div>
      </div>

      {users.length > 0 && (
        <section className="mb-5 rounded-2xl border border-stone-200 bg-white p-4 dark:border-zinc-800 dark:bg-zinc-900">
          <h2 className="mb-3 text-xs font-bold uppercase tracking-wide text-stone-500 dark:text-zinc-400">
            Matching Readers
          </h2>
          <div className="space-y-2.5">
            {users.map((u) => (
              <div key={u.id} className="flex items-center justify-between gap-3">
                <Link to={`/profile/${u.username}`} className="flex items-center gap-2.5 min-w-0">
                  <UserAvatar name={u.name} username={u.username} imageUrl={u.profileImageUrl} size="sm" />
                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-stone-900 dark:text-zinc-100">{u.name}</p>
                    <p className="truncate text-xs text-stone-500 dark:text-zinc-400">@{u.username}</p>
                  </div>
                </Link>
                <button
                  type="button"
                  onClick={() => toggleFollow(u)}
                  className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-xs font-semibold ${
                    u.followingByMe
                      ? 'border border-stone-300 text-stone-700 dark:border-zinc-700 dark:text-zinc-300'
                      : 'bg-stone-900 text-white dark:bg-zinc-100 dark:text-zinc-900'
                  }`}
                >
                  {u.followingByMe ? <UserCheck className="h-3.5 w-3.5" /> : <UserPlus className="h-3.5 w-3.5" />}
                  {u.followingByMe ? 'Following' : 'Follow'}
                </button>
              </div>
            ))}
          </div>
        </section>
      )}

      {loading ? (
        <LoadingSkeleton count={4} />
      ) : error ? (
        <ErrorState message={error} onRetry={() => setPage(1)} />
      ) : articles.length === 0 ? (
        <EmptyState
          icon={Compass}
          title="No matching articles"
          description="Try a different search term or clear your category filter."
        />
      ) : (
        <>
          <div className="space-y-4">
            {articles.map((article) => (
              <NewsCard key={article.newsId} article={article} onShareToPost={setShareArticle} />
            ))}
          </div>

          <div className="mt-6 flex items-center justify-between">
            <button
              type="button"
              disabled={page <= 1}
              onClick={() => setPage((p) => Math.max(1, p - 1))}
              className="rounded-xl border border-stone-200 bg-white px-4 py-2 text-xs font-semibold text-stone-700 disabled:opacity-40 dark:border-zinc-800 dark:bg-zinc-900 dark:text-zinc-200"
            >
              Previous
            </button>
            <span className="text-xs text-stone-500 dark:text-zinc-400">
              Page {page} of {totalPages} ({total} articles)
            </span>
            <button
              type="button"
              disabled={page >= totalPages}
              onClick={() => setPage((p) => p + 1)}
              className="rounded-xl border border-stone-200 bg-white px-4 py-2 text-xs font-semibold text-stone-700 disabled:opacity-40 dark:border-zinc-800 dark:bg-zinc-900 dark:text-zinc-200"
            >
              Next
            </button>
          </div>
        </>
      )}

      <CreatePostDialog
        open={Boolean(shareArticle)}
        initialArticle={shareArticle}
        onClose={() => setShareArticle(null)}
      />
    </AppLayout>
  );
}

