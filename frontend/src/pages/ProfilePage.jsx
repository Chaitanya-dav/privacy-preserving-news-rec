import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Camera, Edit3, Lock, UserCheck, UserPlus } from 'lucide-react';
import { followsApi, postsApi, usersApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { capitalize, extractErrorMessage } from '../utils/formatters';
import AppLayout from '../layouts/AppLayout';
import UserAvatar from '../components/UserAvatar';
import SocialPostCard from '../components/SocialPostCard';
import LoadingSkeleton from '../components/LoadingSkeleton';
import EmptyState from '../components/EmptyState';
import ErrorState from '../components/ErrorState';

export default function ProfilePage() {
  const { username } = useParams();
  const { user: currentUser, setUser } = useAuth();
  const { addToast } = useToast();

  const [profile, setProfile] = useState(null);
  const [posts, setPosts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [editing, setEditing] = useState(false);
  const [editForm, setEditForm] = useState({ name: '', bio: '' });

  const isOwn = currentUser?.username?.toLowerCase() === username?.toLowerCase();

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      const [profRes, postsRes] = await Promise.all([
        usersApi.getProfile(username),
        postsApi.byUser(username, 1),
      ]);
      setProfile(profRes);
      setPosts(postsRes.items || []);
      setEditForm({ name: profRes.name || '', bio: profRes.bio || '' });
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not load profile'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, [username]);

  const toggleFollow = async () => {
    if (!profile) return;
    try {
      const res = profile.followingByMe
        ? await followsApi.unfollow(profile.username)
        : await followsApi.follow(profile.username);
      setProfile((prev) => ({
        ...prev,
        followingByMe: res.following,
        followersCount: res.followersCount,
      }));
    } catch (err) {
      addToast(extractErrorMessage(err, 'Follow action failed'), 'error');
    }
  };

  const handleAvatarUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const updated = await usersApi.uploadAvatar(file);
      setUser(updated);
      setProfile((prev) => ({ ...prev, profileImageUrl: updated.profileImageUrl }));
      addToast('Profile photo updated', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err, 'Avatar upload failed'), 'error');
    }
  };

  const saveProfile = async (e) => {
    e.preventDefault();
    try {
      const updated = await usersApi.updateMe({
        name: editForm.name.trim(),
        bio: editForm.bio.trim(),
      });
      setUser(updated);
      setProfile((prev) => ({ ...prev, name: updated.name, bio: updated.bio }));
      setEditing(false);
      addToast('Profile updated', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err, 'Could not save profile'), 'error');
    }
  };

  return (
    <AppLayout title={profile ? `@${profile.username}` : 'Profile'}>
      {loading ? (
        <LoadingSkeleton count={3} />
      ) : error ? (
        <ErrorState message={error} onRetry={load} />
      ) : profile ? (
        <div className="space-y-5">
          <section className="rounded-2xl border border-stone-200 bg-white p-5 sm:p-6 dark:border-zinc-800 dark:bg-zinc-900">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
              <div className="flex items-center gap-4">
                <div className="relative">
                  <UserAvatar
                    name={profile.name}
                    username={profile.username}
                    imageUrl={profile.profileImageUrl}
                    size="xl"
                  />
                  {isOwn && (
                    <label
                      aria-label="Upload profile photo"
                      className="absolute -bottom-1 -right-1 flex h-7 w-7 cursor-pointer items-center justify-center rounded-full border border-white bg-brand-600 text-white shadow hover:bg-brand-700 dark:border-zinc-900"
                    >
                      <Camera className="h-3.5 w-3.5" />
                      <input type="file" accept="image/jpeg,image/png,image/webp" onChange={handleAvatarUpload} className="hidden" />
                    </label>
                  )}
                </div>
                <div>
                  <h1 className="font-serif text-xl sm:text-2xl font-bold text-stone-950 dark:text-white">
                    {profile.name}
                  </h1>
                  <p className="text-sm text-stone-500 dark:text-zinc-400">@{profile.username}</p>
                </div>
              </div>

              {isOwn ? (
                <button
                  type="button"
                  onClick={() => setEditing((v) => !v)}
                  className="inline-flex items-center justify-center gap-1.5 rounded-full border border-stone-300 px-4 py-2 text-xs font-semibold text-stone-700 hover:bg-stone-50 dark:border-zinc-700 dark:text-zinc-200 dark:hover:bg-zinc-800"
                >
                  <Edit3 className="h-3.5 w-3.5" /> Edit Profile
                </button>
              ) : (
                <button
                  type="button"
                  onClick={toggleFollow}
                  className={`inline-flex items-center justify-center gap-1.5 rounded-full px-5 py-2 text-xs font-semibold transition ${
                    profile.followingByMe
                      ? 'border border-stone-300 text-stone-700 hover:bg-stone-50 dark:border-zinc-700 dark:text-zinc-200'
                      : 'bg-brand-600 text-white hover:bg-brand-700'
                  }`}
                >
                  {profile.followingByMe ? <UserCheck className="h-4 w-4" /> : <UserPlus className="h-4 w-4" />}
                  {profile.followingByMe ? 'Following' : 'Follow'}
                </button>
              )}
            </div>

            {editing ? (
              <form onSubmit={saveProfile} className="mt-4 space-y-3 border-t border-stone-100 pt-4 dark:border-zinc-800">
                <input
                  type="text"
                  required
                  minLength={2}
                  maxLength={60}
                  value={editForm.name}
                  onChange={(e) => setEditForm({ ...editForm, name: e.target.value })}
                  placeholder="Display name"
                  className="w-full rounded-xl border border-stone-200 bg-stone-50 px-3.5 py-2 text-sm dark:border-zinc-700 dark:bg-zinc-800"
                />
                <textarea
                  rows={2}
                  maxLength={280}
                  value={editForm.bio}
                  onChange={(e) => setEditForm({ ...editForm, bio: e.target.value })}
                  placeholder="Tell people what topics you follow…"
                  className="w-full rounded-xl border border-stone-200 bg-stone-50 px-3.5 py-2 text-sm dark:border-zinc-700 dark:bg-zinc-800"
                />
                <div className="flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={() => setEditing(false)}
                    className="rounded-lg border border-stone-200 px-3.5 py-1.5 text-xs font-medium dark:border-zinc-700"
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    className="rounded-lg bg-brand-600 px-4 py-1.5 text-xs font-semibold text-white"
                  >
                    Save
                  </button>
                </div>
              </form>
            ) : (
              <>
                {profile.privateProfile ? (
                  <p className="mt-4 flex items-center gap-1.5 text-sm text-stone-500 dark:text-zinc-400">
                    <Lock className="h-4 w-4" /> This profile is private. Follow to see posts and bio.
                  </p>
                ) : (
                  <>
                    {profile.bio && (
                      <p className="mt-4 text-sm leading-relaxed text-stone-700 dark:text-zinc-300">{profile.bio}</p>
                    )}
                    {profile.preferredCategories?.length > 0 && (
                      <div className="mt-3 flex flex-wrap gap-1.5">
                        {profile.preferredCategories.map((c) => (
                          <Link
                            key={c}
                            to={`/explore?category=${encodeURIComponent(c)}`}
                            className="rounded-full bg-stone-100 px-2.5 py-0.5 text-xs font-medium text-stone-700 hover:bg-stone-200 dark:bg-zinc-800 dark:text-zinc-300"
                          >
                            #{capitalize(c)}
                          </Link>
                        ))}
                      </div>
                    )}
                  </>
                )}
              </>
            )}

            <div className="mt-5 flex items-center gap-6 border-t border-stone-100 pt-4 text-sm dark:border-zinc-800">
              <span>
                <strong className="text-stone-900 dark:text-white">{profile.postsCount}</strong>{' '}
                <span className="text-stone-500 dark:text-zinc-400">Posts</span>
              </span>
              <span>
                <strong className="text-stone-900 dark:text-white">{profile.followersCount}</strong>{' '}
                <span className="text-stone-500 dark:text-zinc-400">Followers</span>
              </span>
              <span>
                <strong className="text-stone-900 dark:text-white">{profile.followingCount}</strong>{' '}
                <span className="text-stone-500 dark:text-zinc-400">Following</span>
              </span>
            </div>
          </section>

          <section className="space-y-4">
            <h2 className="text-sm font-bold uppercase tracking-wide text-stone-500 dark:text-zinc-400">
              Posts
            </h2>
            {posts.length === 0 ? (
              <EmptyState title="No posts yet" description="Posts published by this reader will appear here." />
            ) : (
              posts.map((p) => (
                <SocialPostCard
                  key={p.id}
                  post={p}
                  onUpdated={(upd) => setPosts((prev) => prev.map((x) => (x.id === upd.id ? upd : x)))}
                  onDeleted={(id) => setPosts((prev) => prev.filter((x) => x.id !== id))}
                />
              ))
            )}
          </section>
        </div>
      ) : null}
    </AppLayout>
  );
}

