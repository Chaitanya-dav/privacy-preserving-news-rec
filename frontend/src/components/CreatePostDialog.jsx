import { useState } from 'react';
import { ImagePlus, Newspaper, X } from 'lucide-react';
import { postsApi, resolveMediaUrl } from '../services/api';
import { useToast } from '../context/ToastContext';
import { extractErrorMessage } from '../utils/formatters';

export default function CreatePostDialog({ open, onClose, initialArticle = null, onCreated }) {
  const { addToast } = useToast();
  const [caption, setCaption] = useState('');
  const [visibility, setVisibility] = useState('PUBLIC');
  const [imageUrl, setImageUrl] = useState('');
  const [uploading, setUploading] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  if (!open) return null;

  const handleFile = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    try {
      const res = await postsApi.uploadImage(file);
      setImageUrl(res.imageUrl);
      addToast('Image uploaded', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err, 'Image upload failed'), 'error');
    } finally {
      setUploading(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!caption.trim()) return;
    setSubmitting(true);
    try {
      const created = await postsApi.create({
        caption: caption.trim(),
        imageUrl: imageUrl || undefined,
        referencedNewsId: initialArticle?.newsId || undefined,
        visibility,
      });
      setCaption('');
      setImageUrl('');
      onCreated?.(created);
      onClose?.();
      addToast('Post published', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err, 'Could not publish post'), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="create-post-title"
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/50 p-0 sm:p-4 backdrop-blur-sm"
    >
      <div className="w-full max-w-lg rounded-t-2xl sm:rounded-2xl border border-stone-200 bg-white p-5 shadow-2xl dark:border-zinc-800 dark:bg-zinc-900">
        <div className="mb-4 flex items-center justify-between">
          <h2 id="create-post-title" className="text-base font-bold text-stone-900 dark:text-zinc-100">
            Create Post
          </h2>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close dialog"
            className="rounded-lg p-1.5 text-stone-400 hover:bg-stone-100 dark:hover:bg-zinc-800"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          <textarea
            value={caption}
            onChange={(e) => setCaption(e.target.value)}
            rows={4}
            maxLength={2000}
            required
            placeholder="Share your perspective on today's news…"
            className="w-full rounded-xl border border-stone-200 bg-stone-50 p-3 text-sm text-stone-900 placeholder-stone-400 focus:border-brand-500 focus:bg-white focus:outline-none dark:border-zinc-700 dark:bg-zinc-800 dark:text-zinc-100"
          />

          {initialArticle && (
            <div className="flex items-center gap-3 rounded-xl border border-stone-200 bg-stone-50 p-3 dark:border-zinc-800 dark:bg-zinc-800/60">
              <Newspaper className="h-5 w-5 shrink-0 text-brand-600 dark:text-indigo-400" />
              <div className="min-w-0 flex-1">
                <p className="text-[11px] font-semibold uppercase text-brand-600 dark:text-indigo-400">
                  Attaching Story
                </p>
                <p className="truncate text-sm font-medium text-stone-900 dark:text-zinc-100">
                  {initialArticle.title}
                </p>
              </div>
            </div>
          )}

          {imageUrl && (
            <div className="relative overflow-hidden rounded-xl border border-stone-200 dark:border-zinc-800">
              <img src={resolveMediaUrl(imageUrl)} alt="Upload preview" className="max-h-52 w-full object-cover" />
              <button
                type="button"
                onClick={() => setImageUrl('')}
                aria-label="Remove image"
                className="absolute right-2 top-2 rounded-full bg-black/70 p-1 text-white"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
          )}

          <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
            <div className="flex items-center gap-2">
              <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-lg border border-stone-200 px-3 py-1.5 text-xs font-medium text-stone-700 hover:bg-stone-50 dark:border-zinc-700 dark:text-zinc-300 dark:hover:bg-zinc-800">
                <ImagePlus className="h-4 w-4" />
                {uploading ? 'Uploading…' : 'Photo'}
                <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" onChange={handleFile} className="hidden" />
              </label>

              <select
                value={visibility}
                onChange={(e) => setVisibility(e.target.value)}
                aria-label="Post visibility"
                className="rounded-lg border border-stone-200 bg-white px-2.5 py-1.5 text-xs font-medium text-stone-700 dark:border-zinc-700 dark:bg-zinc-800 dark:text-zinc-300"
              >
                <option value="PUBLIC">Public</option>
                <option value="FOLLOWERS">Followers only</option>
              </select>
            </div>

            <button
              type="submit"
              disabled={submitting || uploading || !caption.trim()}
              className="rounded-full bg-brand-600 px-5 py-2 text-sm font-semibold text-white transition hover:bg-brand-700 disabled:opacity-40"
            >
              {submitting ? 'Publishing…' : 'Publish'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

