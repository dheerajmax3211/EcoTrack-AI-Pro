import { useState, useEffect, useRef, ChangeEvent, FormEvent } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import {
  Plus,
  Search,
  Trash2,
  X,
  Leaf,
  Recycle,
  Package,
  Apple,
  GlassWater,
  Cpu,
  FileText,
  Camera,
  LucideIcon,
} from 'lucide-react';
import { wasteAPI, aiAPI } from '../services/api';
import { useToast } from '../hooks/useToast';

interface WasteEntry {
  id: string;
  name: string;
  category: string;
  subcategory?: string;
  weightKg: number;
  quantity?: number;
  disposalMethod: string;
  location?: string;
  notes?: string;
  createdAt: string;
  updatedAt: string;
}

interface AISuggestion {
  category: string;
  confidence: number;
  suggestedDisposalMethod: string;
  tips: string[];
}

const categoryIcons: Record<string, LucideIcon> = {
  organic: Apple,
  plastic: Package,
  paper: FileText,
  glass: GlassWater,
  metal: Recycle,
  electronics: Cpu,
  general: Trash2,
};

const categoryColors: Record<string, string> = {
  organic: 'from-green-400 to-green-600',
  plastic: 'from-yellow-400 to-yellow-600',
  paper: 'from-blue-400 to-blue-600',
  glass: 'from-cyan-400 to-cyan-600',
  metal: 'from-gray-400 to-gray-600',
  electronics: 'from-purple-400 to-purple-600',
  general: 'from-orange-400 to-orange-600',
};

const disposalMethods = ['recycle', 'compost', 'landfill', 'donate', 'special_recycling'];

function WasteLog() {
  const [wasteEntries, setWasteEntries] = useState<WasteEntry[]>([]);
  const [loading, setLoading] = useState(true);
  const [showForm, setShowForm] = useState(false);
  const [searchTerm, setSearchTerm] = useState('');
  const [selectedCategory, setSelectedCategory] = useState('all');
  const [formData, setFormData] = useState({
    name: '',
    category: '',
    weightKg: '',
    disposalMethod: '',
    location: '',
    notes: '',
  });
  const [aiSuggestion, setAiSuggestion] = useState<AISuggestion | null>(null);
  const [aiLoading, setAiLoading] = useState(false);
  const [imagePreview, setImagePreview] = useState<string | null>(null);
  const [imageFile, setImageFile] = useState<File | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const { success, error: showError } = useToast();
  const debounceTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const fileInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    fetchWasteEntries();
    return () => {
      if (debounceTimerRef.current) clearTimeout(debounceTimerRef.current);
    };
  }, []);

  const fetchWasteEntries = async () => {
    try {
      setLoading(true);
      const response = await wasteAPI.getAll();
      const data = response.data as WasteEntry[];
      setWasteEntries(Array.isArray(data) ? data : []);
    } catch {
      setWasteEntries([]);
      showError('Failed to load waste entries');
    } finally {
      setLoading(false);
    }
  };

  const handleInputChange = (e: ChangeEvent<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));

    if (name === 'name' && value.length > 3) {
      if (debounceTimerRef.current) clearTimeout(debounceTimerRef.current);
      debounceTimerRef.current = setTimeout(async () => {
        setAiLoading(true);
        try {
          const response = await aiAPI.categorizeWaste(value);
          const suggestion = response.data as AISuggestion;
          setAiSuggestion(suggestion);
          if (suggestion && !formData.category) {
            setFormData((prev) => ({
              ...prev,
              category: suggestion.category || '',
              disposalMethod: suggestion.suggestedDisposalMethod || '',
            }));
          }
        } catch {
          // AI categorization failed, user can still manually select
        } finally {
          setAiLoading(false);
        }
      }, 500);
    }
  };

  const handleImageSelect = (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      setImageFile(file);
      const reader = new FileReader();
      reader.onloadend = () => setImagePreview(reader.result as string);
      reader.readAsDataURL(file);
    }
  };

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const payload = {
        name: formData.name,
        category: formData.category,
        weightKg: parseFloat(formData.weightKg),
        disposalMethod: formData.disposalMethod,
        location: formData.location || undefined,
        notes: formData.notes || undefined,
      };
      await wasteAPI.create(payload);

      if (imageFile) {
        const imageFormData = new FormData();
        imageFormData.append('image', imageFile);
        await wasteAPI.uploadImage(imageFormData);
      }

      setFormData({
        name: '',
        category: '',
        weightKg: '',
        disposalMethod: '',
        location: '',
        notes: '',
      });
      setAiSuggestion(null);
      setImagePreview(null);
      setImageFile(null);
      setShowForm(false);
      success('Waste entry added successfully!');
      fetchWasteEntries();
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      showError(axiosError.response?.data?.message || 'Failed to create waste entry');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id: string) => {
    try {
      await wasteAPI.delete(id);
      success('Waste entry deleted');
      fetchWasteEntries();
    } catch {
      showError('Failed to delete waste entry');
    }
  };

  const entries = Array.isArray(wasteEntries) ? wasteEntries : [];
  const filteredEntries = entries.filter((entry) => {
    const matchesSearch = entry.name?.toLowerCase().includes(searchTerm.toLowerCase());
    const matchesCategory = selectedCategory === 'all' || entry.category === selectedCategory;
    return matchesSearch && matchesCategory;
  });

  const categories = ['all', 'organic', 'plastic', 'paper', 'glass', 'metal', 'electronics', 'general'];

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

  return (
    <div className="space-y-8">
      {/* Header */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold text-gray-900">Waste Log</h1>
          <p className="text-gray-500 mt-1">Track and categorize your waste items</p>
        </div>
        <motion.button
          whileHover={{ scale: 1.05 }}
          whileTap={{ scale: 0.95 }}
          onClick={() => setShowForm(!showForm)}
          className="btn-primary flex items-center gap-2"
        >
          {showForm ? <X className="w-5 h-5" /> : <Plus className="w-5 h-5" />}
          {showForm ? 'Cancel' : 'Add Entry'}
        </motion.button>
      </div>

      {/* Add Entry Form */}
      <AnimatePresence>
        {showForm && (
          <motion.div
            initial={{ opacity: 0, height: 0 }}
            animate={{ opacity: 1, height: 'auto' }}
            exit={{ opacity: 0, height: 0 }}
            className="glass-card p-6"
          >
            <h2 className="text-xl font-semibold text-gray-800 mb-6">New Waste Entry</h2>
            <form onSubmit={handleSubmit} className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="md:col-span-2">
                <label className="block text-sm font-medium text-gray-700 mb-1">Item Name *</label>
                <input
                  type="text"
                  name="name"
                  value={formData.name}
                  onChange={handleInputChange}
                  className="input-field"
                  placeholder="e.g., Apple cores, Plastic bottles..."
                  required
                />
                {aiLoading && (
                  <div className="text-xs text-primary-500 mt-1 flex items-center gap-1">
                    <motion.div
                      animate={{ rotate: 360 }}
                      transition={{ duration: 1, repeat: Infinity, ease: 'linear' }}
                    >
                      <Leaf className="w-3 h-3" />
                    </motion.div>
                    AI is analyzing...
                  </div>
                )}
                {aiSuggestion && (
                  <div className="mt-2 p-3 bg-primary-50 rounded-lg border border-primary-200">
                    <p className="text-sm font-medium text-primary-700">AI Suggestion</p>
                    <p className="text-xs text-primary-600 mt-1">
                      Category: <span className="font-semibold capitalize">{aiSuggestion.category}</span> | 
                      Disposal: <span className="font-semibold capitalize">{aiSuggestion.suggestedDisposalMethod}</span>
                    </p>
                    <p className="text-xs text-primary-600 mt-1">
                      Confidence: {((aiSuggestion.confidence ?? 0) * 100).toFixed(0)}%
                    </p>
                    {aiSuggestion.tips && aiSuggestion.tips.length > 0 && (
                      <ul className="mt-2 space-y-1">
                        {aiSuggestion.tips.map((tip, i) => (
                          <li key={i} className="text-xs text-primary-600 flex items-start gap-1">
                            <span className="text-primary-400">•</span> {tip}
                          </li>
                        ))}
                      </ul>
                    )}
                  </div>
                )}
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Category *</label>
                <select
                  name="category"
                  value={formData.category}
                  onChange={handleInputChange}
                  className="input-field"
                  required
                >
                  <option value="">Select category</option>
                  {categories.filter((c) => c !== 'all').map((cat) => (
                    <option key={cat} value={cat} className="capitalize">{cat}</option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Weight (kg) *</label>
                <input
                  type="number"
                  name="weightKg"
                  value={formData.weightKg}
                  onChange={handleInputChange}
                  className="input-field"
                  placeholder="0.0"
                  step="0.01"
                  min="0"
                  required
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Disposal Method *</label>
                <select
                  name="disposalMethod"
                  value={formData.disposalMethod}
                  onChange={handleInputChange}
                  className="input-field"
                  required
                >
                  <option value="">Select method</option>
                  {disposalMethods.map((method) => (
                    <option key={method} value={method} className="capitalize">
                      {method.replace('_', ' ')}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Location</label>
                <input
                  type="text"
                  name="location"
                  value={formData.location}
                  onChange={handleInputChange}
                  className="input-field"
                  placeholder="e.g., Kitchen, Office..."
                />
              </div>

              <div className="md:col-span-2">
                <label className="block text-sm font-medium text-gray-700 mb-1">Notes</label>
                <textarea
                  name="notes"
                  value={formData.notes}
                  onChange={handleInputChange}
                  className="input-field"
                  rows={3}
                  placeholder="Additional details..."
                />
              </div>

              <div className="md:col-span-2">
                <label className="block text-sm font-medium text-gray-700 mb-2">Photo (optional)</label>
                <div
                  onClick={() => fileInputRef.current?.click()}
                  className="border-2 border-dashed border-gray-300 rounded-xl p-6 text-center cursor-pointer hover:border-primary-400 hover:bg-primary-50/30 transition-all"
                >
                  {imagePreview ? (
                    <div className="relative">
                      <img src={imagePreview} alt="Preview" className="max-h-48 mx-auto rounded-lg" />
                      <button
                        type="button"
                        onClick={(e) => { e.stopPropagation(); setImagePreview(null); setImageFile(null); }}
                        className="absolute top-2 right-2 p-1 bg-red-500 text-white rounded-full hover:bg-red-600"
                      >
                        <X className="w-4 h-4" />
                      </button>
                    </div>
                  ) : (
                    <div className="flex flex-col items-center gap-2 text-gray-400">
                      <Camera className="w-8 h-8" />
                      <p className="text-sm">Click to upload or drag and drop</p>
                      <p className="text-xs">PNG, JPG up to 10MB</p>
                    </div>
                  )}
                  <input
                    ref={fileInputRef}
                    type="file"
                    accept="image/*"
                    onChange={handleImageSelect}
                    className="hidden"
                  />
                </div>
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
                    'Save Entry'
                  )}
                </button>
              </div>
            </form>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Filters */}
      <div className="flex flex-col sm:flex-row gap-4">
        <div className="flex-1">
          <div className="relative">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-400" />
            <input
              type="text"
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              className="input-field pl-10"
              placeholder="Search waste entries..."
            />
          </div>
        </div>
        <div className="flex gap-2 overflow-x-auto pb-2">
          {categories.map((cat) => (
            <button
              key={cat}
              onClick={() => setSelectedCategory(cat)}
              className={`px-4 py-2 rounded-xl text-sm font-medium whitespace-nowrap transition-all ${
                selectedCategory === cat
                  ? 'bg-primary-500 text-white'
                  : 'bg-white text-gray-600 hover:bg-gray-50 border border-gray-200'
              }`}
            >
              {cat.charAt(0).toUpperCase() + cat.slice(1)}
            </button>
          ))}
        </div>
      </div>

      {/* Waste Entries List */}
      <div className="space-y-4">
        {filteredEntries.length > 0 ? (
          filteredEntries.map((entry, index) => {
            const Icon = categoryIcons[entry.category] || Trash2;
            const colorClass = categoryColors[entry.category] || categoryColors.general;

            return (
              <motion.div
                key={entry.id}
                initial={{ opacity: 0, y: 20 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: index * 0.05 }}
                className="glass-card p-4 hover:shadow-xl transition-all duration-300"
              >
                <div className="flex items-center gap-4">
                  <div className={`p-3 rounded-xl bg-gradient-to-br ${colorClass}`}>
                    <Icon className="w-6 h-6 text-white" />
                  </div>
                  <div className="flex-1 min-w-0">
                    <h3 className="font-semibold text-gray-800 truncate">{entry.name}</h3>
                    <div className="flex flex-wrap gap-2 mt-1">
                      <span className="badge badge-info capitalize">{entry.category}</span>
                      <span className="badge badge-success capitalize">
                        {entry.disposalMethod?.replace('_', ' ')}
                      </span>
                    </div>
                  </div>
                  <div className="text-right">
                    <p className="text-lg font-bold text-gray-900">{entry.weightKg} kg</p>
                    {entry.location && (
                      <p className="text-xs text-gray-500">{entry.location}</p>
                    )}
                  </div>
                  <button
                    onClick={() => handleDelete(entry.id)}
                    className="p-2 text-gray-400 hover:text-red-500 hover:bg-red-50 rounded-lg transition-all"
                  >
                    <Trash2 className="w-5 h-5" />
                  </button>
                </div>
              </motion.div>
            );
          })
        ) : (
          <div className="text-center py-12">
            <Trash2 className="w-16 h-16 text-gray-300 mx-auto mb-4" />
            <p className="text-gray-500">No waste entries found</p>
            <button
              onClick={() => setShowForm(true)}
              className="mt-4 btn-primary"
            >
              Add your first entry
            </button>
          </div>
        )}
      </div>
    </div>
  );
}

export default WasteLog;
