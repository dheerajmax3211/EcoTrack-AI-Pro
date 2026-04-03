import { useState, useEffect, ChangeEvent, FormEvent } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import {
  Target,
  Plus,
  X,
  Trophy,
  TrendingUp,
  Calendar,
  CheckCircle,
} from 'lucide-react';
import { goalAPI } from '../services/api';
import { useToast } from '../hooks/useToast';
import { Goal } from '../types';

function Goals() {
  const [goals, setGoals] = useState<Goal[]>([]);
  const [loading, setLoading] = useState(true);
  const [showForm, setShowForm] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [formData, setFormData] = useState({
    goalName: '',
    targetKg: '',
    startDate: '',
    endDate: '',
  });
  const { success, error: showError } = useToast();

  useEffect(() => {
    fetchGoals();
  }, []);

  const fetchGoals = async () => {
    try {
      setLoading(true);
      const response = await goalAPI.getAll();
      const data = response.data;
      setGoals(Array.isArray(data) ? data : []);
    } catch {
      setGoals([]);
      showError('Failed to load goals');
    } finally {
      setLoading(false);
    }
  };

  const handleInputChange = (e: ChangeEvent<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  };

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const payload = {
        goalName: formData.goalName,
        targetKg: parseFloat(formData.targetKg),
        currentKg: 0,
        startDate: formData.startDate,
        endDate: formData.endDate,
      };
      await goalAPI.create(payload);
      setFormData({
        goalName: '',
        targetKg: '',
        startDate: '',
        endDate: '',
      });
      setShowForm(false);
      success('Goal created successfully!');
      fetchGoals();
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      showError(axiosError.response?.data?.message || 'Failed to create goal');
    } finally {
      setSubmitting(false);
    }
  };

  const handleUpdateProgress = async (id: string, additionalKg: number) => {
    try {
      await goalAPI.updateProgress(id, additionalKg);
      success(`Added ${additionalKg}kg to goal`);
      fetchGoals();
    } catch {
      showError('Failed to update progress');
    }
  };

  const handleDelete = async (id: string) => {
    try {
      await goalAPI.delete(id);
      success('Goal deleted');
      fetchGoals();
    } catch {
      showError('Failed to delete goal');
    }
  };

  const getProgressColor = (percent: number): string => {
    if (percent >= 100) return 'from-green-400 to-green-600';
    if (percent >= 75) return 'from-blue-400 to-blue-600';
    if (percent >= 50) return 'from-yellow-400 to-yellow-600';
    return 'from-orange-400 to-orange-600';
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center h-96">
        <motion.div
          animate={{ rotate: 360 }}
          transition={{ duration: 2, repeat: Infinity, ease: 'linear' }}
        >
          <Target className="w-12 h-12 text-primary-500" />
        </motion.div>
      </div>
    );
  }

  const goalsList = Array.isArray(goals) ? goals : [];

  return (
    <div className="space-y-8">
      {/* Header */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold text-gray-900">Recycling Goals</h1>
          <p className="text-gray-500 mt-1">Set targets and track your progress</p>
        </div>
        <motion.button
          whileHover={{ scale: 1.05 }}
          whileTap={{ scale: 0.95 }}
          onClick={() => setShowForm(!showForm)}
          className="btn-primary flex items-center gap-2"
        >
          {showForm ? <X className="w-5 h-5" /> : <Plus className="w-5 h-5" />}
          {showForm ? 'Cancel' : 'New Goal'}
        </motion.button>
      </div>

      {/* Add Goal Form */}
      <AnimatePresence>
        {showForm && (
          <motion.div
            initial={{ opacity: 0, height: 0 }}
            animate={{ opacity: 1, height: 'auto' }}
            exit={{ opacity: 0, height: 0 }}
            className="glass-card p-6"
          >
            <h2 className="text-xl font-semibold text-gray-800 mb-6">Create New Goal</h2>
            <form onSubmit={handleSubmit} className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="md:col-span-2">
                <label className="block text-sm font-medium text-gray-700 mb-1">Goal Name *</label>
                <input
                  type="text"
                  name="goalName"
                  value={formData.goalName}
                  onChange={handleInputChange}
                  className="input-field"
                  placeholder="e.g., Reduce plastic waste by 50%"
                  required
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Target Weight (kg) *</label>
                <input
                  type="number"
                  name="targetKg"
                  value={formData.targetKg}
                  onChange={handleInputChange}
                  className="input-field"
                  placeholder="100"
                  step="0.1"
                  min="0"
                  required
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Start Date *</label>
                <input
                  type="date"
                  name="startDate"
                  value={formData.startDate}
                  onChange={handleInputChange}
                  className="input-field"
                  required
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">End Date *</label>
                <input
                  type="date"
                  name="endDate"
                  value={formData.endDate}
                  onChange={handleInputChange}
                  className="input-field"
                  required
                />
              </div>

              <div className="md:col-span-2 flex justify-end gap-3">
                <button
                  type="button"
                  onClick={() => setShowForm(false)}
                  className="btn-secondary"
                >
                  Cancel
                </button>
                <button type="submit" className="btn-primary" disabled={submitting}>
                  {submitting ? (
                    <motion.div
                      animate={{ rotate: 360 }}
                      transition={{ duration: 1, repeat: Infinity, ease: 'linear' }}
                      className="w-5 h-5 border-2 border-white border-t-transparent rounded-full"
                    />
                  ) : (
                    'Create Goal'
                  )}
                </button>
              </div>
            </form>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Goals Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-6">
        {goalsList.length > 0 ? (
          goalsList.map((goal, index) => {
            const progress = goal.targetKg
              ? ((goal.currentKg || 0) / goal.targetKg) * 100
              : 0;
            const isComplete = progress >= 100;

            return (
              <motion.div
                key={goal.id}
                initial={{ opacity: 0, y: 20 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: index * 0.1 }}
                className={`glass-card p-6 ${isComplete ? 'border-green-200 bg-green-50/50' : ''}`}
              >
                {/* Goal Header */}
                <div className="flex items-start justify-between mb-4">
                  <div className="flex-1">
                    <h3 className="font-semibold text-gray-800">{goal.goalName}</h3>
                  </div>
                  {isComplete ? (
                    <Trophy className="w-6 h-6 text-yellow-500" />
                  ) : (
                    <Target className="w-6 h-6 text-gray-400" />
                  )}
                </div>

                {/* Progress */}
                <div className="mb-4">
                  <div className="flex items-center justify-between mb-2">
                    <span className="text-sm text-gray-500">Progress</span>
                    <span className="text-sm font-semibold text-gray-700">
                      {progress.toFixed(0)}%
                    </span>
                  </div>
                  <div className="progress-bar">
                    <div
                      className={`progress-fill bg-gradient-to-r ${getProgressColor(progress)}`}
                      style={{ width: `${Math.min(progress, 100)}%` }}
                    />
                  </div>
                  <div className="flex justify-between mt-2 text-xs text-gray-500">
                    <span>{(goal.currentKg || 0).toFixed(1)} kg</span>
                    <span>{goal.targetKg.toFixed(1)} kg</span>
                  </div>
                </div>

                {/* Dates */}
                <div className="flex items-center gap-4 text-xs text-gray-500 mb-4">
                  <div className="flex items-center gap-1">
                    <Calendar className="w-4 h-4" />
                    <span>{new Date(goal.startDate).toLocaleDateString()}</span>
                  </div>
                  <div className="flex items-center gap-1">
                    <Calendar className="w-4 h-4" />
                    <span>{new Date(goal.endDate).toLocaleDateString()}</span>
                  </div>
                </div>

                {/* Actions */}
                <div className="flex gap-2">
                  <button
                    onClick={() => handleUpdateProgress(goal.id, 1)}
                    className="flex-1 btn-secondary text-sm py-2 flex items-center justify-center gap-1"
                  >
                    <TrendingUp className="w-4 h-4" />
                    +1 kg
                  </button>
                  <button
                    onClick={() => handleUpdateProgress(goal.id, 5)}
                    className="flex-1 btn-secondary text-sm py-2 flex items-center justify-center gap-1"
                  >
                    <TrendingUp className="w-4 h-4" />
                    +5 kg
                  </button>
                  <button
                    onClick={() => handleDelete(goal.id)}
                    className="p-2 text-gray-400 hover:text-red-500 hover:bg-red-50 rounded-lg transition-all"
                  >
                    <X className="w-5 h-5" />
                  </button>
                </div>

                {/* Status Badge */}
                {isComplete && (
                  <div className="mt-4 flex items-center gap-2 text-green-600">
                    <CheckCircle className="w-4 h-4" />
                    <span className="text-sm font-medium">Goal Achieved!</span>
                  </div>
                )}
              </motion.div>
            );
          })
        ) : (
          <div className="col-span-full text-center py-12">
            <Target className="w-16 h-16 text-gray-300 mx-auto mb-4" />
            <p className="text-gray-500">No goals yet. Create one to start tracking!</p>
            <button
              onClick={() => setShowForm(true)}
              className="mt-4 btn-primary"
            >
              Create your first goal
            </button>
          </div>
        )}
      </div>
    </div>
  );
}

export default Goals;
