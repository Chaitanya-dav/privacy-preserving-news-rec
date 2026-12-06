import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { feedApi, notificationsApi, usersApi } from '../services/api';
import DesktopSidebar from '../components/DesktopSidebar';
import MobileBottomNav from '../components/MobileBottomNav';
import TopBar from '../components/TopBar';
import SearchBar from '../components/SearchBar';
import TrendingTopics from '../components/TrendingTopics';
import RecommendedUsers from '../components/RecommendedUsers';
import CreatePostDialog from '../components/CreatePostDialog';

export default function AppLayout({
  children,
  title,
  activeCategory = '',
  onSelectCategory,
  onPostCreated,
}) {
  const navigate = useNavigate();
  const [unreadCount, setUnreadCount] = useState(0);
  const [categories, setCategories] = useState([]);
  const [suggestedUsers, setSuggestedUsers] = useState([]);
  const [searchQuery, setSearchQuery] = useState('');
  const [composeOpen, setComposeOpen] = useState(false);

  useEffect(() => {
    let active = true;
    const loadSidebar = async () => {
      try {
        const [notifRes, trendRes, usersRes] = await Promise.allSettled([
          notificationsApi.unreadCount(),
          feedApi.getTrending(),
          usersApi.suggested(),
        ]);
        if (!active) return;
        if (notifRes.status === 'fulfilled') setUnreadCount(notifRes.value.unreadCount || 0);
        if (trendRes.status === 'fulfilled') setCategories(trendRes.value.categories || []);
        if (usersRes.status === 'fulfilled') setSuggestedUsers(usersRes.value || []);
      } catch {
        // ignore sidebar background errors
      }
    };
    loadSidebar();
    const timer = setInterval(loadSidebar, 30000);
    return () => {
      active = false;
      clearInterval(timer);
    };
  }, []);

  const handleCategoryPick = (cat) => {
    if (onSelectCategory) {
      onSelectCategory(cat);
    } else {
      navigate(cat ? `/explore?category=${encodeURIComponent(cat)}` : '/explore');
    }
  };

  const handleSearchSubmit = (q) => {
    const trimmed = q.trim();
    if (!trimmed) return;
    navigate(`/explore?q=${encodeURIComponent(trimmed)}`);
  };

  const handleFollowToggle = (username, following) => {
    setSuggestedUsers((prev) =>
      prev.map((u) => (u.username === username ? { ...u, followingByMe: following } : u))
    );
  };

  return (
    <div className="min-h-screen bg-stone-50 text-stone-900 dark:bg-zinc-950 dark:text-zinc-100">
      <TopBar title={title} />

      <div className="mx-auto flex max-w-7xl px-0 sm:px-4 lg:px-6">
        <DesktopSidebar unreadCount={unreadCount} onOpenCompose={() => setComposeOpen(true)} />

        <main className="min-w-0 flex-1 pb-20 md:pb-10 md:px-6 lg:px-8">
          <div className="mx-auto max-w-2xl py-4 px-3 sm:px-0">{children}</div>
        </main>

        <aside className="hidden xl:block w-80 shrink-0 py-5 space-y-5 sticky top-0 h-screen overflow-y-auto">
          <SearchBar
            value={searchQuery}
            onChange={setSearchQuery}
            onSubmit={handleSearchSubmit}
            placeholder="Search articles or readers…"
          />
          <TrendingTopics
            categories={categories}
            activeCategory={activeCategory}
            onSelectCategory={handleCategoryPick}
          />
          <RecommendedUsers users={suggestedUsers} onFollowToggle={handleFollowToggle} />
        </aside>
      </div>

      <MobileBottomNav unreadCount={unreadCount} />

      <CreatePostDialog
        open={composeOpen}
        onClose={() => setComposeOpen(false)}
        onCreated={onPostCreated}
      />
    </div>
  );
}

