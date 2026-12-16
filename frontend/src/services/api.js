import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8090';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
  timeout: 25000,
});

api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('smartlab_token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

let isRefreshing = false;
let refreshSubscribers = [];

const subscribeTokenRefresh = (cb) => refreshSubscribers.push(cb);
const onRefreshed = (newToken) => {
  refreshSubscribers.forEach((cb) => cb(newToken));
  refreshSubscribers = [];
};

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    const status = error?.response?.status;
    const isAuthCall =
      originalRequest?.url?.includes('/api/auth/login') ||
      originalRequest?.url?.includes('/api/auth/refresh');

    if (status === 401 && !isAuthCall && !originalRequest._retry) {
      const refreshToken = localStorage.getItem('smartlab_refresh_token');
      if (refreshToken) {
        originalRequest._retry = true;
        if (!isRefreshing) {
          isRefreshing = true;
          try {
            const { data } = await axios.post(`${API_BASE_URL}/api/auth/refresh`, { refreshToken });
            const newToken = data?.data?.token;
            const newRefresh = data?.data?.refreshToken;
            if (newToken) {
              localStorage.setItem('smartlab_token', newToken);
              if (newRefresh) localStorage.setItem('smartlab_refresh_token', newRefresh);
              isRefreshing = false;
              onRefreshed(newToken);
              originalRequest.headers.Authorization = `Bearer ${newToken}`;
              return api(originalRequest);
            }
          } catch {
            isRefreshing = false;
            refreshSubscribers = [];
          }
        } else {
          return new Promise((resolve) => {
            subscribeTokenRefresh((newToken) => {
              originalRequest.headers.Authorization = `Bearer ${newToken}`;
              resolve(api(originalRequest));
            });
          });
        }
      }

      localStorage.removeItem('smartlab_token');
      localStorage.removeItem('smartlab_refresh_token');
      localStorage.removeItem('smartlab_user');
      if (window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);

export function extractErrorMessage(err, fallback = 'An unexpected error occurred') {
  const data = err?.response?.data;
  if (data?.errors && typeof data.errors === 'object') {
    const first = Object.entries(data.errors)
      .map(([field, msg]) => `${field}: ${msg}`)
      .join(' | ');
    if (first) return first;
  }
  return data?.message || err?.message || fallback;
}

export default api;
