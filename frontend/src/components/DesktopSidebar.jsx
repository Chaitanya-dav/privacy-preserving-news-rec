import { NavLink, Link } from 'react-router-dom';
import {
  Bell,
  Bookmark,
  Compass,
  Home,
  LogOut,
  Moon,
  PenSquare,
  Settings,
  ShieldCheck,
  Sparkles,
  Sun,
  User,
  Users,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import UserAvatar from './UserAvatar';

export default function DesktopSidebar({ unreadCount = 0, onOpenCompose }) {
  const { user, logout } = useAuth();
  const { dark, toggleTheme } = useTheme();

  const navItems = [
    { to: '/', label: 'Home', icon: Home, end: true },
    { to: '/feed', label: 'For You', icon: Sparkles },
    { to: '/following', label: 'Following', icon: Users },
    { to: '/explore', label: 'Explore', icon: Compass },
    { to: '/bookmarks', label: 'Bookmarks', icon: Bookmark },
    { to: '/notifications', label: 'Notifications', icon: Bell, badge: unreadCount },
    { to: `/profile/${user?.username}`, label: 'Profile', icon: User },
    { to: '/settings', label: 'Settings', icon: Settings },
  ];

  return (
    <aside className="hidden md:flex md:w-60 lg:w-64 shrink-0 flex-col justify-between sticky top-0 h-screen py-5 pr-4 border-r border-stone-200 dark:border-zinc-800">
      <div className="space-y-6">
        <Link to="/" className="flex items-center gap-2.5 px-3">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-brand-600 text-white shadow-sm">
            <ShieldCheck className="h-5 w-5" />
          </div>
          <div>
            <span className="font-serif text-xl font-bold tracking-tight text-stone-950 dark:text-white">
              PulseWire
            </span>
            <p className="text-[11px] font-medium text-stone-500 dark:text-zinc-400">Private Social News</p>
          </div>
        </Link>

        <nav aria-label="Primary navigation" className="space-y-1">
          {navItems.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                className={({ isActive }) =>
                  `flex items-center justify-between rounded-xl px-3.5 py-2.5 text-sm font-medium transition ${
                    isActive
                      ? 'bg-brand-50 text-brand-700 font-semibold dark:bg-indigo-950/60 dark:text-indigo-300'
                      : 'text-stone-700 hover:bg-stone-100 dark:text-zinc-300 dark:hover:bg-zinc-900'
                  }`
                }
              >
                <span className="flex items-center gap-3">
                  <Icon className="h-5 w-5" />
                  <span>{item.label}</span>
                </span>
                {item.badge > 0 && (
                  <span className="rounded-full bg-brand-600 px-2 py-0.5 text-[11px] font-bold text-white">
                    {item.badge > 99 ? '99+' : item.badge}
                  </span>
                )}
              </NavLink>
            );
          })}
        </nav>

        <button
          type="button"
          onClick={onOpenCompose}
          className="flex w-full items-center justify-center gap-2 rounded-full bg-brand-600 py-3 px-4 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-700"
        >
          <PenSquare className="h-4 w-4" />
          <span>Create Post</span>
        </button>
      </div>

      <div className="space-y-2 border-t border-stone-200 pt-4 dark:border-zinc-800">
        <div className="flex items-center justify-between px-2">
          <Link to={`/profile/${user?.username}`} className="flex items-center gap-2.5 min-w-0">
            <UserAvatar name={user?.name} username={user?.username} imageUrl={user?.profileImageUrl} size="sm" />
            <div className="min-w-0">
              <p className="truncate text-sm font-semibold text-stone-900 dark:text-zinc-100">{user?.name}</p>
              <p className="truncate text-xs text-stone-500 dark:text-zinc-400">@{user?.username}</p>
            </div>
          </Link>
          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={toggleTheme}
              aria-label="Toggle color theme"
              className="rounded-lg p-1.5 text-stone-500 hover:bg-stone-100 dark:text-zinc-400 dark:hover:bg-zinc-800"
            >
              {dark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </button>
            <button
              type="button"
              onClick={logout}
              aria-label="Sign out"
              className="rounded-lg p-1.5 text-stone-500 hover:bg-rose-50 hover:text-rose-600 dark:text-zinc-400 dark:hover:bg-rose-950/30"
            >
              <LogOut className="h-4 w-4" />
            </button>
          </div>
        </div>
      </div>
    </aside>
  );
}

