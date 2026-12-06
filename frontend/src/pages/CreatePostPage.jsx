import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ImagePlus, X } from 'lucide-react';
import { newsApi, postsApi, resolveMediaUrl } from '../services/api';
import { useToast } from '../context/ToastContext';
import { extractErrorMessage } from '../utils/formatters';
import AppLayout from '../layouts/AppLayout';

export default function CreatePostPage() {
  const navigate = useNavigate();
  const { addToast } = useToast();
  const [caption, setCaption] = useState('');
  const [visibility, setVisibility] = useState('PUBLIC');
  const [referencedNewsId, setReferencedNewsId] = useState('');
  const [articles, setArticles] = useState([]);
  const [imageUrl, setImageUrl] = useState('');
  const [uploading, setUploading] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    newsApi.list({ page: 1, per_page: 25 }).then((res) => setArticles(res.articles || [])).catch(() => {});
  }, []);

  const handleFile = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    try {
      const res = await postsApi.uploadImage(file);
      setImageUrl(res.imageUrl);
      addToast('Image uploaded', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err, 'Upload failed'), 'error');
    } finally {
      setUploading(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!caption.trim()) return;
    setSubmitting(true);
    try {
      await postsApi.create({
        caption: caption.trim(),
        imageUrl: imageUrl || undefined,
        referencedNewsId: referencedNewsId || undefined,
        visibility,
      });
      addToast('Post published', 'success');
      navigate('/');
    } catch (err) {
      addToast(extractErrorMessage(err, 'Failed to publish post'), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AppLayout title="Create Post">
      <div className="rounded-2xl border border-stone-200 bg-white p-5 sm:p-6 dark:border-zinc-800 dark:bg-zinc-900">
        <h1 className="font-serif text-2xl font-bold text-stone-950 dark:text-white">Create a Post</h1>
        <p className="mt-1 text-sm text-stone-500 dark:text-zinc-400">
          Share commentary, upload an image, or reference a news story.
        </p>

        <form onSubmit={handleSubmit} className="mt-5 space-y-4">
          <textarea
            value={caption}
            onChange={(e) => setCaption(e.target.value)}
            rows={5}
            maxLength={2000}
            required
            placeholder="What caught your attention in the news today?"
            className="w-full rounded-xl border border-stone-200 bg-stone-50 p-3.5 text-sm text-stone-900 focus:border-brand-500 focus:bg-white focus:outline-none dark:border-zinc-700 dark:bg-zinc-800 dark:text-zinc-100"
          />

          <div>
            <label htmlFor="ref-article" className="block text-xs font-semibold uppercase tracking-wide text-stone-500 dark:text-zinc-400">
              Reference a News Article (optional)
            </label>
            <select
              id="ref-article"
              value={referencedNewsId}
              onChange={(e) => setReferencedNewsId(e.target.value)}
              className="mt-1.5 w-full rounded-xl border border-stone-200 bg-stone-50 px-3 py-2 text-sm dark:border-zinc-700 dark:bg-zinc-800"
            >
              <option value="">None</option>
              {articles.map((a) => (
                <option key={a.newsId} value={a.newsId}>
                  [{a.category}] {a.title}
                </option>
              ))}
            </select>
          </div>

          {imageUrl && (
            <div className="relative overflow-hidden rounded-xl border border-stone-200 dark:border-zinc-800">
              <img src={resolveMediaUrl(imageUrl)} alt="Uploaded preview" className="max-h-64 w-full object-cover" />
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

          <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
            <div className="flex items-center gap-2">
              <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-xl border border-stone-200 px-3.5 py-2 text-xs font-semibold text-stone-700 hover:bg-stone-50 dark:border-zinc-700 dark:text-zinc-300">
                <ImagePlus className="h-4 w-4" />
                {uploading ? 'Uploading…' : 'Upload Photo'}
                <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" onChange={handleFile} className="hidden" />
              </label>

              <select
                value={visibility}
                onChange={(e) => setVisibility(e.target.value)}
                aria-label="Visibility"
                className="rounded-xl border border-stone-200 bg-white px-3 py-2 text-xs font-semibold dark:border-zinc-700 dark:bg-zinc-800"
              >
                <option value="PUBLIC">Public</option>
                <option value="FOLLOWERS">Followers only</option>
              </select>
            </div>

            <button
              type="submit"
              disabled={submitting || uploading || !caption.trim()}
              className="rounded-full bg-brand-600 px-6 py-2.5 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-40"
            >
              {submitting ? 'Publishing…' : 'Publish Post'}
            </button>
          </div>
        </form>
      </div>
    </AppLayout>
  );
}

