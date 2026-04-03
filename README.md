# EcoTrack AI Pro

> Enterprise AI-Powered Smart Waste Management Platform

## Purpose

EcoTrack AI Pro helps individuals and organizations track, categorize, and optimize their waste disposal habits. By combining AI-powered waste identification, goal-based recycling targets, environmental impact metrics, and gamification, it turns waste management into an engaging, data-driven experience. Users log waste entries, receive AI recommendations for proper disposal, set recycling goals, and visualize their environmental impact through real-time dashboards and a 3D EcoTree that grows as their habits improve.

---

## Business Logic & Calculations

### Health Score (EcoTree)

The EcoTree's health score (0-100) determines the 3D tree's size and vibrancy:

```
totalDiverted = recycledKg + compostedKg
diversionRate = (totalDiverted / totalWeightKg) * 100   // if totalWeightKg > 0, else 0
engagementBonus = min(20, totalEntries * 2)
wasteScore = min(100, diversionRate + engagementBonus)
```

A user who diverts 100% of their waste gets a score of 100 + engagement bonus (capped at 100). The engagement bonus rewards consistent logging (2 points per entry, max 20).

### Recycling / Diversion Rate

```
recyclingRatio = totalDiverted / totalWeightKg   // if totalWeightKg > 0, else 0
```

This is the fraction of waste diverted from landfill (recycled OR composted). Drives the EcoTree canopy color:
- > 70%: Emerald green
- > 40%: Lime green
- > 20%: Yellow
- <= 20%: Amber/brown

### CO2 Savings

Calculated per waste entry based on category and weight, stored in `environmental_impacts.co2_saved_kg`. Uses emission factors for each waste type comparing recycling vs landfill disposal.

### Energy Savings

`environmental_impacts.energy_saved_kwh` - Energy saved by recycling materials instead of producing from raw resources. For example, recycling aluminum saves ~95% of the energy needed to produce new aluminum.

### Water Savings

`environmental_impacts.water_saved_liters` - Water conserved through recycling and composting vs. virgin material production.

### Trees Equivalent

`environmental_impacts.trees_equivalent` - Number of trees whose CO2 absorption would equal the user's CO2 savings. Calculated as: `co2_saved_kg / avg_tree_co2_absorption_per_year`.

### XP System & Leveling

XP is awarded automatically when waste is logged, based on category difficulty:

| Category | XP per kg |
|---|---|
| Electronics | 50 |
| Metal | 20 |
| Plastic | 15 |
| Glass | 12 |
| Paper | 10 |
| Organic | 5 |
| General | 3 |

Additional bonuses:
- **Goal completion:** +100 XP

Level calculation:
```
level = (totalXp / 500) + 1
```

Every 500 XP advances one level. A `LevelUpEvent` is published when the user crosses a level threshold.

### Goal Progress Auto-Update

When a waste entry is created, a `WasteLoggedEvent` is published. The `GoalProgressListener` processes it asynchronously:

1. Finds all active, incomplete goals for the user
2. For each goal that matches the waste entry's category (or has no category filter), adds the entry's weight to `current_kg`
3. If `current_kg >= target_kg`, marks the goal as completed and publishes a `GoalCompletedEvent`
4. This triggers XP awards, notifications, and WebSocket pushes

### Landfill Diversion

```
landfillDivertedKg = recycledKg + compostedKg
```

Total weight of waste kept out of landfills through recycling and composting.

---

## Tech Stack

### Frontend
- React 18 + TypeScript
- Vite 5 (build tool)
- React Router 6 (routing)
- Axios (HTTP client)
- TanStack React Query 5 (server state)
- Zustand 5 (client state)
- Framer Motion 11 (animations)
- Three.js + React Three Fiber + Drei (3D)
- Recharts 2 (charts)
- Tailwind CSS 3 (styling)
- Zod 3 (validation)
- Lucide React (icons)
- STOMP.js + SockJS (WebSocket)

### Backend
- Spring Boot 3.2.4 (Java 17)
- Spring Security (JWT authentication)
- Spring WebSocket (real-time notifications)
- Spring Quartz (job scheduling)
- JOOQ 3.19.7 (type-safe SQL)
- PostgreSQL 14+ (database)
- Redis (caching/sessions)
- Bucket4j (rate limiting)
- Resilience4j (circuit breaker)
- MapStruct (DTO mapping)
- SpringDoc OpenAPI (Swagger docs)

### AI
- OpenRouter API (unified LLM gateway)
- Model: `openai/gpt-4o-mini` (configurable)
- Vision model for image-based waste scanning
- Text model for categorization and insight generation

### Infrastructure
- Docker Compose (PostgreSQL, Redis)
- HikariCP (connection pooling)
- Quartz JDBC (persistent job store)

---

## AI Features

### AI Vision Scanner

**Endpoint:** `POST /api/v1/ai/scan`

Users upload a photo of a waste item (base64-encoded). The backend sends the image to OpenRouter's vision-capable model, which identifies the item, categorizes it, and returns disposal recommendations.

**How it works:**
1. Frontend captures/selects an image and converts to base64
2. Sends `POST /api/v1/ai/scan` with `{ imageBase64, mimeType }`
3. Backend calls OpenRouter API with the image as a vision prompt
4. AI response is parsed into structured `AiScanResult` (category, confidence, item name, disposal method, tips)

### AI Insights Generation

**Endpoint:** `POST /api/v1/ai/analyze`

Analyzes the user's waste history and generates personalized recommendations.

**How it works:**
1. Backend aggregates the user's waste data (categories, volumes, trends, goal progress)
2. Sends a structured prompt to OpenRouter asking for insights
3. AI returns prioritized recommendations (HIGH/MEDIUM/LOW) with titles, descriptions, and actionable tips
4. Insights are stored in `ai_insights` table and returned to the frontend

### AI Waste Categorization

**Endpoint:** `POST /api/v1/ai/categorize`

Real-time text-based categorization as users type waste item names.

**How it works:**
1. User types an item name in the Waste Log form
2. After 500ms debounce, frontend calls `POST /api/v1/ai/categorize` with `{ itemName }`
3. AI analyzes the item name and returns the best category, disposal method, confidence score, and recycling tips
4. Frontend auto-fills the category and disposal method fields if the user hasn't manually selected one

### Model Configuration

All AI calls go through OpenRouter's OpenAI-compatible API:
- **Base URL:** `https://openrouter.ai/api/v1`
- **Default model:** `openai/gpt-4o-mini`
- **Configurable via:** `AI_MODEL` environment variable
- **Rate limited:** 5 requests per minute per user

---

## Getting Started

### Quick Start (Docker Compose)

```bash
# Start PostgreSQL and Redis
docker-compose up -d

# Run the schema
docker exec -i ecotrack-db psql -U postgres -d ecotrack_db < backend/src/main/resources/db/schema.sql
```

### Backend

```bash
cd backend

# Set environment variables
export OPENROUTER_API_KEY=your-key-here

# Generate JOOQ sources and run
mvn spring-boot:run
```

Backend runs on `http://localhost:8085`

### Frontend

```bash
cd frontend
npm install
npm run dev
```

Frontend runs on `http://localhost:3015`

### Default Login

- **Username:** `admin`
- **Password:** `admin123`

### API Documentation

Once the backend is running:
- **Swagger UI:** `http://localhost:8085/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8085/api-docs`

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────┐
│                        Frontend (React)                      │
│  ┌──────────┐ ┌──────────┐ ┌────────┐ ┌──────────────────┐  │
│  │Dashboard │ │ WasteLog │ │ Goals  │ │ AI Insights      │  │
│  │+ EcoTree │ │+AI Cat   │ │        │ │+ Vision Scanner  │  │
│  │3D (R3F)  │ │          │ │        │ │                  │  │
│  └────┬─────┘ └────┬─────┘ └───┬────┘ └────────┬─────────┘  │
│       │             │          │                │            │
│       └─────────────┴──────────┴────────────────┘            │
│                         │ HTTP/REST + WebSocket               │
└─────────────────────────┼────────────────────────────────────┘
                          │
┌─────────────────────────┼────────────────────────────────────┐
│                    Backend (Spring Boot)                      │
│                          │                                    │
│  ┌───────────────────────┼───────────────────────────────┐   │
│  │              Controllers (REST API)                    │   │
│  │  Auth | Waste | Goals | Dashboard | AI | Analytics    │   │
│  │  Notifications | Users | Gamification | AI Vision     │   │
│  └───────────────────────┼───────────────────────────────┘   │
│                          │                                    │
│  ┌───────────────────────┼───────────────────────────────┐   │
│  │              Services (Business Logic)                 │   │
│  │  WasteService | GoalService | AIService                │   │
│  │  DashboardService | GamificationService                │   │
│  │  OpenRouterVisionService | AnalyticsService            │   │
│  └───────────────────────┼───────────────────────────────┘   │
│                          │                                    │
│  ┌───────────────────────┼───────────────────────────────┐   │
│  │          Event-Driven Async Layer                      │   │
│  │                                                        │   │
│  │  WasteLoggedEvent ──► GoalProgressListener             │   │
│  │                     ──► GamificationListener (XP)      │   │
│  │                     ──► NotificationListener            │   │
│  │                     ──► WebSocketNotificationListener  │   │
│  │                                                        │   │
│  │  GoalCompletedEvent ─► GamificationListener (+100 XP)  │   │
│  │                     ──► NotificationListener            │   │
│  │                     ──► WebSocketNotificationListener  │   │
│  │                                                        │   │
│  │  LevelUpEvent ──────► NotificationListener             │   │
│  │                     ──► WebSocketNotificationListener  │   │
│  └───────────────────────┼───────────────────────────────┘   │
│                          │                                    │
│  ┌───────────────────────┼───────────────────────────────┐   │
│  │              Data Layer (JOOQ + PostgreSQL)            │   │
│  │  19 tables + materialized view + triggers              │   │
│  └───────────────────────────────────────────────────────┘   │
│                                                              │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────┐   │
│  │   Redis      │  │   Quartz     │  │   WebSocket      │   │
│  │  (Cache)     │  │  (Scheduler) │  │   (STOMP)        │   │
│  └──────────────┘  └──────────────┘  └──────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

### Key Design Decisions

1. **Event-driven side effects** - Waste logging triggers goal updates, XP awards, notifications, and WebSocket pushes asynchronously after the database transaction commits. This keeps the main request fast and decoupled.

2. **JOOQ over JPA** - Type-safe SQL with full control over queries, better performance for complex aggregations, and no ORM overhead.

3. **Soft deletes** - Waste entries use `deleted_at` instead of hard deletion, enabling audit trails and data recovery.

4. **Rate limiting** - Three tiers (authenticated, unauthenticated, AI) protect against abuse, especially for costly AI API calls.

5. **3D EcoTree** - The tree's scale and color are direct visualizations of user behavior, creating an emotional connection to recycling habits.
#   E c o T r a c k - A I - P r o  
 