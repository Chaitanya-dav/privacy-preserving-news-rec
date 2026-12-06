import { useEffect, useState } from 'react';
import { LogOut, Shield, Trash2 } from 'lucide-react';
import { newsApi, privacyApi, usersApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { capitalize, extractErrorMessage } from '../utils/formatters';
import AppLayout from '../layouts/AppLayout';
import LoadingSkeleton from '../components/LoadingSkeleton';

export default function SettingsPage() {
  const { user, setUser, logout } = useAuth();
  const { addToast } = useToast();

  const [loading, setLoading] = useState(true);
  const [settings, setSettings] = useState(null);
  const [architecture, setArchitecture] = useState(null);
  const [metrics, setMetrics] = useState(null);
  const [categories, setCategories] = useState([]);
  const [selectedCats, setSelectedCats] = useState(user?.preferredCategories || []);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    let active = true;
    const load = async () => {
      try {
        const [setRes, archRes, catRes, metRes] = await Promise.allSettled([
          privacyApi.getSettings(),
          privacyApi.architecture(),
          newsApi.categories(),
          newsApi.metricsSummary(),
        ]);
        if (!active) return;
        if (setRes.status === 'fulfilled') setSettings(setRes.value);
        if (archRes.status === 'fulfilled') setArchitecture(archRes.value);
        if (catRes.status === 'fulfilled') setCategories(catRes.value || []);
        if (metRes.status === 'fulfilled') setMetrics(metRes.value);
      } finally {
        if (active) setLoading(false);
      }
    };
    load();
    return () => {
      active = false;
    };
  }, []);

  const updatePrivacy = async (patch) => {
    try {
      const updated = await privacyApi.updateSettings(patch);
      setSettings(updated);
      addToast('Privacy preferences saved', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err, 'Failed to update privacy settings'), 'error');
    }
  };

  const toggleCategory = (cat) => {
    setSelectedCats((prev) =>
      prev.includes(cat) ? prev.filter((c) => c !== cat) : [...prev, cat]
    );
  };

  const saveTopicPrefs = async () => {
    setSaving(true);
    try {
      const updatedUser = await usersApi.updateMe({ preferredCategories: selectedCats });
      setUser(updatedUser);
      addToast('Topic preferences saved', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err, 'Could not save preferences'), 'error');
    } finally {
      setSaving(false);
    }
  };

  const clearHistory = async () => {
    try {
      await privacyApi.clearHistory();
      setSettings((prev) => (prev ? { ...prev, storedInteractionsCount: 0 } : prev));
      addToast('Reading history cleared', 'info');
    } catch (err) {
      addToast(extractErrorMessage(err, 'Could not clear history'), 'error');
    }
  };

  return (
    <AppLayout title="Settings">
      <div className="mb-5">
        <h1 className="font-serif text-2xl font-bold text-stone-950 dark:text-white">Account &amp; Privacy</h1>
        <p className="text-sm text-stone-500 dark:text-zinc-400">
          Control how recommendations and reading signals are handled
        </p>
      </div>

      {loading ? (
        <LoadingSkeleton count={3} />
      ) : (
        <div className="space-y-5">
          {/* Topic Preferences */}
          <section className="rounded-2xl border border-stone-200 bg-white p-5 dark:border-zinc-800 dark:bg-zinc-900">
            <h2 className="text-base font-bold text-stone-900 dark:text-zinc-100">Reading Interests</h2>
            <p className="mt-1 text-xs text-stone-500 dark:text-zinc-400">
              Select topics to personalize your For You feed without sharing personal identity.
            </p>
            <div className="mt-3 flex flex-wrap gap-2">
              {categories.map((c) => {
                const active = selectedCats.includes(c.category);
                return (
                  <button
                    key={c.category}
                    type="button"
                    onClick={() => toggleCategory(c.category)}
                    className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                      active
                        ? 'bg-brand-600 text-white'
                        : 'border border-stone-200 text-stone-700 hover:bg-stone-100 dark:border-zinc-700 dark:text-zinc-300 dark:hover:bg-zinc-800'
                    }`}
                  >
                    {capitalize(c.category)}
                  </button>
                );
              })}
            </div>
            <button
              type="button"
              disabled={saving}
              onClick={saveTopicPrefs}
              className="mt-4 rounded-xl bg-stone-900 px-4 py-2 text-xs font-semibold text-white hover:bg-stone-700 disabled:opacity-50 dark:bg-zinc-100 dark:text-zinc-900"
            >
              {saving ? 'Saving…' : 'Save Interests'}
            </button>
          </section>

          {/* Privacy Controls */}
          {settings && (
            <section className="rounded-2xl border border-stone-200 bg-white p-5 space-y-4 dark:border-zinc-800 dark:bg-zinc-900">
              <div className="flex items-center gap-2">
                <Shield className="h-5 w-5 text-brand-600" />
                <h2 className="text-base font-bold text-stone-900 dark:text-zinc-100">Privacy Controls</h2>
              </div>

              <label className="flex items-center justify-between gap-4 cursor-pointer">
                <div>
                  <p className="text-sm font-medium text-stone-900 dark:text-zinc-100">
                    Personalized ML Recommendations
                  </p>
                  <p className="text-xs text-stone-500 dark:text-zinc-400">
                    Send only pseudonymous article IDs to the recommendation service.
                  </p>
                </div>
                <input
                  type="checkbox"
                  checked={settings.allowPersonalizedRecommendations}
                  onChange={(e) => updatePrivacy({ allowPersonalizedRecommendations: e.target.checked })}
                  className="h-4 w-4 accent-brand-600"
                />
              </label>

              <label className="flex items-center justify-between gap-4 cursor-pointer">
                <div>
                  <p className="text-sm font-medium text-stone-900 dark:text-zinc-100">Store Reading History</p>
                  <p className="text-xs text-stone-500 dark:text-zinc-400">
                    {settings.retentionPolicy} ({settings.storedInteractionsCount} stored)
                  </p>
                </div>
                <input
                  type="checkbox"
                  checked={settings.storeReadingHistory}
                  onChange={(e) => updatePrivacy({ storeReadingHistory: e.target.checked })}
                  className="h-4 w-4 accent-brand-600"
                />
              </label>

              <div className="flex items-center justify-between gap-4">
                <div>
                  <p className="text-sm font-medium text-stone-900 dark:text-zinc-100">Profile Visibility</p>
                  <p className="text-xs text-stone-500 dark:text-zinc-400">
                    Control who can view your bio and posts.
                  </p>
                </div>
                <select
                  value={settings.profileVisibility}
                  onChange={(e) => updatePrivacy({ profileVisibility: e.target.value })}
                  aria-label="Profile visibility"
                  className="rounded-xl border border-stone-200 bg-stone-50 px-3 py-1.5 text-xs font-semibold dark:border-zinc-700 dark:bg-zinc-800"
                >
                  <option value="PUBLIC">Public</option>
                  <option value="PRIVATE">Followers only</option>
                </select>
              </div>

              <div className="pt-2 border-t border-stone-100 dark:border-zinc-800">
                <button
                  type="button"
                  onClick={clearHistory}
                  className="inline-flex items-center gap-1.5 rounded-xl border border-rose-200 px-3.5 py-2 text-xs font-semibold text-rose-700 hover:bg-rose-50 dark:border-rose-900/50 dark:text-rose-400 dark:hover:bg-rose-950/30"
                >
                  <Trash2 className="h-3.5 w-3.5" /> Clear Stored Reading History
                </button>
              </div>
            </section>
          )}

          {/* Research Architecture & Verified Metrics */}
          {architecture && (
            <section className="rounded-2xl border border-stone-200 bg-white p-5 space-y-3 dark:border-zinc-800 dark:bg-zinc-900">
              <h2 className="text-base font-bold text-stone-900 dark:text-zinc-100">
                Federated ML &amp; Data Flow Transparency
              </h2>
              <p className="text-xs text-stone-600 dark:text-zinc-300">{architecture.dataSentToMlService}</p>
              <div className="grid gap-3 sm:grid-cols-2 text-xs">
                <div className="rounded-xl bg-emerald-50/70 p-3 dark:bg-emerald-950/20">
                  <p className="font-semibold text-emerald-900 dark:text-emerald-300 mb-1">Verified Safeguards</p>
                  <ul className="list-disc pl-4 space-y-1 text-emerald-800 dark:text-emerald-200">
                    {architecture.verifiedMechanisms?.map((m, i) => <li key={i}>{m}</li>)}
                  </ul>
                </div>
                <div className="rounded-xl bg-amber-50/70 p-3 dark:bg-amber-950/20">
                  <p className="font-semibold text-amber-900 dark:text-amber-300 mb-1">Research Limitations</p>
                  <ul className="list-disc pl-4 space-y-1 text-amber-800 dark:text-amber-200">
                    {architecture.limitations?.map((l, i) => <li key={i}>{l}</li>)}
                  </ul>
                </div>
              </div>
              {metrics?.available && (
                <div className="grid grid-cols-2 gap-3 pt-2 text-xs">
                  <div className="rounded-xl border border-stone-200 p-3 dark:border-zinc-800">
                    <p className="font-semibold text-stone-500">Centralized Baseline</p>
                    <p className="mt-1 font-mono text-sm font-bold text-stone-900 dark:text-zinc-100">
                      AUC {Number(metrics.centralized?.auc || 0).toFixed(4)} · nDCG@10{' '}
                      {Number(metrics.centralized?.ndcg10 || 0).toFixed(4)}
                    </p>
                  </div>
                  <div className="rounded-xl border border-stone-200 p-3 dark:border-zinc-800">
                    <p className="font-semibold text-stone-500">Federated FedAvg</p>
                    <p className="mt-1 font-mono text-sm font-bold text-stone-900 dark:text-zinc-100">
                      AUC {Number(metrics.federated?.auc || 0).toFixed(4)} · nDCG@10{' '}
                      {Number(metrics.federated?.ndcg10 || 0).toFixed(4)}
                    </p>
                  </div>
                </div>
              )}
            </section>
          )}

          <button
            type="button"
            onClick={logout}
            className="flex w-full items-center justify-center gap-2 rounded-2xl border border-stone-200 bg-white py-3 text-sm font-semibold text-rose-600 hover:bg-rose-50 dark:border-zinc-800 dark:bg-zinc-900 dark:hover:bg-rose-950/20"
          >
            <LogOut className="h-4 w-4" /> Sign out of @{user?.username}
          </button>
        </div>
      )}
    </AppLayout>
  );
}

