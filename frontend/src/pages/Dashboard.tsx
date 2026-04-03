import { useState, useEffect, useRef } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import {
  Leaf,
  Recycle,
  Droplets,
  Wind,
  Zap,
  TrendingUp,
  Target,
  Trash2,
  ArrowUpRight,
  Lightbulb,
  Download,
  X,
  Award,
  Globe,
  Sparkles,
  ChevronRight,
  Calendar,
  BarChart3,
  LucideIcon,
} from 'lucide-react';
import { dashboardAPI } from '../services/api';
import { useToast } from '../hooks/useToast';
import { useInView } from '../hooks/useInView';
import { CountUp, StaggerGrid, StaggerItem } from '../components/Animations';
import { Scene } from '../components/3d';
import { DashboardData, Goal, Insight, CategoryData } from '../types';

const COLORS = ['#22c55e', '#0ea5e9', '#f59e0b', '#ef4444', '#8b5cf6', '#ec4899'];

// Floating particles background
function FloatingParticles() {
  return (
    <div className="absolute inset-0 overflow-hidden pointer-events-none">
      {Array.from({ length: 20 }).map((_, i) => (
        <motion.div
          key={i}
          className="absolute w-2 h-2 rounded-full bg-white/10"
          style={{
            left: `${Math.random() * 100}%`,
            top: `${Math.random() * 100}%`,
          }}
          animate={{
            y: [0, -30, 0],
            x: [0, Math.random() * 20 - 10, 0],
            opacity: [0.1, 0.3, 0.1],
            scale: [1, 1.5, 1],
          }}
          transition={{
            duration: 3 + Math.random() * 4,
            repeat: Infinity,
            delay: Math.random() * 2,
          }}
        />
      ))}
    </div>
  );
}

interface StatCardProps {
  icon: LucideIcon;
  label: string;
  value: number;
  unit: string;
  gradient: string;
  glowColor: string;
  decimals?: number;
  index: number;
}

const StatCard = ({ icon: Icon, label, value, unit, gradient, glowColor, decimals = 1, index }: StatCardProps) => {
  const { ref, isInView } = useInView(0.2);

  return (
    <motion.div
      ref={ref}
      initial={{ opacity: 0, y: 30, scale: 0.95 }}
      animate={isInView ? { opacity: 1, y: 0, scale: 1 } : {}}
      transition={{ duration: 0.5, delay: index * 0.1, type: 'spring', stiffness: 100 }}
      className="group relative"
    >
      <div className={`absolute -inset-0.5 bg-gradient-to-r ${gradient} rounded-2xl opacity-0 group-hover:opacity-20 blur-xl transition-opacity duration-500`} />
      <div className="relative overflow-hidden rounded-2xl bg-white/80 backdrop-blur-xl border border-white/30 shadow-lg hover:shadow-2xl transition-all duration-500 p-6 hover:-translate-y-1">
        {/* Animated gradient overlay */}
        <div className={`absolute inset-0 bg-gradient-to-br ${gradient} opacity-0 group-hover:opacity-5 transition-opacity duration-500`} />
        
        <div className="relative">
          <div className="flex items-start justify-between mb-4">
            <motion.div
              className={`p-3 rounded-xl bg-gradient-to-br ${gradient} shadow-lg`}
              whileHover={{ scale: 1.1, rotate: 5 }}
              transition={{ type: 'spring', stiffness: 300 }}
            >
              <Icon className="w-6 h-6 text-white" />
            </motion.div>
            <motion.div
              className="flex items-center gap-1 text-xs font-medium text-emerald-600 bg-emerald-50 px-2 py-1 rounded-full"
              initial={{ opacity: 0, x: 10 }}
              animate={isInView && value > 0 ? { opacity: 1, x: 0 } : { opacity: 0 }}
              transition={{ delay: 0.5 + index * 0.1 }}
            >
              <TrendingUp className="w-3 h-3" />
              Active
            </motion.div>
          </div>
          
          <p className="text-sm text-gray-500 font-medium mb-1">{label}</p>
          <div className="flex items-baseline gap-2">
            <span className="text-4xl font-bold bg-gradient-to-r from-gray-900 to-gray-600 bg-clip-text text-transparent">
              <CountUp end={value} decimals={decimals} />
            </span>
            <span className="text-sm text-gray-400 font-medium">{unit}</span>
          </div>
          
          {/* Progress bar at bottom */}
          <div className="mt-4 h-1 bg-gray-100 rounded-full overflow-hidden">
            <motion.div
              className={`h-full bg-gradient-to-r ${gradient} rounded-full`}
              initial={{ width: 0 }}
              animate={isInView ? { width: `${Math.min((value / 100) * 100, 100)}%` } : {}}
              transition={{ duration: 1.5, delay: 0.3 + index * 0.1, ease: 'easeOut' }}
            />
          </div>
        </div>
      </div>
    </motion.div>
  );
};

interface GoalCardProps {
  goal: Goal;
  index: number;
}

const GoalCard = ({ goal, index }: GoalCardProps) => {
  const { ref, isInView } = useInView(0.2);
  const progress = goal.targetKg > 0 ? ((goal.currentKg || 0) / goal.targetKg) * 100 : 0;

  return (
    <motion.div
      ref={ref}
      initial={{ opacity: 0, x: -20 }}
      animate={isInView ? { opacity: 1, x: 0 } : {}}
      transition={{ duration: 0.5, delay: index * 0.1, type: 'spring', stiffness: 100 }}
      className="group bg-white/60 backdrop-blur-sm rounded-xl p-4 border border-gray-100 shadow-sm hover:shadow-lg hover:border-primary-200 transition-all duration-300"
    >
      <div className="flex items-center justify-between mb-3">
        <div className="flex items-center gap-2">
          <div className="w-8 h-8 rounded-lg bg-gradient-to-br from-primary-500 to-emerald-400 flex items-center justify-center">
            <Target className="w-4 h-4 text-white" />
          </div>
          <h4 className="font-semibold text-gray-800">{goal.goalName}</h4>
        </div>
        <span className="text-sm font-bold text-primary-600">
          <CountUp end={progress} decimals={0} suffix="%" />
        </span>
      </div>
      <div className="h-2 bg-gray-100 rounded-full overflow-hidden mb-2">
        <motion.div
          className="h-full bg-gradient-to-r from-primary-500 to-emerald-400 rounded-full"
          initial={{ width: 0 }}
          animate={isInView ? { width: `${Math.min(progress, 100)}%` } : {}}
          transition={{ duration: 1, delay: 0.3 + index * 0.1 }}
        />
      </div>
      <div className="flex justify-between text-xs text-gray-500">
        <span><CountUp end={goal.currentKg || 0} decimals={1} /> kg</span>
        <span>{goal.targetKg.toFixed(1)} kg</span>
      </div>
    </motion.div>
  );
};

interface ImpactCardProps {
  icon: LucideIcon;
  value: number;
  label: string;
  gradient: string;
  iconBg: string;
  decimals?: number;
  index: number;
}

const ImpactCard = ({ icon: Icon, value, label, gradient, iconBg, decimals = 1, index }: ImpactCardProps) => {
  const { ref, isInView } = useInView(0.2);

  return (
    <motion.div
      ref={ref}
      initial={{ opacity: 0, scale: 0.9 }}
      animate={isInView ? { opacity: 1, scale: 1 } : {}}
      transition={{ duration: 0.4, delay: index * 0.1 }}
      className="group relative overflow-hidden rounded-xl bg-white/60 backdrop-blur-sm border border-gray-100 p-4 hover:shadow-lg transition-all duration-300 hover:-translate-y-0.5"
    >
      <div className={`absolute inset-0 bg-gradient-to-br ${gradient} opacity-0 group-hover:opacity-5 transition-opacity duration-300`} />
      <div className="relative">
        <motion.div
          className={`w-10 h-10 rounded-lg ${iconBg} flex items-center justify-center mb-3`}
          whileHover={{ scale: 1.1, rotate: 10 }}
        >
          <Icon className="w-5 h-5" />
        </motion.div>
        <p className="text-2xl font-bold text-gray-900">
          <CountUp end={value} decimals={decimals} />
        </p>
        <p className="text-xs text-gray-500 mt-1">{label}</p>
      </div>
    </motion.div>
  );
};

// Report Modal Component
interface ReportModalProps {
  isOpen: boolean;
  onClose: () => void;
  data: DashboardData;
}

function ReportModal({ isOpen, onClose, data }: ReportModalProps) {
  const modalRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const handleEscape = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    if (isOpen) {
      document.addEventListener('keydown', handleEscape);
      document.body.style.overflow = 'hidden';
    }
    return () => {
      document.removeEventListener('keydown', handleEscape);
      document.body.style.overflow = '';
    };
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  const { wasteSummary, impactSummary, activeGoals, wasteByCategory } = data;
  const totalWaste = wasteSummary.totalWeightKg;
  const recyclingRate = totalWaste > 0 ? (wasteSummary.recycledKg / totalWaste) * 100 : 0;
  const categoryEntries = Object.entries(wasteByCategory || {});

  const handleDownload = () => {
    const reportContent = `
EcoTrack AI Pro - Environmental Impact Report
Generated: ${new Date().toLocaleDateString('en-US', { year: 'numeric', month: 'long', day: 'numeric' })}

═══════════════════════════════════════════
SUMMARY
═══════════════════════════════════════════
Total Waste Tracked: ${totalWaste.toFixed(1)} kg
Recycled: ${wasteSummary.recycledKg.toFixed(1)} kg (${recyclingRate.toFixed(1)}%)
Composted: ${wasteSummary.compostedKg.toFixed(1)} kg
Landfill: ${wasteSummary.landfillKg.toFixed(1)} kg
Total Entries: ${wasteSummary.totalEntries}

═══════════════════════════════════════════
ENVIRONMENTAL IMPACT
═══════════════════════════════════════════
CO2 Saved: ${impactSummary.co2SavedKg.toFixed(1)} kg
Energy Saved: ${impactSummary.energySavedKwh.toFixed(1)} kWh
Water Saved: ${impactSummary.waterSavedLiters.toFixed(0)} liters
Trees Equivalent: ${impactSummary.treesEquivalent.toFixed(2)}
Landfill Diverted: ${impactSummary.landfillDivertedKg.toFixed(1)} kg

═══════════════════════════════════════════
WASTE BY CATEGORY
═══════════════════════════════════════════
${categoryEntries.map(([cat, val]) => `${cat}: ${val.toFixed(1)} kg`).join('\n')}

═══════════════════════════════════════════
ACTIVE GOALS
═══════════════════════════════════════════
${activeGoals.map((g: Goal) => `${g.goalName}: ${g.currentKg}/${g.targetKg} kg (${((g.currentKg || 0) / g.targetKg * 100).toFixed(0)}%)`).join('\n')}
    `.trim();

    const blob = new Blob([reportContent], { type: 'text/plain' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `ecotrack-report-${new Date().toISOString().split('T')[0]}.txt`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <AnimatePresence>
      {isOpen && (
        <>
          {/* Backdrop */}
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={onClose}
            className="fixed inset-0 bg-black/50 backdrop-blur-sm z-50"
          />
          
          {/* Modal */}
          <motion.div
            initial={{ opacity: 0, scale: 0.95, y: 20 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={{ opacity: 0, scale: 0.95, y: 20 }}
            transition={{ type: 'spring', damping: 25, stiffness: 300 }}
            className="fixed inset-4 md:inset-10 z-50 flex items-center justify-center"
          >
            <div
              ref={modalRef}
              className="w-full max-w-4xl max-h-full overflow-y-auto bg-white rounded-3xl shadow-2xl"
            >
              {/* Report Header */}
              <div className="relative overflow-hidden bg-gradient-to-r from-emerald-600 via-green-500 to-teal-500 p-8 text-white rounded-t-3xl">
                <FloatingParticles />
                <div className="relative flex items-center justify-between">
                  <div>
                    <div className="flex items-center gap-3 mb-2">
                      <Leaf className="w-8 h-8" />
                      <h2 className="text-3xl font-bold">Environmental Report</h2>
                    </div>
                    <p className="text-white/80">
                      {new Date().toLocaleDateString('en-US', { year: 'numeric', month: 'long', day: 'numeric' })}
                    </p>
                  </div>
                  <button
                    onClick={onClose}
                    className="p-2 rounded-xl bg-white/20 hover:bg-white/30 transition-colors"
                  >
                    <X className="w-6 h-6" />
                  </button>
                </div>
              </div>

              {/* Report Content */}
              <div className="p-8 space-y-8">
                {/* Key Metrics */}
                <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                  <MetricBox icon={Trash2} label="Total Waste" value={`${totalWaste.toFixed(1)} kg`} color="from-gray-500 to-gray-600" />
                  <MetricBox icon={Recycle} label="Recycled" value={`${wasteSummary.recycledKg.toFixed(1)} kg`} color="from-primary-500 to-primary-600" />
                  <MetricBox icon={Wind} label="CO2 Saved" value={`${impactSummary.co2SavedKg.toFixed(1)} kg`} color="from-accent-500 to-accent-600" />
                  <MetricBox icon={Droplets} label="Water Saved" value={`${impactSummary.waterSavedLiters.toFixed(0)} L`} color="from-blue-500 to-blue-600" />
                </div>

                {/* Category Breakdown */}
                <div>
                  <h3 className="text-xl font-bold text-gray-900 mb-4 flex items-center gap-2">
                    <BarChart3 className="w-5 h-5 text-primary-500" />
                    Waste Breakdown
                  </h3>
                  <div className="space-y-3">
                    {categoryEntries.map(([cat, val], i) => {
                      const pct = totalWaste > 0 ? (val / totalWaste) * 100 : 0;
                      return (
                        <div key={cat} className="flex items-center gap-4">
                          <div className="w-24 text-sm font-medium text-gray-700 capitalize">{cat}</div>
                          <div className="flex-1 h-3 bg-gray-100 rounded-full overflow-hidden">
                            <motion.div
                              initial={{ width: 0 }}
                              animate={{ width: `${pct}%` }}
                              transition={{ duration: 1, delay: i * 0.1 }}
                              className="h-full rounded-full"
                              style={{ backgroundColor: COLORS[i % COLORS.length] }}
                            />
                          </div>
                          <div className="w-20 text-sm text-gray-500 text-right">{val.toFixed(1)} kg</div>
                          <div className="w-16 text-sm text-gray-400 text-right">{pct.toFixed(0)}%</div>
                        </div>
                      );
                    })}
                  </div>
                </div>

                {/* Goals Progress */}
                <div>
                  <h3 className="text-xl font-bold text-gray-900 mb-4 flex items-center gap-2">
                    <Award className="w-5 h-5 text-primary-500" />
                    Goals Progress
                  </h3>
                  <div className="space-y-3">
                    {activeGoals.map((goal: Goal) => (
                      <div key={goal.id} className="bg-gray-50 rounded-xl p-4">
                        <div className="flex items-center justify-between mb-2">
                          <span className="font-medium text-gray-800">{goal.goalName}</span>
                          <span className="text-sm font-bold text-primary-600">
                            {((goal.currentKg || 0) / goal.targetKg * 100).toFixed(0)}%
                          </span>
                        </div>
                        <div className="h-2 bg-gray-200 rounded-full overflow-hidden">
                          <div
                            className="h-full bg-gradient-to-r from-primary-500 to-emerald-400 rounded-full"
                            style={{ width: `${Math.min(((goal.currentKg || 0) / goal.targetKg) * 100, 100)}%` }}
                          />
                        </div>
                        <div className="mt-1 text-xs text-gray-500">
                          {goal.currentKg?.toFixed(1)} / {goal.targetKg.toFixed(1)} kg
                        </div>
                      </div>
                    ))}
                  </div>
                </div>

                {/* Impact Summary */}
                <div className="bg-gradient-to-br from-emerald-50 to-teal-50 rounded-2xl p-6 border border-emerald-100">
                  <h3 className="text-xl font-bold text-gray-900 mb-4 flex items-center gap-2">
                    <Globe className="w-5 h-5 text-emerald-600" />
                    Your Impact
                  </h3>
                  <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                    <ImpactStat label="CO2 Saved" value={`${impactSummary.co2SavedKg.toFixed(1)} kg`} />
                    <ImpactStat label="Energy Saved" value={`${impactSummary.energySavedKwh.toFixed(1)} kWh`} />
                    <ImpactStat label="Water Saved" value={`${impactSummary.waterSavedLiters.toFixed(0)} L`} />
                    <ImpactStat label="Trees Equivalent" value={impactSummary.treesEquivalent.toFixed(2)} />
                  </div>
                </div>

                {/* Download Button */}
                <div className="flex justify-center pt-4">
                  <motion.button
                    whileHover={{ scale: 1.05 }}
                    whileTap={{ scale: 0.95 }}
                    onClick={handleDownload}
                    className="flex items-center gap-2 px-8 py-4 bg-gradient-to-r from-emerald-600 to-teal-600 text-white rounded-xl font-semibold shadow-lg hover:shadow-xl transition-all"
                  >
                    <Download className="w-5 h-5" />
                    Download Report
                  </motion.button>
                </div>
              </div>
            </div>
          </motion.div>
        </>
      )}
    </AnimatePresence>
  );
}

function MetricBox({ icon: Icon, label, value, color }: { icon: LucideIcon; label: string; value: string; color: string }) {
  return (
    <div className={`bg-gradient-to-br ${color} rounded-xl p-4 text-white`}>
      <Icon className="w-6 h-6 mb-2 opacity-80" />
      <p className="text-2xl font-bold">{value}</p>
      <p className="text-sm opacity-80">{label}</p>
    </div>
  );
}

function ImpactStat({ label, value }: { label: string; value: string }) {
  return (
    <div className="text-center">
      <p className="text-2xl font-bold text-emerald-700">{value}</p>
      <p className="text-sm text-emerald-600">{label}</p>
    </div>
  );
}

function Dashboard() {
  const [dashboardData, setDashboardData] = useState<DashboardData | null>(null);
  const [loading, setLoading] = useState(true);
  const [showReport, setShowReport] = useState(false);
  const { error: showError } = useToast();
  const headerRef = useRef<HTMLDivElement>(null);
  const [headerInView, setHeaderInView] = useState(false);

  useEffect(() => {
    const observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          setHeaderInView(true);
          observer.unobserve(entry.target);
        }
      },
      { threshold: 0.1 }
    );
    if (headerRef.current) {
      observer.observe(headerRef.current);
    }
    return () => observer.disconnect();
  }, []);

  useEffect(() => {
    const fetchData = async () => {
      try {
        const response = await dashboardAPI.getDashboard();
        const data = response.data as DashboardData;
        setDashboardData({
          wasteSummary: {
            totalWeightKg: data.wasteSummary?.totalWeightKg ?? 0,
            recycledKg: data.wasteSummary?.recycledKg ?? 0,
            compostedKg: data.wasteSummary?.compostedKg ?? 0,
            landfillKg: data.wasteSummary?.landfillKg ?? 0,
            totalEntries: data.wasteSummary?.totalEntries ?? 0,
            co2SavedKg: data.wasteSummary?.co2SavedKg ?? 0,
          },
          impactSummary: {
            co2SavedKg: data.impactSummary?.co2SavedKg ?? 0,
            energySavedKwh: data.impactSummary?.energySavedKwh ?? 0,
            treesEquivalent: data.impactSummary?.treesEquivalent ?? 0,
            waterSavedLiters: data.impactSummary?.waterSavedLiters ?? 0,
            landfillDivertedKg: data.impactSummary?.landfillDivertedKg ?? 0,
          },
          activeGoals: Array.isArray(data.activeGoals) ? data.activeGoals : [],
          wasteByCategory: data.wasteByCategory ?? {},
          recentInsights: Array.isArray(data.recentInsights) ? data.recentInsights : [],
        });
      } catch {
        showError('Failed to load dashboard data');
        setDashboardData({
          wasteSummary: { totalWeightKg: 0, recycledKg: 0, compostedKg: 0, landfillKg: 0, totalEntries: 0, co2SavedKg: 0 },
          impactSummary: { co2SavedKg: 0, energySavedKwh: 0, treesEquivalent: 0, waterSavedLiters: 0, landfillDivertedKg: 0 },
          activeGoals: [],
          wasteByCategory: {},
          recentInsights: [],
        });
      } finally {
        setLoading(false);
      }
    };
    fetchData();
  }, [showError]);

  if (loading) {
    return (
      <div className="flex items-center justify-center h-96">
        <motion.div
          animate={{ rotate: 360 }}
          transition={{ duration: 2, repeat: Infinity, ease: 'linear' }}
        >
          <Leaf className="w-12 h-12 text-primary-500" />
        </motion.div>
      </div>
    );
  }

  if (!dashboardData) {
    return (
      <div className="text-center py-12">
        <p className="text-gray-500">Failed to load dashboard data</p>
      </div>
    );
  }

  const { wasteSummary, impactSummary, activeGoals, wasteByCategory, recentInsights } = dashboardData;

  const categoryData: CategoryData[] = Object.entries(wasteByCategory || {}).map(([name, value]) => ({
    name: name.charAt(0).toUpperCase() + name.slice(1),
    value,
  }));

  // EcoTree health: based on recycling+composting ratio (not total weight)
  // A user who recycles/composts 100% of their waste gets 100, even if it's just 0.5kg
  const totalDiverted = wasteSummary.recycledKg + wasteSummary.compostedKg;
  const diversionRate = wasteSummary.totalWeightKg > 0
    ? (totalDiverted / wasteSummary.totalWeightKg) * 100
    : 0;
  // Bonus points for consistency (more entries = more engaged)
  const engagementBonus = Math.min(20, wasteSummary.totalEntries * 2);
  const wasteScore = Math.min(100, Math.round(diversionRate + engagementBonus));

  // Recycling ratio: what % of waste was diverted from landfill (recycled OR composted)
  const recyclingRatio = wasteSummary.totalWeightKg > 0
    ? totalDiverted / wasteSummary.totalWeightKg
    : 0;

  return (
    <div className="space-y-8">
      {/* Header */}
      <motion.div
        ref={headerRef}
        initial={{ opacity: 0, y: -20 }}
        animate={headerInView ? { opacity: 1, y: 0 } : {}}
        transition={{ duration: 0.6, type: 'spring' }}
        className="relative overflow-hidden rounded-3xl bg-gradient-to-r from-emerald-600 via-green-500 to-teal-500 p-8 text-white shadow-2xl"
      >
        <FloatingParticles />
        <div className="relative flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
          <div>
            <div className="flex items-center gap-3 mb-2">
              <motion.div
                animate={{ rotate: [0, 10, -10, 0] }}
                transition={{ duration: 4, repeat: Infinity }}
              >
                <Sparkles className="w-6 h-6 text-yellow-300" />
              </motion.div>
              <h1 className="text-4xl font-bold tracking-tight">Dashboard</h1>
            </div>
            <p className="text-lg text-white/80">Track your environmental impact in real-time</p>
            <div className="flex items-center gap-4 mt-3 text-sm text-white/60">
              <span className="flex items-center gap-1">
                <Calendar className="w-4 h-4" />
                {new Date().toLocaleDateString('en-US', { month: 'long', year: 'numeric' })}
              </span>
              <span className="flex items-center gap-1">
                <ChevronRight className="w-4 h-4" />
                {wasteSummary.totalEntries} entries tracked
              </span>
            </div>
          </div>
          <motion.button
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
            onClick={() => setShowReport(true)}
            className="cursor-interactive px-6 py-3 bg-white/20 backdrop-blur-sm rounded-xl font-medium hover:bg-white/30 transition-colors flex items-center gap-2 border border-white/20"
          >
            <Download className="w-5 h-5" />
            View Report
          </motion.button>
        </div>
      </motion.div>

      {/* Stats Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-6">
        <StatCard
          icon={Trash2}
          label="Total Waste Tracked"
          value={wasteSummary.totalWeightKg}
          unit="kg"
          gradient="from-gray-500 to-gray-600"
          glowColor="gray"
          index={0}
        />
        <StatCard
          icon={Recycle}
          label="Recycled"
          value={wasteSummary.recycledKg}
          unit="kg"
          gradient="from-primary-500 to-primary-600"
          glowColor="primary"
          index={1}
        />
        <StatCard
          icon={Wind}
          label="CO2 Saved"
          value={impactSummary.co2SavedKg}
          unit="kg"
          gradient="from-accent-500 to-accent-600"
          glowColor="accent"
          index={2}
        />
        <StatCard
          icon={Droplets}
          label="Water Saved"
          value={impactSummary.waterSavedLiters}
          unit="L"
          gradient="from-blue-500 to-blue-600"
          glowColor="blue"
          decimals={0}
          index={3}
        />
      </div>

      {/* 3D EcoTree Scene */}
      <div className="grid grid-cols-1 xl:grid-cols-2 gap-6">
        <StaggerItem>
          <div className="relative overflow-hidden rounded-2xl bg-white/70 backdrop-blur-xl border border-white/20 shadow-lg p-6">
            <h3 className="text-lg font-semibold text-gray-800 mb-4 flex items-center gap-2">
              <Leaf className="w-5 h-5 text-emerald-500" />
              Your EcoTree
            </h3>
            <div className="h-[320px] rounded-xl overflow-hidden bg-gradient-to-b from-sky-100 to-emerald-50">
              <Scene wasteScore={wasteScore} recyclingRatio={recyclingRatio} />
            </div>
            <div className="mt-4 flex items-center justify-between text-sm text-gray-600">
              <span>Health Score: <CountUp end={wasteScore} decimals={0} suffix="/100" /></span>
              <span>Recycling: <CountUp end={recyclingRatio * 100} decimals={0} suffix="%" /></span>
            </div>
          </div>
        </StaggerItem>

        {/* Category Distribution */}
        <StaggerItem>
          <div className="chart-container">
            <h3 className="text-lg font-semibold text-gray-800 mb-4">Waste by Category</h3>
            {categoryData.length > 0 ? (
              <div className="space-y-3">
                {categoryData.map((entry, index) => {
                  const percentage = wasteSummary.totalWeightKg > 0
                    ? (entry.value / wasteSummary.totalWeightKg) * 100
                    : 0;
                  return (
                    <div key={entry.name} className="group">
                      <div className="flex items-center justify-between mb-1">
                        <div className="flex items-center gap-2">
                          <div
                            className="w-3 h-3 rounded-full"
                            style={{ backgroundColor: COLORS[index % COLORS.length] }}
                          />
                          <span className="text-sm font-medium text-gray-700">{entry.name}</span>
                        </div>
                        <span className="text-sm text-gray-500">{entry.value.toFixed(1)} kg</span>
                      </div>
                      <div className="h-2 bg-gray-100 rounded-full overflow-hidden">
                        <motion.div
                          initial={{ width: 0 }}
                          animate={{ width: `${percentage}%` }}
                          transition={{ duration: 1, delay: index * 0.1, ease: 'easeOut' }}
                          className="h-full rounded-full"
                          style={{ backgroundColor: COLORS[index % COLORS.length] }}
                        />
                      </div>
                    </div>
                  );
                })}
              </div>
            ) : (
              <div className="flex items-center justify-center h-[280px] text-gray-400">
                <p>No category data available yet</p>
              </div>
            )}
          </div>
        </StaggerItem>
      </div>

      {/* Goals & Impact Row */}
      <div className="grid grid-cols-1 xl:grid-cols-2 gap-6">
        {/* Active Goals */}
        <StaggerItem>
          <div className="chart-container">
            <div className="flex items-center justify-between mb-4">
              <h3 className="text-lg font-semibold text-gray-800 flex items-center gap-2">
                <Target className="w-5 h-5 text-primary-500" />
                Active Goals
              </h3>
            </div>
            <div className="space-y-3">
              {Array.isArray(activeGoals) && activeGoals.length > 0 ? (
                activeGoals.map((goal, i) => (
                  <GoalCard key={goal.id} goal={goal} index={i} />
                ))
              ) : (
                <p className="text-gray-500 text-center py-8">No active goals. Create one to get started!</p>
              )}
            </div>
          </div>
        </StaggerItem>

        {/* Environmental Impact */}
        <StaggerItem>
          <div className="chart-container">
            <h3 className="text-lg font-semibold text-gray-800 mb-4 flex items-center gap-2">
              <Leaf className="w-5 h-5 text-primary-500" />
              Environmental Impact
            </h3>
            <div className="grid grid-cols-2 gap-4">
              <ImpactCard
                icon={Zap}
                value={impactSummary.energySavedKwh}
                label="kWh Energy Saved"
                gradient="from-green-50 to-green-100"
                iconBg="bg-green-100"
                index={0}
              />
              <ImpactCard
                icon={Droplets}
                value={impactSummary.waterSavedLiters}
                label="Liters Water Saved"
                gradient="from-blue-50 to-blue-100"
                iconBg="bg-blue-100"
                decimals={0}
                index={1}
              />
              <ImpactCard
                icon={Leaf}
                value={impactSummary.treesEquivalent}
                label="Trees Equivalent"
                gradient="from-amber-50 to-amber-100"
                iconBg="bg-amber-100"
                index={2}
              />
              <ImpactCard
                icon={Wind}
                value={impactSummary.co2SavedKg}
                label="kg CO2 Saved"
                gradient="from-purple-50 to-purple-100"
                iconBg="bg-purple-100"
                index={3}
              />
            </div>
          </div>
        </StaggerItem>
      </div>

      {/* Recent Insights */}
      {Array.isArray(recentInsights) && recentInsights.length > 0 && (
        <StaggerGrid>
          <StaggerItem>
            <div className="chart-container">
              <h3 className="text-lg font-semibold text-gray-800 mb-4 flex items-center gap-2">
                <Lightbulb className="w-5 h-5 text-yellow-500" />
                AI Insights
              </h3>
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                {recentInsights.slice(0, 3).map((insight: Insight, index: number) => (
                  <div
                    key={insight.id || index}
                    className="bg-gradient-to-br from-gray-50 to-white rounded-xl p-4 border border-gray-100 hover:shadow-lg transition-shadow"
                  >
                    <div className="flex items-start gap-3">
                      <div className={`p-2 rounded-lg ${
                        insight.priority === 'HIGH' ? 'bg-red-100' :
                        insight.priority === 'MEDIUM' ? 'bg-yellow-100' : 'bg-green-100'
                      }`}>
                        <ArrowUpRight className={`w-4 h-4 ${
                          insight.priority === 'HIGH' ? 'text-red-600' :
                          insight.priority === 'MEDIUM' ? 'text-yellow-600' : 'text-green-600'
                        }`} />
                      </div>
                      <div>
                        <h4 className="font-semibold text-gray-800 text-sm">{insight.title}</h4>
                        <p className="text-xs text-gray-500 mt-1 line-clamp-2">{insight.recommendation}</p>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </StaggerItem>
        </StaggerGrid>
      )}

      {/* Report Modal */}
      <ReportModal
        isOpen={showReport}
        onClose={() => setShowReport(false)}
        data={dashboardData}
      />
    </div>
  );
}

export default Dashboard;
