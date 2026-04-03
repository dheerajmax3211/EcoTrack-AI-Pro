# EcoTrack AI Pro - Enterprise Architecture

## System Overview

EcoTrack AI Pro is an enterprise-grade, AI-powered Smart Waste Management & Sustainability Platform built for scale, security, and performance.

## Technology Stack

### Backend
- **Framework:** Spring Boot 3.2.x
- **Security:** Spring Security 6.x, JWT, BCrypt
- **Database Access:** JOOQ 3.19 (type-safe SQL)
- **AI:** Spring AI with RAG (Retrieval Augmented Generation)
- **Caching:** Redis with Spring Cache
- **Real-time:** WebSocket (STOMP)
- **Rate Limiting:** Bucket4j
- **API Versioning:** Custom header-based versioning
- **Documentation:** SpringDoc OpenAPI 3
- **Monitoring:** Spring Actuator, Micrometer, OpenTelemetry

### Frontend
- **Framework:** React 18 + TypeScript + Vite
- **State Management:** Zustand + React Query
- **UI:** TailwindCSS + Framer Motion + Three.js
- **Real-time:** WebSocket client
- **Charts:** Recharts + React Three Fiber
- **Forms:** React Hook Form + Zod validation
- **Notifications:** Sonner toast

### Database
- **Primary:** PostgreSQL 16 with advanced schema
- **Cache:** Redis 7
- **Schema:** 15+ tables with audit logging, soft deletes, multi-tenancy

## Security Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                    API Gateway Layer                        │
│  ┌─────────────┐  ┌──────────────┐  ┌──────────────────┐   │
│  │ Rate Limiter│  │ CORS Filter  │  │ Request Logger   │   │
│  └─────────────┘  └──────────────┘  └──────────────────┘   │
└─────────────────────────────────────────────────────────────┘
                              │
┌─────────────────────────────────────────────────────────────┐
│                   Security Layer                            │
│  ┌─────────────┐  ┌──────────────┐  ┌──────────────────┐   │
│  │ JWT Filter  │  │ Auth Filter  │  │ Role Checker     │   │
│  └─────────────┘  └──────────────┘  └──────────────────┘   │
└─────────────────────────────────────────────────────────────┘
                              │
┌─────────────────────────────────────────────────────────────┐
│                   Controller Layer                          │
│  ┌─────────────┐  ┌──────────────┐  ┌──────────────────┐   │
│  │ Auth API    │  │ Waste API    │  │ Analytics API    │   │
│  └─────────────┘  └──────────────┘  └──────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

## Database Schema (15+ Tables)

### Core Tables
1. `users` - User accounts with roles
2. `roles` - Role definitions
3. `user_roles` - User-role mapping
4. `refresh_tokens` - JWT refresh tokens
5. `api_keys` - API key management

### Waste Management
6. `waste_entries` - Waste tracking
7. `waste_categories` - Category definitions
8. `waste_images` - Image storage
9. `disposal_methods` - Disposal options

### Goals & Analytics
10. `recycling_goals` - Goal definitions
11. `goal_progress` - Progress tracking
12. `environmental_impacts` - Impact metrics
13. `analytics_events` - Event tracking

### AI & Insights
14. `ai_insights` - AI recommendations
15. `ai_conversations` - Chat history
16. `ai_embeddings` - Vector embeddings

### System
17. `audit_logs` - Audit trail
18. `notifications` - User notifications
19. `system_settings` - App configuration

## API Endpoints (50+)

### Authentication (/api/v1/auth)
- POST /auth/register - User registration
- POST /auth/login - User login
- POST /auth/refresh - Refresh token
- POST /auth/logout - User logout
- POST /auth/forgot-password - Password reset
- POST /auth/reset-password - Reset password
- GET /auth/me - Get current user
- PUT /auth/change-password - Change password

### Users (/api/v1/users)
- GET /users - List users (admin)
- GET /users/{id} - Get user
- PUT /users/{id} - Update user
- DELETE /users/{id} - Delete user (soft)
- GET /users/{id}/stats - User statistics

### Waste (/api/v1/waste)
- POST /waste - Create entry
- GET /waste - List entries (paginated)
- GET /waste/{id} - Get entry
- PUT /waste/{id} - Update entry
- DELETE /waste/{id} - Delete entry
- POST /waste/{id}/image - Upload image
- GET /waste/export - Export CSV
- GET /waste/stats - Get statistics

### Goals (/api/v1/goals)
- POST /goals - Create goal
- GET /goals - List goals
- GET /goals/{id} - Get goal
- PUT /goals/{id} - Update goal
- POST /goals/{id}/progress - Add progress
- GET /goals/{id}/analytics - Goal analytics

### Analytics (/api/v1/analytics)
- GET /analytics/dashboard - Dashboard data
- GET /analytics/trends - Trend analysis
- GET /analytics/impact - Impact report
- GET /analytics/predictions - AI predictions
- GET /analytics/export - Export report

### AI (/api/v1/ai)
- POST /ai/categorize - Categorize waste
- POST /ai/analyze - Analyze patterns
- POST /ai/chat - AI chatbot
- POST /ai/predict - Predict trends
- GET /ai/insights - Get insights
- POST /ai/feedback - Submit feedback

### Notifications (/api/v1/notifications)
- GET /notifications - List notifications
- PUT /notifications/{id}/read - Mark read
- DELETE /notifications/{id} - Delete

### WebSocket (/ws)
- /ws/notifications - Real-time notifications
- /ws/dashboard - Real-time dashboard updates

## Project Structure

```
ecotrack-ai-pro/
├── backend/
│   ├── pom.xml
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/ecotrack/
│   │   │   │   ├── EcoTrackApplication.java
│   │   │   │   ├── config/
│   │   │   │   │   ├── SecurityConfig.java
│   │   │   │   │   ├── JwtConfig.java
│   │   │   │   │   ├── RedisConfig.java
│   │   │   │   │   ├── WebSocketConfig.java
│   │   │   │   │   ├── OpenApiConfig.java
│   │   │   │   │   └── RateLimitConfig.java
│   │   │   │   ├── security/
│   │   │   │   │   ├── JwtTokenProvider.java
│   │   │   │   │   ├── JwtAuthenticationFilter.java
│   │   │   │   │   ├── CustomUserDetailsService.java
│   │   │   │   │   └── RoleChecker.java
│   │   │   │   ├── controller/
│   │   │   │   │   ├── AuthController.java
│   │   │   │   │   ├── UserController.java
│   │   │   │   │   ├── WasteController.java
│   │   │   │   │   ├── GoalController.java
│   │   │   │   │   ├── AnalyticsController.java
│   │   │   │   │   ├── AIController.java
│   │   │   │   │   └── NotificationController.java
│   │   │   │   ├── service/
│   │   │   │   │   ├── AuthService.java
│   │   │   │   │   ├── UserService.java
│   │   │   │   │   ├── WasteService.java
│   │   │   │   │   ├── GoalService.java
│   │   │   │   │   ├── AnalyticsService.java
│   │   │   │   │   ├── AIService.java
│   │   │   │   │   └── NotificationService.java
│   │   │   │   ├── repository/
│   │   │   │   │   └── jooq/
│   │   │   │   │       ├── Tables.java
│   │   │   │   │       ├── UserRepository.java
│   │   │   │   │       ├── WasteRepository.java
│   │   │   │   │       └── ...
│   │   │   │   ├── model/
│   │   │   │   │   ├── dto/
│   │   │   │   │   ├── entity/
│   │   │   │   │   └── enums/
│   │   │   │   ├── exception/
│   │   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   │   ├── BusinessException.java
│   │   │   │   │   └── ErrorCode.java
│   │   │   │   └── util/
│   │   │   │       ├── ResponseUtil.java
│   │   │   │       └── DateUtil.java
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       ├── application-dev.yml
│   │   │       ├── application-prod.yml
│   │   │       └── db/
│   │   │           ├── migration/
│   │   │           └── seed.sql
│   │   └── test/
│   └── target/
├── frontend/
│   ├── package.json
│   ├── tsconfig.json
│   ├── vite.config.ts
│   ├── tailwind.config.ts
│   ├── src/
│   │   ├── main.tsx
│   │   ├── App.tsx
│   │   ├── index.css
│   │   ├── components/
│   │   │   ├── layout/
│   │   │   ├── ui/
│   │   │   ├── charts/
│   │   │   └── forms/
│   │   ├── pages/
│   │   │   ├── auth/
│   │   │   ├── dashboard/
│   │   │   ├── waste/
│   │   │   ├── goals/
│   │   │   ├── analytics/
│   │   │   └── ai/
│   │   ├── hooks/
│   │   ├── stores/
│   │   ├── services/
│   │   ├── utils/
│   │   └── types/
│   └── public/
├── docker/
│   ├── docker-compose.yml
│   ├── Dockerfile.backend
│   └── Dockerfile.frontend
├── k8s/
│   ├── deployment.yaml
│   ├── service.yaml
│   └── ingress.yaml
├── credentials.txt
└── README.md
```

## Security Features

1. **JWT Authentication**
   - Access tokens (15 min expiry)
   - Refresh tokens (7 day expiry)
   - Token blacklisting on logout
   - Secure cookie storage

2. **Role-Based Access Control**
   - ADMIN: Full access
   - MANAGER: Waste + Goals management
   - USER: Personal waste tracking

3. **Rate Limiting**
   - 100 requests/minute for authenticated users
   - 20 requests/minute for unauthenticated
   - 5 requests/minute for AI endpoints

4. **Input Validation**
   - Request body validation
   - SQL injection prevention (JOOQ)
   - XSS protection
   - File upload validation

## Performance Features

1. **Redis Caching**
   - Dashboard data (5 min TTL)
   - User statistics (10 min TTL)
   - Category lists (1 hour TTL)

2. **Database Optimization**
   - Indexes on frequently queried columns
   - Materialized views for analytics
   - Partitioned tables for large datasets
   - Connection pooling (HikariCP)

3. **API Optimization**
   - Pagination on all list endpoints
   - Field selection for partial responses
   - ETag support for caching
   - Compression (gzip)

## Monitoring & Observability

1. **Metrics**
   - Request latency
   - Error rates
   - Cache hit/miss ratios
   - Database query times

2. **Logging**
   - Structured JSON logs
   - Correlation IDs
   - Request/Response logging
   - Audit trail

3. **Health Checks**
   - Database connectivity
   - Redis connectivity
   - Disk space
   - Memory usage
