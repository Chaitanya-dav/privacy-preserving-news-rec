import { NavLink } from 'react-router-dom';
import { Bell, Compass, Home, PlusSquare, User } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function MobileBottomNav({ unreadCount = 0 }) {
  const { user } = useAuth();

  const items = [
    { to: '/', label: 'Home', icon: Home, end: true },
    { to: '/explore', label: 'Explore', icon: Compass },
    { to: '/create-post', label: 'Create', icon: PlusSquare },
    { to: '/notifications', label: 'Alerts', icon: Bell, badge: unreadCount },
    { to: `/profile/${user?.username}`, label: 'Profile', icon: User },
  ];

  return (
    <nav
      aria-label="Mobile navigation"
      className="safe-bottom fixed bottom-0 left-0 right-0 z-40 flex items-center justify-around border-t border-stone-200 bg-white/95 px-2 py-1.5 backdrop-blur md:hidden dark:border-zinc-800 dark:bg-zinc-950/95"
    >
      {items.map((item) => {
        const Icon = item.icon;
        return (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.end}
            className={({ isActive }) =>
              `relative flex min-w-[56px] flex-col items-center gap-0.5 rounded-xl px-2 py-1.5 text-[11px] font-medium transition ${
                isActive ? 'text-brand-600 dark:text-indigo-400' : 'text-stone-500 dark:text-zinc-400'
              }`
            }
          >
            <div className="relative">
              <Icon className="h-5 w-5" />
              {item.badge > 0 && (
                <span className="absolute -right-2 -top-1.5 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-brand-600 px-1 text-[10px] font-bold text-white">
                  {item.badge > 9 ? '9+' : item.badge}
                </span>
              )}
            </div>
            <span>{item.label}</span>
          </NavLink>
        );
      })}
    </nav>
  );
}

