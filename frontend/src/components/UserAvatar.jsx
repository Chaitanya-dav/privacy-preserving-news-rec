import { resolveMediaUrl } from '../services/api';

const SIZE_CLASSES = {
  sm: 'h-8 w-8 text-xs',
  md: 'h-10 w-10 text-sm',
  lg: 'h-16 w-16 text-xl',
  xl: 'h-20 w-20 text-2xl',
};

export default function UserAvatar({ name, username, imageUrl, size = 'md' }) {
  const initials = (name || username || '?')
    .split(/\s+/)
    .slice(0, 2)
    .map((p) => p[0]?.toUpperCase() || '')
    .join('');

  const sizeCls = SIZE_CLASSES[size] || SIZE_CLASSES.md;
  const resolved = resolveMediaUrl(imageUrl);

  if (resolved) {
    return (
      <img
        src={resolved}
        alt={name || username || 'User avatar'}
        className={`${sizeCls} shrink-0 rounded-full object-cover border border-stone-200 dark:border-zinc-700`}
      />
    );
  }

  return (
    <div
      aria-label={name || username}
      className={`${sizeCls} shrink-0 rounded-full bg-brand-600/10 text-brand-700 dark:bg-brand-500/20 dark:text-indigo-300 font-semibold flex items-center justify-center border border-brand-600/15`}
    >
      {initials}
    </div>
  );
}

