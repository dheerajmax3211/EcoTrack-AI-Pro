export interface User {
  id: string;
  username: string;
  email: string;
  firstName: string;
  lastName: string;
  role?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface WasteEntry {
  id: string;
  name: string;
  category: string;
  subcategory?: string;
  weightKg: number;
  disposalMethod: string;
  location?: string;
  notes?: string;
  imageUrl?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface Goal {
  id: string;
  goalName: string;
  targetKg: number;
  currentKg: number;
  startDate: string;
  endDate: string;
  isActive: boolean;
  isCompleted: boolean;
  createdAt: string;
}

export interface Insight {
  id: string;
  title: string;
  recommendation: string;
  priority: 'HIGH' | 'MEDIUM' | 'LOW';
  insightType?: string;
  category?: string;
  tips?: string[];
  createdAt?: string;
  updatedAt?: string;
}

export interface Notification {
  id: string;
  message: string;
  type: string;
  isRead: boolean;
  createdAt?: string;
}

export interface DashboardData {
  wasteSummary: {
    totalWeightKg: number;
    recycledKg: number;
    compostedKg: number;
    landfillKg: number;
    totalEntries: number;
    co2SavedKg: number;
  };
  impactSummary: {
    co2SavedKg: number;
    energySavedKwh: number;
    treesEquivalent: number;
    waterSavedLiters: number;
    landfillDivertedKg: number;
  };
  activeGoals: Goal[];
  wasteByCategory: Record<string, number>;
  recentInsights: Insight[];
}

export interface Achievement {
  id: string;
  name: string;
  description: string;
  icon?: string;
  unlockedAt?: string;
}

export interface Challenge {
  id: string;
  name: string;
  description: string;
  targetKg: number;
  currentKg: number;
  startDate: string;
  endDate: string;
  joined: boolean;
}

export interface LeaderboardEntry {
  rank: number;
  userId: string;
  username: string;
  totalRecycledKg: number;
  avatarUrl?: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  user: User;
}

export interface LoginCredentials {
  usernameOrEmail: string;
  password: string;
}

export interface RegisterData {
  username: string;
  email: string;
  password: string;
  firstName: string;
  lastName: string;
}

export interface WasteFormData {
  name: string;
  category: string;
  subcategory: string;
  weightKg: string;
  disposalMethod: string;
  location: string;
  notes: string;
}

export interface GoalFormData {
  goalName: string;
  targetKg: string;
  startDate: string;
  endDate: string;
}

export interface LoginFormData {
  usernameOrEmail: string;
  password: string;
  username: string;
  email: string;
  firstName: string;
  lastName: string;
}

export interface AISuggestion {
  category: string;
  subcategory: string;
  recommendedDisposal: string;
  confidence: number;
}

export interface CategoryData {
  name: string;
  value: number;
}

export interface TrendData {
  month: string;
  recycled: number;
  landfill: number;
}

export interface Toast {
  id: number;
  message: string;
  type: 'success' | 'error' | 'warning' | 'info';
}

export type ToastType = Toast['type'];

export interface AuthContextType {
  user: User | null;
  token: string | null;
  loading: boolean;
  login: (credentials: LoginCredentials) => Promise<AuthResponse>;
  register: (data: RegisterData) => Promise<AuthResponse>;
  logout: () => void;
  isAuthenticated: boolean;
}

export interface ToastContextType {
  addToast: (message: string, type?: ToastType, duration?: number) => void;
  success: (message: string, duration?: number) => void;
  error: (message: string, duration?: number) => void;
  warning: (message: string, duration?: number) => void;
  info: (message: string, duration?: number) => void;
}
