import { useState, useEffect } from 'react';
import { motion } from 'framer-motion';
import {
  Lightbulb,
  Sparkles,
  ArrowUpRight,
  AlertTriangle,
  Info,
  CheckCircle,
  RefreshCw,
  Zap,
  Leaf,
  TrendingDown,
  Target,
  LucideIcon,
} from 'lucide-react';
import { aiAPI } from '../services/api';
import { useToast } from '../hooks/useToast';

interface Insight {
  id: string;
  title: string;
  recommendation: string;
  priority: 'HIGH' | 'MEDIUM' | 'LOW';
  insightType?: string;
  category?: string;
  tips?: string[];
  createdAt?: string;
}

interface PriorityConfig {
  color: string;
  bgColor: string;
  borderColor: string;
  textColor: string;
  icon: LucideIcon;
}

const priorityConfig: Record<string, PriorityConfig> = {
  HIGH: {
    color: 'from-red-500 to-red-600',
    bgColor: 'bg-red-50',
    borderColor: 'border-red-200',
    textColor: 'text-red-700',
    icon: AlertTriangle,
  },
  MEDIUM: {
    color: 'from-yellow-500 to-yellow-600',
    bgColor: 'bg-yellow-50',
    borderColor: 'border-yellow-200',
    textColor: 'text-yellow-700',
    icon: Info,
  },
  LOW: {
    color: 'from-green-500 to-green-600',
    bgColor: 'bg-green-50',
    borderColor: 'border-green-200',
    textColor: 'text-green-700',
    icon: CheckCircle,
  },
};

const categoryIcons: Record<string, LucideIcon> = {
  organic: Leaf,
  plastic: Zap,
  paper: TrendingDown,
  glass: Target,
  metal: Zap,
  electronics: Sparkles,
  general: Lightbulb,
};

function Insights() {
  const [insights, setInsights] = useState<Insight[]>([]);
  const [loading, setLoading] = useState(true);
  const [generating, setGenerating] = useState(false);
  const [selectedFilter, setSelectedFilter] = useState('all');
  const { success, error: showError } = useToast();

  useEffect(() => {
    fetchInsights();
  }, []);

  const fetchInsights = async () => {
    try {
      setLoading(true);
      const response = await aiAPI.getAllInsights();
      const data = response.data;
      setInsights(Array.isArray(data) ? data : []);
    } catch {
      setInsights([]);
      showError('Failed to load insights');
    } finally {
      setLoading(false);
    }
  };

  const handleGenerateInsights = async () => {
    setGenerating(true);
    try {
      const response = await aiAPI.generateInsights();
      const data = response.data;
      const newInsights = Array.isArray(data) ? data : [];
      setInsights(newInsights);
      success(`Generated ${newInsights.length} AI insights!`);
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      showError(axiosError.response?.data?.message || 'Failed to generate insights');
    } finally {
      setGenerating(false);
    }
  };

  const insightsList = Array.isArray(insights) ? insights : [];
  const filteredInsights = selectedFilter === 'all'
    ? insightsList
    : insightsList.filter((insight) => insight.priority === selectedFilter);

  if (loading) {
    return (
      <div className="flex items-center justify-center h-96">
        <motion.div
          animate={{ rotate: 360 }}
          transition={{ duration: 2, repeat: Infinity, ease: 'linear' }}
        >
          <Lightbulb className="w-12 h-12 text-yellow-500" />
        </motion.div>
      </div>
    );
  }

  return (
    <div className="space-y-8">
      {/* Header */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold text-gray-900">AI Insights</h1>
          <p className="text-gray-500 mt-1">Smart recommendations powered by AI</p>
        </div>
        <motion.button
          whileHover={{ scale: 1.05 }}
          whileTap={{ scale: 0.95 }}
          onClick={handleGenerateInsights}
          disabled={generating}
          className="btn-primary flex items-center gap-2"
        >
          {generating ? (
            <motion.div
              animate={{ rotate: 360 }}
              transition={{ duration: 1, repeat: Infinity, ease: 'linear' }}
            >
              <RefreshCw className="w-5 h-5" />
            </motion.div>
          ) : (
            <Sparkles className="w-5 h-5" />
          )}
          {generating ? 'Analyzing...' : 'Generate Insights'}
        </motion.button>
      </div>

      {/* Summary Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {Object.entries(priorityConfig).map(([priority, config], index) => {
          const count = insightsList.filter((i) => i.priority === priority).length;
          const Icon = config.icon;

          return (
            <motion.div
              key={priority}
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: index * 0.1 }}
              className={`glass-card p-6 ${config.bgColor} ${config.borderColor}`}
            >
              <div className="flex items-center justify-between">
                <div>
                  <p className={`text-sm font-medium ${config.textColor}`}>{priority} Priority</p>
                  <p className="text-3xl font-bold text-gray-900 mt-2">{count}</p>
                </div>
                <div className={`p-3 rounded-xl bg-gradient-to-br ${config.color}`}>
                  <Icon className="w-6 h-6 text-white" />
                </div>
              </div>
            </motion.div>
          );
        })}
      </div>

      {/* Filters */}
      <div className="flex gap-2 overflow-x-auto pb-2">
        <button
          onClick={() => setSelectedFilter('all')}
          className={`px-4 py-2 rounded-xl text-sm font-medium whitespace-nowrap transition-all ${
            selectedFilter === 'all'
              ? 'bg-primary-500 text-white'
              : 'bg-white text-gray-600 hover:bg-gray-50 border border-gray-200'
          }`}
        >
          All Insights
        </button>
        {['HIGH', 'MEDIUM', 'LOW'].map((priority) => (
          <button
            key={priority}
            onClick={() => setSelectedFilter(priority)}
            className={`px-4 py-2 rounded-xl text-sm font-medium whitespace-nowrap transition-all ${
              selectedFilter === priority
                ? `bg-gradient-to-r ${priorityConfig[priority].color} text-white`
                : 'bg-white text-gray-600 hover:bg-gray-50 border border-gray-200'
            }`}
          >
            {priority} Priority
          </button>
        ))}
      </div>

      {/* Insights List */}
      <div className="space-y-4">
        {filteredInsights.length > 0 ? (
          filteredInsights.map((insight, index) => {
            const config = priorityConfig[insight.priority] || priorityConfig.LOW;
            const Icon = config.icon;
            const CategoryIcon = categoryIcons[insight.category ?? ''] || Lightbulb;

            return (
              <motion.div
                key={insight.id || index}
                initial={{ opacity: 0, y: 20 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: index * 0.05 }}
                className={`glass-card p-6 hover:shadow-xl transition-all duration-300 ${config.bgColor} ${config.borderColor}`}
              >
                <div className="flex items-start gap-4">
                  {/* Icon */}
                  <div className={`p-3 rounded-xl bg-gradient-to-br ${config.color} shadow-lg`}>
                    <Icon className="w-6 h-6 text-white" />
                  </div>

                  {/* Content */}
                  <div className="flex-1">
                    <div className="flex items-start justify-between gap-4">
                      <div>
                        <div className="flex items-center gap-2 mb-1">
                          <span className={`badge ${config.bgColor} ${config.textColor}`}>
                            {insight.priority}
                          </span>
                          {insight.insightType && (
                            <span className="badge bg-gray-100 text-gray-600 capitalize">
                              {insight.insightType.replace('_', ' ')}
                            </span>
                          )}
                          {insight.category && (
                            <span className="badge bg-gray-100 text-gray-600 capitalize flex items-center gap-1">
                              <CategoryIcon className="w-3 h-3" />
                              {insight.category}
                            </span>
                          )}
                        </div>
                        <h3 className="text-lg font-semibold text-gray-800 mt-2">
                          {insight.title}
                        </h3>
                      </div>
                      <ArrowUpRight className="w-5 h-5 text-gray-400 flex-shrink-0" />
                    </div>

                    <p className="text-gray-600 mt-3 leading-relaxed">
                      {insight.recommendation}
                    </p>

                    {/* Tips Section */}
                    {(() => {
                      const tips = Array.isArray(insight.tips) ? insight.tips : [];
                      return tips.length > 0 ? (
                        <div className="mt-4 pt-4 border-t border-gray-200">
                          <p className="text-sm font-medium text-gray-700 mb-2">Quick Tips:</p>
                          <ul className="space-y-1">
                            {tips.map((tip: string, tipIndex: number) => (
                              <li key={tipIndex} className="flex items-start gap-2 text-sm text-gray-600">
                                <CheckCircle className="w-4 h-4 text-green-500 flex-shrink-0 mt-0.5" />
                                {tip}
                              </li>
                            ))}
                          </ul>
                        </div>
                      ) : null;
                    })()}
                  </div>
                </div>
              </motion.div>
            );
          })
        ) : (
          <div className="text-center py-12">
            <Lightbulb className="w-16 h-16 text-gray-300 mx-auto mb-4" />
            <p className="text-gray-500">
              {selectedFilter === 'all'
                ? 'No insights yet. Generate some to get started!'
                : `No ${selectedFilter} priority insights found.`}
            </p>
            {selectedFilter === 'all' && (
              <button onClick={handleGenerateInsights} className="mt-4 btn-primary">
                Generate Insights
              </button>
            )}
          </div>
        )}
      </div>

      {/* AI Waste Categorizer */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.5 }}
        className="glass-card p-6 bg-gradient-to-br from-primary-50 to-accent-50 border-primary-200"
      >
        <div className="flex items-center gap-3 mb-4">
          <Sparkles className="w-6 h-6 text-primary-500" />
          <h3 className="text-lg font-semibold text-gray-800">AI Waste Categorizer</h3>
        </div>
        <p className="text-gray-600 mb-4">
          Describe any waste item and our AI will instantly categorize it and provide disposal recommendations.
        </p>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="bg-white rounded-xl p-4">
            <h4 className="font-medium text-gray-700 mb-2">Try these examples:</h4>
            <ul className="space-y-2 text-sm text-gray-600">
              <li className="flex items-center gap-2">
                <Leaf className="w-4 h-4 text-green-500" />
                Banana peels and apple cores
              </li>
              <li className="flex items-center gap-2">
                <Zap className="w-4 h-4 text-yellow-500" />
                Old phone charger and broken headphones
              </li>
              <li className="flex items-center gap-2">
                <Target className="w-4 h-4 text-blue-500" />
                Cardboard boxes and newspaper
              </li>
            </ul>
          </div>
          <div className="bg-white rounded-xl p-4">
            <h4 className="font-medium text-gray-700 mb-2">How it works:</h4>
            <ol className="space-y-2 text-sm text-gray-600 list-decimal list-inside">
              <li>Enter waste item name on the Waste Log page</li>
              <li>AI analyzes and categorizes in real-time</li>
              <li>Get disposal recommendations automatically</li>
              <li>Track your recycling progress over time</li>
            </ol>
          </div>
        </div>
      </motion.div>
    </div>
  );
}

export default Insights;
