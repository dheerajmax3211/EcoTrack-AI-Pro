import { http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'

const mockUser = {
  id: 'test-user-id',
  username: 'testuser',
  email: 'test@example.com',
  firstName: 'Test',
  lastName: 'User',
}

const mockWasteEntries = [
  {
    id: '1',
    name: 'Plastic bottles',
    category: 'plastic',
    weightKg: 2.5,
    disposalMethod: 'recycle',
    createdAt: '2024-01-15T10:00:00Z',
  },
]

const mockGoals = [
  {
    id: '1',
    goalName: 'Recycle 100kg plastic',
    targetKg: 100,
    currentKg: 45,
    isActive: true,
    isCompleted: false,
  },
]

export const handlers = [
  http.get('/api/v1/auth/me', () => HttpResponse.json(mockUser)),
  http.post('/api/v1/auth/login', () =>
    HttpResponse.json({
      accessToken: 'mock-token',
      refreshToken: 'mock-refresh',
      user: mockUser,
    })
  ),
  http.get('/api/v1/waste', () => HttpResponse.json(mockWasteEntries)),
  http.get('/api/v1/goals', () => HttpResponse.json(mockGoals)),
  http.get('/api/v1/dashboard', () =>
    HttpResponse.json({
      wasteSummary: { totalWeightKg: 150, recycledKg: 100, compostedKg: 30, landfillKg: 20 },
      impactSummary: { co2SavedKg: 50, energySavedKwh: 120, treesEquivalent: 5, waterSavedLiters: 500 },
      activeGoals: mockGoals,
      wasteByCategory: { plastic: 45, organic: 30, paper: 25 },
      recentInsights: [],
    })
  ),
  http.get('/api/v1/ai/insights', () => HttpResponse.json([])),
  http.post('/api/v1/ai/analyze', () =>
    HttpResponse.json([
      {
        id: '1',
        insightType: 'trend',
        title: 'Recycling Up 20%',
        recommendation: 'Keep up the great work!',
        priority: 'LOW',
        category: 'plastic',
      },
    ])
  ),
  http.post('/api/v1/waste', () => HttpResponse.json({ id: 'new-id', status: 'created' })),
  http.post('/api/v1/goals', () => HttpResponse.json({ id: 'new-goal', status: 'created' })),
]

export const server = setupServer(...handlers)
