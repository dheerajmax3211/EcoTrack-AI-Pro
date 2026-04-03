import axios, { AxiosRequestConfig } from 'axios';

const API_BASE_URL = '/api/v1';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config as AxiosRequestConfig & { _retry?: boolean };
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;
      try {
        const refreshToken = localStorage.getItem('refreshToken');
        if (refreshToken) {
          const response = await axios.post<{ accessToken: string }>(`${API_BASE_URL}/auth/refresh`, { refreshToken });
          const { accessToken } = response.data;
          localStorage.setItem('accessToken', accessToken);
          if (originalRequest.headers) {
            originalRequest.headers.Authorization = `Bearer ${accessToken}`;
          }
          return api(originalRequest);
        }
      } catch {
        localStorage.removeItem('accessToken');
        localStorage.removeItem('refreshToken');
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);

// Helper: extract array from paginated or direct response
function extractArray<T>(response: { data: T | { content?: T[] } }): T[] {
  const d = response.data as Record<string, unknown>;
  if (d && Array.isArray(d.content)) return d.content as unknown as T[];
  if (Array.isArray(d)) return d as unknown as T[];
  return [];
}

export const wasteAPI = {
  getAll: async (params?: Record<string, unknown>) => {
    const res = await api.get('/waste', { params });
    return { ...res, data: extractArray(res) };
  },
  getById: (id: string) => api.get(`/waste/${id}`),
  create: (data: Record<string, unknown>) => api.post('/waste', data),
  update: (id: string, data: Record<string, unknown>) => api.put(`/waste/${id}`, data),
  delete: (id: string) => api.delete(`/waste/${id}`),
  getByCategory: (category: string) => api.get(`/waste/category/${category}`),
  getStatsByCategory: () => api.get('/waste/stats/category'),
  getTotalStats: () => api.get('/waste/stats/total'),
  getTrends: (period: string) => api.get('/waste/trends', { params: { period } }),
  uploadImage: (formData: FormData) =>
    api.post('/waste/upload-image', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }),
};

export const goalAPI = {
  getAll: async (params?: Record<string, unknown>) => {
    const res = await api.get('/goals', { params });
    return { ...res, data: extractArray(res) };
  },
  getActive: () => api.get('/goals/active'),
  getById: (id: string) => api.get(`/goals/${id}`),
  create: (data: Record<string, unknown>) => api.post('/goals', data),
  update: (id: string, data: Record<string, unknown>) => api.put(`/goals/${id}`, data),
  updateProgress: (id: string, additionalKg: number) => api.patch(`/goals/${id}/progress`, { amountKg: additionalKg }),
  delete: (id: string) => api.delete(`/goals/${id}`),
};

export const dashboardAPI = {
  getDashboard: () => api.get('/dashboard'),
  getAnalytics: (period: string) => api.get('/dashboard/analytics', { params: { period } }),
  getEnvironmentalImpact: () => api.get('/dashboard/impact'),
};

export const aiAPI = {
  generateInsights: () => api.post('/ai/analyze'),
  getAllInsights: async () => {
    const res = await api.get('/ai/insights');
    return { ...res, data: extractArray(res) };
  },
  getRecentInsights: () => api.get('/ai/insights/recent'),
  categorizeWaste: (itemName: string) => api.post('/ai/categorize', { itemName }),
  askQuestion: (question: string) => api.post('/ai/ask', { question }),
  predictTrends: (days: number) => api.post('/ai/predict', { days }),
};

export const notificationAPI = {
  getAll: async (params?: Record<string, unknown>) => {
    const res = await api.get('/notifications', { params });
    return { ...res, data: extractArray(res) };
  },
  getUnreadCount: () => api.get('/notifications/unread-count'),
  markAsRead: (id: string) => api.patch(`/notifications/${id}/read`),
  markAllAsRead: () => api.patch('/notifications/read-all'),
  delete: (id: string) => api.delete(`/notifications/${id}`),
};

export const userAPI = {
  getProfile: () => api.get('/users/me'),
  updateProfile: (data: Record<string, unknown>) => api.put('/users/me', data),
  changePassword: (data: Record<string, unknown>) => api.put('/users/me/password', data),
  getStats: () => api.get('/users/me/stats'),
};

export const gamificationAPI = {
  getAchievements: () => api.get('/gamification/achievements'),
  getLeaderboard: (params?: Record<string, unknown>) => api.get('/gamification/leaderboard', { params }),
  getChallenges: () => api.get('/gamification/challenges'),
  joinChallenge: (id: string) => api.post(`/gamification/challenges/${id}/join`),
};

export default api;
