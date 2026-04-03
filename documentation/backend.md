# EcoTrack AI Pro - Backend Documentation

## Table of Contents
- [Tech Stack](#tech-stack)
- [Project Setup](#project-setup)
- [Database Schema](#database-schema)
- [Architecture](#architecture)
- [API Endpoints](#api-endpoints)
  - [Auth Controller](#auth-controller)
  - [Waste Controller](#waste-controller)
  - [Goals Controller](#goals-controller)
  - [Dashboard Controller](#dashboard-controller)
  - [AI Controller](#ai-controller)
  - [AI Vision Controller](#ai-vision-controller)
  - [Notification Controller](#notification-controller)
  - [User Controller](#user-controller)
  - [Gamification Controller](#gamification-controller)
  - [Analytics Controller](#analytics-controller)

---

## Tech Stack

| Dependency | Version | Purpose |
|---|---|---|
| Spring Boot | 3.2.4 | Core framework |
| Spring Security | (via Boot) | Authentication & authorization |
| Spring WebSocket | (via Boot) | Real-time notifications |
| Spring Data Redis | (via Boot) | Redis caching/sessions |
| Spring Mail | (via Boot) | Email notifications |
| Spring Quartz | (via Boot) | Job scheduling |
| Spring Actuator | (via Boot) | Health & metrics endpoints |
| JOOQ | 3.19.7 | Type-safe SQL queries |
| PostgreSQL Driver | (via Boot) | Database driver |
| JJWT | 0.12.5 | JWT token generation/validation |
| Bucket4j | 8.7.0 | Rate limiting |
| MapStruct | 1.5.5.Final | DTO mapping |
| Lombok | (via Boot) | Boilerplate reduction |
| SpringDoc OpenAPI | 2.4.0 | Swagger/OpenAPI docs |
| Jackson (databind, jsr310, hibernate6) | (via Boot) | JSON serialization |
| Resilience4j | 2.2.0 | Circuit breaker pattern |
| Apache Commons Lang3 | (via Boot) | Utility functions |
| Commons IO | 2.15.1 | File I/O utilities |
| JaCoCo | 0.8.11 | Code coverage |
| Testcontainers | (via Boot) | Integration testing |

**Java Version:** 17

---

## Project Setup

### Prerequisites
- Java 17+
- Maven 3.8+
- PostgreSQL 14+
- Redis 6+

### Steps

1. **Clone and navigate**
   ```bash
   cd backend
   ```

2. **Create the database**
   ```sql
   CREATE DATABASE ecotrack_db;
   ```

3. **Run the schema**
   ```bash
   psql -U postgres -d ecotrack_db -f src/main/resources/db/schema.sql
   ```

4. **Configure environment**
   Set these environment variables or edit `application.yml`:
   ```
   DB_HOST=localhost
   DB_PORT=5432
   DB_USERNAME=postgres
   DB_PASSWORD=password
   OPENROUTER_API_KEY=your-key
   ```

5. **Generate JOOQ sources**
   ```bash
   mvn generate-sources
   ```

6. **Build and run**
   ```bash
   mvn spring-boot:run
   ```

7. **Access the API**
   - API: `http://localhost:8085`
   - Swagger UI: `http://localhost:8085/swagger-ui.html`
   - API Docs: `http://localhost:8085/api-docs`
   - Actuator: `http://localhost:8085/actuator/health`

### Default Credentials
- Username: `admin` / Password: `admin123`
- Email: `admin@ecotrack.com`

---

## Database Schema

All tables live in the `waste_tracker` schema.

### 1. `users`
| Column | Type | Constraints |
|---|---|---|
| id | UUID | PK, default gen_random_uuid() |
| email | VARCHAR(255) | UNIQUE, NOT NULL |
| username | VARCHAR(100) | UNIQUE, NOT NULL |
| password_hash | VARCHAR(255) | NOT NULL |
| first_name | VARCHAR(100) | |
| last_name | VARCHAR(100) | |
| avatar_url | VARCHAR(500) | |
| is_active | BOOLEAN | DEFAULT true |
| is_email_verified | BOOLEAN | DEFAULT false |
| email_verification_token | VARCHAR(255) | |
| password_reset_token | VARCHAR(255) | |
| password_reset_expires | TIMESTAMP | |
| last_login_at | TIMESTAMP | |
| failed_login_attempts | INTEGER | DEFAULT 0 |
| locked_until | TIMESTAMP | |
| xp | INTEGER | |
| level | INTEGER | |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| updated_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| deleted_at | TIMESTAMP | Soft delete |

### 2. `roles`
| Column | Type | Constraints |
|---|---|---|
| id | SERIAL | PK |
| name | VARCHAR(50) | UNIQUE, NOT NULL |
| description | TEXT | |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

### 3. `user_roles` (join table)
| Column | Type | Constraints |
|---|---|---|
| user_id | UUID | FK -> users(id), PK |
| role_id | INTEGER | FK -> roles(id), PK |
| granted_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| granted_by | UUID | FK -> users(id) |

### 4. `refresh_tokens`
| Column | Type | Constraints |
|---|---|---|
| id | UUID | PK |
| user_id | UUID | FK -> users(id) ON DELETE CASCADE |
| token | VARCHAR(500) | UNIQUE, NOT NULL |
| expires_at | TIMESTAMP | NOT NULL |
| is_revoked | BOOLEAN | DEFAULT false |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| device_info | JSONB | |

### 5. `api_keys`
| Column | Type | Constraints |
|---|---|---|
| id | UUID | PK |
| user_id | UUID | FK -> users(id) ON DELETE CASCADE |
| name | VARCHAR(100) | NOT NULL |
| key_hash | VARCHAR(255) | UNIQUE, NOT NULL |
| prefix | VARCHAR(20) | NOT NULL |
| permissions | JSONB | DEFAULT '[]' |
| expires_at | TIMESTAMP | |
| last_used_at | TIMESTAMP | |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| revoked_at | TIMESTAMP | |

### 6. `waste_categories`
| Column | Type | Constraints |
|---|---|---|
| id | SERIAL | PK |
| name | VARCHAR(100) | UNIQUE, NOT NULL |
| description | TEXT | |
| icon | VARCHAR(50) | |
| color | VARCHAR(20) | |
| disposal_methods | JSONB | DEFAULT '[]' |
| recycling_tips | JSONB | DEFAULT '[]' |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

Seed data includes: organic, plastic, paper, glass, metal, electronics, general.

### 7. `waste_entries`
| Column | Type | Constraints |
|---|---|---|
| id | UUID | PK |
| user_id | UUID | FK -> users(id) ON DELETE SET NULL |
| category_id | INTEGER | FK -> waste_categories(id) |
| name | VARCHAR(255) | NOT NULL |
| description | TEXT | |
| weight_kg | DECIMAL(10,3) | NOT NULL |
| quantity | INTEGER | DEFAULT 1 |
| disposal_method | VARCHAR(50) | NOT NULL |
| location | VARCHAR(255) | |
| notes | TEXT | |
| image_urls | JSONB | DEFAULT '[]' |
| ai_confidence | DECIMAL(5,4) | |
| ai_suggested_category | VARCHAR(100) | |
| is_verified | BOOLEAN | DEFAULT false |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| updated_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| deleted_at | TIMESTAMP | Soft delete |

### 8. `waste_images`
| Column | Type | Constraints |
|---|---|---|
| id | UUID | PK |
| waste_entry_id | UUID | FK -> waste_entries(id) ON DELETE CASCADE |
| url | VARCHAR(500) | NOT NULL |
| thumbnail_url | VARCHAR(500) | |
| file_size | INTEGER | |
| mime_type | VARCHAR(100) | |
| is_primary | BOOLEAN | DEFAULT false |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

### 9. `recycling_goals`
| Column | Type | Constraints |
|---|---|---|
| id | UUID | PK |
| user_id | UUID | FK -> users(id) ON DELETE CASCADE |
| name | VARCHAR(255) | NOT NULL |
| description | TEXT | |
| category_id | INTEGER | FK -> waste_categories(id) |
| target_kg | DECIMAL(10,3) | NOT NULL, CHECK > 0 |
| current_kg | DECIMAL(10,3) | DEFAULT 0 |
| start_date | DATE | NOT NULL |
| end_date | DATE | NOT NULL, CHECK >= start_date |
| is_active | BOOLEAN | DEFAULT true |
| is_completed | BOOLEAN | DEFAULT false |
| completed_at | TIMESTAMP | |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| updated_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

### 10. `goal_progress`
| Column | Type | Constraints |
|---|---|---|
| id | UUID | PK |
| goal_id | UUID | FK -> recycling_goals(id) ON DELETE CASCADE |
| waste_entry_id | UUID | FK -> waste_entries(id) |
| amount_kg | DECIMAL(10,3) | NOT NULL |
| recorded_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| notes | TEXT | |

### 11. `environmental_impacts`
| Column | Type | Constraints |
|---|---|---|
| id | UUID | PK |
| waste_entry_id | UUID | FK -> waste_entries(id) ON DELETE SET NULL |
| user_id | UUID | FK -> users(id) |
| co2_saved_kg | DECIMAL(10,4) | DEFAULT 0 |
| energy_saved_kwh | DECIMAL(10,4) | DEFAULT 0 |
| trees_equivalent | DECIMAL(10,4) | DEFAULT 0 |
| water_saved_liters | DECIMAL(10,4) | DEFAULT 0 |
| landfill_diverted_kg | DECIMAL(10,4) | DEFAULT 0 |
| calculated_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

### 12. `ai_insights`
| Column | Type | Constraints |
|---|---|---|
| id | UUID | PK |
| user_id | UUID | FK -> users(id) |
| insight_type | VARCHAR(100) | NOT NULL |
| title | VARCHAR(255) | NOT NULL |
| recommendation | TEXT | NOT NULL |
| priority | VARCHAR(20) | DEFAULT 'MEDIUM' |
| category | VARCHAR(100) | |
| metadata | JSONB | DEFAULT '{}' |
| is_read | BOOLEAN | DEFAULT false |
| is_actioned | BOOLEAN | DEFAULT false |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| expires_at | TIMESTAMP | |

### 13. `ai_conversations`
| Column | Type | Constraints |
|---|---|---|
| id | UUID | PK |
| user_id | UUID | FK -> users(id) |
| session_id | VARCHAR(100) | NOT NULL |
| message | TEXT | NOT NULL |
| response | TEXT | |
| model_used | VARCHAR(100) | |
| tokens_used | INTEGER | |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

### 14. `ai_embeddings`
| Column | Type | Constraints |
|---|---|---|
| id | UUID | PK |
| waste_entry_id | UUID | FK -> waste_entries(id) ON DELETE CASCADE |
| embedding | vector(1536) | pgvector |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

### 15. `notifications`
| Column | Type | Constraints |
|---|---|---|
| id | UUID | PK |
| user_id | UUID | FK -> users(id) ON DELETE CASCADE |
| type | VARCHAR(50) | NOT NULL |
| title | VARCHAR(255) | NOT NULL |
| message | TEXT | NOT NULL |
| action_url | VARCHAR(500) | |
| is_read | BOOLEAN | DEFAULT false |
| read_at | TIMESTAMP | |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

### 16. `analytics_events`
| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| user_id | UUID | FK -> users(id) |
| event_type | VARCHAR(100) | NOT NULL |
| event_data | JSONB | |
| session_id | VARCHAR(100) | |
| ip_address | INET | |
| user_agent | TEXT | |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

### 17. `daily_stats`
| Column | Type | Constraints |
|---|---|---|
| date | DATE | PK |
| user_id | UUID | FK -> users(id) |
| total_entries | INTEGER | DEFAULT 0 |
| total_weight_kg | DECIMAL(10,3) | DEFAULT 0 |
| recycled_kg | DECIMAL(10,3) | DEFAULT 0 |
| composted_kg | DECIMAL(10,3) | DEFAULT 0 |
| landfill_kg | DECIMAL(10,3) | DEFAULT 0 |
| co2_saved_kg | DECIMAL(10,4) | DEFAULT 0 |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| updated_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

### 18. `audit_logs`
| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| user_id | UUID | FK -> users(id) |
| action | VARCHAR(100) | NOT NULL |
| entity_type | VARCHAR(100) | NOT NULL |
| entity_id | VARCHAR(100) | NOT NULL |
| old_values | JSONB | |
| new_values | JSONB | |
| ip_address | INET | |
| user_agent | TEXT | |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

### 19. `system_settings`
| Column | Type | Constraints |
|---|---|---|
| id | SERIAL | PK |
| key | VARCHAR(100) | UNIQUE, NOT NULL |
| value | JSONB | NOT NULL |
| description | TEXT | |
| updated_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| updated_by | UUID | FK -> users(id) |

### Materialized View: `mv_user_analytics`
Aggregates per-user: total_entries, total_weight_kg, total_co2_saved_kg, total_energy_saved_kwh, total_trees_equivalent, total_goals, completed_goals.

---

## Architecture

### Event-Driven Architecture

The backend uses Spring's `ApplicationEventPublisher` with `@TransactionalEventListener(phase = AFTER_COMMIT)` to decouple side effects from the main request flow. All listeners run asynchronously via a `ThreadPoolTaskExecutor`.

#### Events

| Event | Triggered When | Payload |
|---|---|---|
| `WasteLoggedEvent` | A waste entry is created | wasteLogId, userId, category, weightKg, disposalMethod |
| `GoalCompletedEvent` | A goal reaches its target | goalId, userId, goalName, category |
| `LevelUpEvent` | User XP crosses a level threshold | userId, newLevel, totalXp |

#### Async Listeners

| Listener | Events Consumed | Action |
|---|---|---|
| `GoalProgressListener` | `WasteLoggedEvent` | Auto-updates `recycling_goals.current_kg` for matching goals; publishes `GoalCompletedEvent` if target reached |
| `GamificationListener` | `WasteLoggedEvent`, `GoalCompletedEvent` | Awards XP based on category weight (organic=5/kg, plastic=15/kg, paper=10/kg, glass=12/kg, metal=20/kg, electronics=50/kg, general=3/kg); 100 XP bonus for goal completion; level = (totalXP / 500) + 1; publishes `LevelUpEvent` on level change |
| `NotificationListener` | `GoalCompletedEvent`, `LevelUpEvent` | Inserts a row into `notifications` table |
| `WebSocketNotificationListener` | `WasteLoggedEvent`, `GoalCompletedEvent`, `LevelUpEvent` | Pushes real-time messages via STOMP to `/user/{userId}/queue/*` |

#### AsyncConfig

```
Core Pool Size: 4
Max Pool Size: 8
Queue Capacity: 100
Thread Prefix: "ecotrack-async-"
```

#### Flow Diagram

```
WasteEntry Created
  -> WasteLoggedEvent published (after commit)
     -> GoalProgressListener: updates goal progress
        -> if goal complete -> GoalCompletedEvent
           -> GamificationListener: +100 XP
           -> NotificationListener: insert notification
           -> WebSocketListener: push /queue/goal-completed
     -> GamificationListener: award XP by category
        -> if level up -> LevelUpEvent
           -> NotificationListener: insert notification
           -> WebSocketListener: push /queue/level-up
     -> WebSocketListener: push /queue/waste-logged
```

---

## API Endpoints

Base URL: `http://localhost:8085`

### Auth Controller

**Base:** `/api/v1/auth`

#### POST `/api/v1/auth/login`
- **Purpose:** Authenticate user and receive JWT tokens
- **Auth:** No
- **Request Body:**
  ```json
  {
    "username": "admin",
    "password": "admin123"
  }
  ```
- **Response (200):**
  ```json
  {
    "accessToken": "eyJhbGci...",
    "refreshToken": "eyJhbGci...",
    "tokenType": "Bearer",
    "expiresIn": 900000
  }
  ```

#### POST `/api/v1/auth/register`
- **Purpose:** Create a new user account
- **Auth:** No
- **Request Body:**
  ```json
  {
    "username": "johndoe",
    "email": "john@example.com",
    "password": "SecurePass123!",
    "firstName": "John",
    "lastName": "Doe"
  }
  ```
- **Response (200):** Same as login (AuthResponse with tokens)

#### POST `/api/v1/auth/refresh`
- **Purpose:** Exchange a refresh token for a new access token
- **Auth:** No
- **Request Body:**
  ```json
  {
    "refreshToken": "eyJhbGci..."
  }
  ```
- **Response (200):** AuthResponse with new tokens

#### GET `/api/v1/auth/me`
- **Purpose:** Get the currently authenticated user's profile
- **Auth:** Yes (`isAuthenticated()`)
- **Response (200):**
  ```json
  {
    "id": "00000000-0000-0000-0000-000000000001",
    "username": "admin",
    "email": "admin@ecotrack.com",
    "firstName": "System",
    "lastName": "Administrator",
    "avatarUrl": null,
    "createdAt": "2026-01-01T00:00:00"
  }
  ```

---

### Waste Controller

**Base:** `/api/v1/waste`

#### GET `/api/v1/waste`
- **Purpose:** List waste entries with pagination and filtering
- **Auth:** Yes
- **Query Parameters:**
  | Param | Default | Description |
  |---|---|---|
  | page | 0 | Page number (0-based) |
  | size | 20 | Page size |
  | sortBy | created_at | Sort field (prefix with `-` for desc) |
  | category | (optional) | Filter by category |
  | disposalMethod | (optional) | Filter by disposal method |
  | dateFrom | (optional) | Filter from date (ISO 8601) |
  | dateTo | (optional) | Filter to date (ISO 8601) |
- **Response (200):**
  ```json
  {
    "content": [
      {
        "id": "uuid",
        "name": "Plastic bottles",
        "category": "plastic",
        "weightKg": 2.5,
        "disposalMethod": "recycle",
        "createdAt": "2026-04-01T10:00:00"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1
  }
  ```

#### GET `/api/v1/waste/{id}`
- **Purpose:** Get a single waste entry by ID
- **Auth:** Yes
- **Response (200):** WasteEntryDTO

#### POST `/api/v1/waste`
- **Purpose:** Create a new waste entry (triggers WasteLoggedEvent)
- **Auth:** Yes
- **Request Body:**
  ```json
  {
    "name": "Plastic bottles",
    "category": "plastic",
    "weightKg": 2.5,
    "disposalMethod": "recycle",
    "location": "Kitchen",
    "notes": "Rinsed and cleaned"
  }
  ```
- **Response (201):** Created WasteEntryDTO

#### PUT `/api/v1/waste/{id}`
- **Purpose:** Update an existing waste entry
- **Auth:** Yes
- **Request Body:** Same as POST
- **Response (200):** Updated WasteEntryDTO

#### DELETE `/api/v1/waste/{id}`
- **Purpose:** Soft delete a waste entry (sets `deleted_at`)
- **Auth:** Yes
- **Response (200):**
  ```json
  { "message": "Waste entry deleted successfully" }
  ```

#### GET `/api/v1/waste/category/{category}`
- **Purpose:** Filter waste entries by category name
- **Auth:** Yes
- **Response (200):** `List<WasteEntryDTO>`

#### GET `/api/v1/waste/stats/category`
- **Purpose:** Get waste statistics grouped by category
- **Auth:** Yes
- **Response (200):** WasteStatsDTO with per-category breakdowns

#### GET `/api/v1/waste/stats/total`
- **Purpose:** Get total waste statistics for the user
- **Auth:** Yes
- **Response (200):** WasteStatsDTO with totals

#### GET `/api/v1/waste/trends`
- **Purpose:** Get waste trend data over time
- **Auth:** Yes
- **Query Parameters:**
  | Param | Default | Description |
  |---|---|---|
  | period | daily | Aggregation: daily, weekly, monthly |
- **Response (200):** `Map<String, Object>` with trend data

#### POST `/api/v1/waste/upload-image`
- **Purpose:** Upload an image for a waste entry
- **Auth:** Yes
- **Content-Type:** `multipart/form-data`
- **Form Fields:**
  | Field | Required | Description |
  |---|---|---|
  | file | Yes | Image file (jpeg, png, gif, webp) |
  | wasteEntryId | No | Associated waste entry ID |
- **Response (201):**
  ```json
  {
    "message": "Image uploaded successfully",
    "fileName": "uuid_filename.jpg"
  }
  ```

---

### Goals Controller

**Base:** `/api/v1/goals`

#### GET `/api/v1/goals`
- **Purpose:** List user's recycling goals
- **Auth:** Yes
- **Query Parameters:**
  | Param | Required | Description |
  |---|---|---|
  | active | No | Filter active goals only |
- **Response (200):** `List<GoalDTO>`

#### GET `/api/v1/goals/{id}`
- **Purpose:** Get a single goal by ID
- **Auth:** Yes
- **Response (200):** GoalDTO

#### POST `/api/v1/goals`
- **Purpose:** Create a new recycling goal
- **Auth:** Yes
- **Request Body:**
  ```json
  {
    "goalName": "Recycle 50kg of plastic",
    "targetKg": 50.0,
    "startDate": "2026-04-01",
    "endDate": "2026-06-30"
  }
  ```
- **Response (201):** Created GoalDTO

#### PUT `/api/v1/goals/{id}`
- **Purpose:** Update an existing goal
- **Auth:** Yes
- **Request Body:** Same as POST
- **Response (200):** Updated GoalDTO

#### PATCH `/api/v1/goals/{id}/progress`
- **Purpose:** Manually add progress to a goal
- **Auth:** Yes
- **Request Body:**
  ```json
  {
    "additionalKg": 5.0
  }
  ```
- **Response (200):** Updated GoalDTO with new currentKg

#### DELETE `/api/v1/goals/{id}`
- **Purpose:** Delete a goal
- **Auth:** Yes
- **Response (200):**
  ```json
  { "message": "Goal deleted successfully" }
  ```

---

### Dashboard Controller

**Base:** `/api/v1/dashboard`

#### GET `/api/v1/dashboard`
- **Purpose:** Get full dashboard data (summary, impact, goals, categories, insights)
- **Auth:** Yes
- **Response (200):**
  ```json
  {
    "wasteSummary": {
      "totalWeightKg": 125.5,
      "recycledKg": 80.0,
      "compostedKg": 30.0,
      "landfillKg": 15.5,
      "totalEntries": 42,
      "co2SavedKg": 45.2
    },
    "impactSummary": {
      "co2SavedKg": 45.2,
      "energySavedKwh": 120.5,
      "treesEquivalent": 2.1,
      "waterSavedLiters": 5000,
      "landfillDivertedKg": 110.0
    },
    "activeGoals": [...],
    "wasteByCategory": { "plastic": 40.0, "organic": 30.0, ... },
    "recentInsights": [...]
  }
  ```

#### GET `/api/v1/dashboard/analytics`
- **Purpose:** Get analytics data for a specific period
- **Auth:** Yes
- **Query Parameters:**
  | Param | Default | Description |
  |---|---|---|
  | period | week | Period: week, month, year |
- **Response (200):** `Map<String, Object>` with analytics

#### GET `/api/v1/dashboard/impact`
- **Purpose:** Get environmental impact summary only
- **Auth:** Yes
- **Response (200):**
  ```json
  {
    "co2SavedKg": 45.2,
    "energySavedKwh": 120.5,
    "treesEquivalent": 2.1,
    "waterSavedLiters": 5000,
    "landfillDivertedKg": 110.0
  }
  ```

---

### AI Controller

**Base:** `/api/v1/ai`

#### POST `/api/v1/ai/categorize`
- **Purpose:** Categorize a waste item using AI (OpenRouter)
- **Auth:** Yes
- **Request Body:**
  ```json
  {
    "itemName": "Banana peels and apple cores"
  }
  ```
- **Response (200):**
  ```json
  {
    "category": "organic",
    "confidence": 0.95,
    "suggestedDisposalMethod": "compost",
    "tips": ["Start a home compost bin", "Use fruit scraps for garden mulch"]
  }
  ```

#### POST `/api/v1/ai/analyze`
- **Purpose:** Generate AI insights based on user's waste patterns
- **Auth:** Yes
- **Response (201):**
  ```json
  [
    {
      "id": "uuid",
      "title": "Increase Plastic Recycling",
      "recommendation": "Your plastic recycling rate is below average...",
      "priority": "HIGH",
      "insightType": "pattern_analysis",
      "category": "plastic",
      "tips": ["Tip 1", "Tip 2"]
    }
  ]
  ```

#### GET `/api/v1/ai/insights`
- **Purpose:** Get all AI-generated insights for the user
- **Auth:** Yes
- **Response (200):** `List<InsightDTO>`

#### GET `/api/v1/ai/insights/recent`
- **Purpose:** Get the most recent AI insights
- **Auth:** Yes
- **Query Parameters:**
  | Param | Default | Description |
  |---|---|---|
  | limit | 5 | Number of insights to return |
- **Response (200):** `List<InsightDTO>` (up to limit)

---

### AI Vision Controller

**Base:** `/api/v1/ai`

#### POST `/api/v1/ai/scan`
- **Purpose:** Scan a waste item via image for AI classification using OpenRouter vision model
- **Auth:** Yes
- **Request Body:**
  ```json
  {
    "imageBase64": "data:image/jpeg;base64,/9j/4AAQSkZJRg...",
    "mimeType": "image/jpeg"
  }
  ```
- **Response (200):**
  ```json
  {
    "category": "plastic",
    "confidence": 0.92,
    "itemName": "PET water bottle",
    "disposalMethod": "recycle",
    "tips": ["Rinse before recycling", "Remove cap if required locally"]
  }
  ```

---

### Notification Controller

**Base:** `/api/v1/notifications`

#### GET `/api/v1/notifications`
- **Purpose:** List user notifications with pagination
- **Auth:** Yes
- **Query Parameters:**
  | Param | Default | Description |
  |---|---|---|
  | page | 0 | Page number (0-based) |
  | size | 20 | Page size |
- **Response (200):** `PaginatedResponse<NotificationDTO>`

#### GET `/api/v1/notifications/unread-count`
- **Purpose:** Get count of unread notifications
- **Auth:** Yes
- **Response (200):**
  ```json
  { "count": 3 }
  ```

#### PATCH `/api/v1/notifications/{id}/read`
- **Purpose:** Mark a single notification as read
- **Auth:** Yes
- **Response (200):**
  ```json
  { "message": "Notification marked as read" }
  ```

#### PATCH `/api/v1/notifications/read-all`
- **Purpose:** Mark all user notifications as read
- **Auth:** Yes
- **Response (200):**
  ```json
  { "message": "All notifications marked as read" }
  ```

#### DELETE `/api/v1/notifications/{id}`
- **Purpose:** Delete a notification
- **Auth:** Yes
- **Response (200):**
  ```json
  { "message": "Notification deleted successfully" }
  ```

---

### User Controller

**Base:** `/api/v1/users`

#### GET `/api/v1/users/me`
- **Purpose:** Get current user's profile
- **Auth:** Yes
- **Response (200):** UserProfileDTO

#### PUT `/api/v1/users/me`
- **Purpose:** Update current user's profile
- **Auth:** Yes
- **Request Body:**
  ```json
  {
    "firstName": "John",
    "lastName": "Doe",
    "email": "john@example.com",
    "avatarUrl": "https://..."
  }
  ```
- **Response (200):** Updated UserProfileDTO

#### PUT `/api/v1/users/me/password`
- **Purpose:** Change current user's password
- **Auth:** Yes
- **Request Body:**
  ```json
  {
    "currentPassword": "oldPass123",
    "newPassword": "newSecurePass456!"
  }
  ```
- **Response (200):**
  ```json
  { "message": "Password changed successfully" }
  ```

#### GET `/api/v1/users/me/stats`
- **Purpose:** Get current user's statistics
- **Auth:** Yes
- **Response (200):**
  ```json
  {
    "username": "admin",
    "memberSince": "2026-01-01T00:00:00",
    "totalEntries": 42,
    "totalWeightKg": 125.5,
    "co2SavedKg": 45.2,
    "activeGoals": 3,
    "completedGoals": 7
  }
  ```

---

### Gamification Controller

**Base:** `/api/v1/gamification`

#### GET `/api/v1/gamification/achievements`
- **Purpose:** Get user achievements with progress and unlock status
- **Auth:** Yes
- **Response (200):** `List<AchievementDTO>`

#### GET `/api/v1/gamification/leaderboard`
- **Purpose:** Get leaderboard of top users by recycled kg
- **Auth:** Yes
- **Query Parameters:**
  | Param | Default | Description |
  |---|---|---|
  | period | all-time | Period: weekly, monthly, all-time |
- **Response (200):** `List<LeaderboardEntry>`

#### GET `/api/v1/gamification/streak`
- **Purpose:** Get current consecutive-day logging streak
- **Auth:** Yes
- **Response (200):**
  ```json
  {
    "streak": 7,
    "unit": "days"
  }
  ```

#### POST `/api/v1/gamification/challenges`
- **Purpose:** Create a new gamification challenge (Admin only)
- **Auth:** Yes (`hasRole('ADMIN')`)
- **Query Parameters:**
  | Param | Type | Description |
  |---|---|---|
  | name | String | Challenge name |
  | description | String | Challenge description |
  | type | String | Challenge type |
  | targetValue | BigDecimal | Target value |
  | reward | String | Reward description |
  | startDate | LocalDateTime | Start date (ISO) |
  | endDate | LocalDateTime | End date (ISO) |
- **Response (201):** Created ChallengeDTO

#### GET `/api/v1/gamification/challenges`
- **Purpose:** Get all active challenges with join status
- **Auth:** Yes
- **Response (200):** `List<ChallengeDTO>`

#### POST `/api/v1/gamification/challenges/{id}/join`
- **Purpose:** Join an active challenge
- **Auth:** Yes
- **Response (200):**
  ```json
  {
    "message": "Successfully joined challenge",
    "challengeId": "uuid"
  }
  ```

---

### Analytics Controller

**Base:** `/api/v1/analytics`

#### GET `/api/v1/analytics`
- **Purpose:** Get full analytics dashboard data
- **Auth:** Yes
- **Response (200):** AnalyticsDTO

#### GET `/api/v1/analytics/carbon-footprint`
- **Purpose:** Get detailed carbon footprint data
- **Auth:** Yes
- **Response (200):** AnalyticsDTO.CarbonFootprintDTO

#### GET `/api/v1/analytics/predictions`
- **Purpose:** Get waste generation predictions for future days
- **Auth:** Yes
- **Query Parameters:**
  | Param | Default | Description |
  |---|---|---|
  | days | 30 | Days to predict (30, 60, 90) |
- **Response (200):** AnalyticsDTO.PredictionDTO

#### GET `/api/v1/analytics/anomalies`
- **Purpose:** Get detected anomalies in waste patterns
- **Auth:** Yes
- **Response (200):** AnalyticsDTO.AnomalyDTO

#### GET `/api/v1/analytics/trends`
- **Purpose:** Get trend analysis of waste data
- **Auth:** Yes
- **Response (200):** AnalyticsDTO.TrendDTO

---

## Configuration

### Server
- Port: `8085`
- Compression: enabled (JSON, XML, HTML, plain text)

### Database
- URL: `jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/ecotrack_db?currentSchema=waste_tracker`
- HikariCP: max pool 20, min idle 5

### JWT
- Access token expiry: 900000ms (15 minutes)
- Refresh token expiry: 604800000ms (7 days)

### Rate Limiting
| Tier | Capacity | Refill |
|---|---|---|
| Authenticated | 100 tokens | 100/min |
| Unauthenticated | 20 tokens | 20/min |
| AI endpoints | 5 tokens | 5/min |

### AI
- Provider: OpenRouter
- Model: `openai/gpt-4o-mini` (configurable via `AI_MODEL`)

### WebSocket
- Endpoint: `/ws`
- Broker destinations: `/topic`, `/queue`
- User prefix: `/user`
- Allowed origins: `http://localhost:3015`

### File Upload
- Max size: 10MB
- Allowed types: jpeg, png, gif, webp
