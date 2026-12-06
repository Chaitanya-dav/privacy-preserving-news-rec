import { useEffect, useState } from 'react';
import { Bookmark } from 'lucide-react';
import { bookmarksApi } from '../services/api';
import AppLayout from '../layouts/AppLayout';
import NewsCard from '../components/NewsCard';
import LoadingSkeleton from '../components/LoadingSkeleton';
import EmptyState from '../components/EmptyState';
import ErrorState from '../components/ErrorState';

export default function BookmarksPage() {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await bookmarksApi.list(1);
      setItems(res.items || []);
    } catch {
      setError('Could not load your bookmarks.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  return (
    <AppLayout title="Bookmarks">
      <div className="mb-4">
        <h1 className="font-serif text-2xl font-bold text-stone-950 dark:text-white">Saved Articles</h1>
        <p className="text-sm text-stone-500 dark:text-zinc-400">Your personal reading list</p>
      </div>

      {loading ? (
        <LoadingSkeleton count={3} />
      ) : error ? (
        <ErrorState message={error} onRetry={load} />
      ) : items.length === 0 ? (
        <EmptyState
          icon={Bookmark}
          title="No saved articles yet"
          description="Tap the bookmark icon on any news story to save it for later."
        />
      ) : (
        <div className="space-y-4">
          {items.map((b) => (
            <NewsCard
              key={b.id}
              article={{
                newsId: b.newsId,
                title: b.title,
                category: b.category,
                summary: b.summary,
                imageUrl: b.imageUrl,
                url: b.url,
                source: b.source,
                bookmarkedByMe: true,
              }}
              onBookmarkChange={(nid, saved) => {
                if (!saved) setItems((prev) => prev.filter((item) => item.newsId !== nid));
              }}
            />
          ))}
        </div>
      )}
    </AppLayout>
  );
}

