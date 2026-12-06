import axios from 'axios';

const API_BASE = import.meta.env.VITE_API_BASE_URL || '';

export const api = axios.create({
  baseURL: API_BASE,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

export function resolveMediaUrl(url) {
  if (!url) return '';
  if (url.startsWith('http://') || url.startsWith('https://')) return url;
  if (API_BASE && url.startsWith('/')) {
    return `${API_BASE}${url}`;
  }
  return url;
}

export const authApi = {
  register: (payload) => api.post('/api/auth/register', payload).then((r) => r.data),
  login: (payload) => api.post('/api/auth/login', payload).then((r) => r.data),
  logout: () => api.post('/api/auth/logout').then((r) => r.data),
  me: () => api.get('/api/auth/me').then((r) => r.data),
};

export const feedApi = {
  getFeed: (params) => api.get('/api/feed', { params }).then((r) => r.data),
  getTrending: () => api.get('/api/feed/trending').then((r) => r.data),
};

export const newsApi = {
  list: (params) => api.get('/api/news', { params }).then((r) => r.data),
  categories: () => api.get('/api/news/categories').then((r) => r.data),
  getById: (id) => api.get(`/api/news/${encodeURIComponent(id)}`).then((r) => r.data),
  metricsSummary: () => api.get('/api/news/metrics/summary').then((r) => r.data),
};

export const recommendationsApi = {
  forYou: (topK = 10) => api.get('/api/recommendations/for-you', { params: { topK } }).then((r) => r.data),
  recordInteraction: (newsId, interactionType = 'VIEW') =>
    api.post('/api/recommendations/interactions', { newsId, interactionType }).then((r) => r.data),
};

export const postsApi = {
  create: (payload) => api.post('/api/posts', payload).then((r) => r.data),
  getById: (id) => api.get(`/api/posts/${id}`).then((r) => r.data),
  update: (id, payload) => api.put(`/api/posts/${id}`, payload).then((r) => r.data),
  remove: (id) => api.delete(`/api/posts/${id}`).then((r) => r.data),
  byUser: (username, page = 1) =>
    api.get(`/api/posts/user/${encodeURIComponent(username)}`, { params: { page } }).then((r) => r.data),
  uploadImage: (file) => {
    const fd = new FormData();
    fd.append('file', file);
    return api
      .post('/api/posts/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
      .then((r) => r.data);
  },
};

export const likesApi = {
  like: (targetType, targetId) => api.post('/api/likes', { targetType, targetId }).then((r) => r.data),
  unlike: (targetType, targetId) =>
    api.delete('/api/likes', { params: { targetType, targetId } }).then((r) => r.data),
};

export const commentsApi = {
  list: (targetType, targetId, page = 1) =>
    api.get('/api/comments', { params: { targetType, targetId, page, size: 15 } }).then((r) => r.data),
  create: (payload) => api.post('/api/comments', payload).then((r) => r.data),
  update: (id, content) => api.put(`/api/comments/${id}`, { content }).then((r) => r.data),
  remove: (id) => api.delete(`/api/comments/${id}`).then((r) => r.data),
};

export const bookmarksApi = {
  list: (page = 1) => api.get('/api/bookmarks', { params: { page } }).then((r) => r.data),
  add: (newsId) => api.post('/api/bookmarks', { newsId }).then((r) => r.data),
  remove: (newsId) => api.delete(`/api/bookmarks/${encodeURIComponent(newsId)}`).then((r) => r.data),
};

export const usersApi = {
  getProfile: (username) => api.get(`/api/users/${encodeURIComponent(username)}`).then((r) => r.data),
  updateMe: (payload) => api.put('/api/users/me', payload).then((r) => r.data),
  uploadAvatar: (file) => {
    const fd = new FormData();
    fd.append('file', file);
    return api
      .post('/api/users/me/avatar', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
      .then((r) => r.data);
  },
  search: (q) => api.get('/api/users/search', { params: { q } }).then((r) => r.data),
  suggested: () => api.get('/api/users/suggested').then((r) => r.data),
};

export const followsApi = {
  follow: (username) => api.post(`/api/follows/${encodeURIComponent(username)}`).then((r) => r.data),
  unfollow: (username) => api.delete(`/api/follows/${encodeURIComponent(username)}`).then((r) => r.data),
  followers: (username) => api.get(`/api/follows/${encodeURIComponent(username)}/followers`).then((r) => r.data),
  following: (username) => api.get(`/api/follows/${encodeURIComponent(username)}/following`).then((r) => r.data),
};

export const notificationsApi = {
  list: (page = 1) => api.get('/api/notifications', { params: { page } }).then((r) => r.data),
  unreadCount: () => api.get('/api/notifications/unread-count').then((r) => r.data),
  markRead: (id) => api.post(`/api/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => api.post('/api/notifications/read-all').then((r) => r.data),
};

export const privacyApi = {
  getSettings: () => api.get('/api/privacy/settings').then((r) => r.data),
  updateSettings: (payload) => api.put('/api/privacy/settings', payload).then((r) => r.data),
  getHistory: () => api.get('/api/privacy/history').then((r) => r.data),
  clearHistory: () => api.delete('/api/privacy/history').then((r) => r.data),
  architecture: () => api.get('/api/privacy/architecture').then((r) => r.data),
};

