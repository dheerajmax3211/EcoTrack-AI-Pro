# EcoTrack AI - Architecture Document

## System Overview

```mermaid
graph TB
    subgraph Frontend
        A[React 18 + Vite]
        B[TailwindCSS + Framer Motion]
        C[Recharts for Visualizations]
        D[Axios HTTP Client]
    end
    
    subgraph Backend
        E[Spring Boot 3.2]
        F[Spring AI Integration]
        G[Spring Data JPA]
        H[RESTful APIs]
    end
    
    subgraph Database
        I[PostgreSQL 15+]
        J[waste_tracker schema]
    end
    
    A --> B
    A --> C
    A --> D
    D --> H
    H --> E
    E --> F
    E --> G
    G --> I
    I --> J
```

## Technology Stack

### Frontend (Port 3015)
- **Framework:** React 18 with Vite
- **Styling:** TailwindCSS + Custom CSS animations
- **UI Components:** Radix UI primitives
- **Animations:** Framer Motion
- **Charts:** Recharts
- **HTTP Client:** Axios
- **Icons:** Lucide React

### Backend (Port 8085)
- **Framework:** Spring Boot 3.2
- **AI Integration:** Spring AI (OpenAI-compatible)
- **Database:** PostgreSQL with waster_tracker schema
- **ORM:** Spring Data JPA / Hibernate
- **API Documentation:** SpringDoc OpenAPI

## Database Schema

```mermaid
erDiagram
    WASTE_ENTRY {
        bigint id PK
        string name
        string category
        string subcategory
        decimal weight_kg
        string disposal_method
        timestamp created_at
        timestamp updated_at
    }
    
    RECYCLING_GOAL {
        bigint id PK
        string goal_name
        string target_category
        decimal target_kg
        decimal current_kg
        date start_date
        date end_date
        boolean is_active
    }
    
    ENVIRONMENTAL_IMPACT {
        bigint id PK
        bigint waste_entry_id FK
        decimal co2_saved_kg
        decimal energy_saved_kwh
        decimal trees_equivalent
        timestamp calculated_at
    }
    
    AI_INSIGHT {
        bigint id PK
        string insight_type
        text recommendation
        string priority
        timestamp created_at
    }
    
    WASTE_ENTRY ||--o| ENVIRONMENTAL_IMPACT : generates
```

## API Endpoints

### Waste Management
- `POST /api/waste` - Create waste entry
- `GET /api/waste` - Get all waste entries (paginated)
- `GET /api/waste/{id}` - Get waste entry by ID
- `PUT /api/waste/{id}` - Update waste entry
- `DELETE /api/waste/{id}` - Delete waste entry
- `POST /api/waste/categorize` - AI-powered categorization

### Goals & Tracking
- `POST /api/goals` - Create recycling goal
- `GET /api/goals` - Get all goals
- `PUT /api/goals/{id}/progress` - Update goal progress
- `GET /api/goals/dashboard` - Get dashboard summary

### Analytics
- `GET /api/analytics/summary` - Get waste summary statistics
- `GET /api/analytics/impact` - Get environmental impact metrics
- `GET /api/analytics/trends` - Get waste trends over time

### AI Insights
- `POST /api/ai/analyze` - Analyze waste patterns
- `GET /api/ai/recommendations` - Get personalized recommendations

## Project Structure

```
ecotrack-ai/
├── backend/
│   ├── src/main/java/com/ecotrack/
│   │   ├── config/
│   │   ├── controller/
│   │   ├── dto/
│   │   ├── entity/
│   │   ├── repository/
│   │   ├── service/
│   │   └── EcoTrackApplication.java
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── db/migration/
│   └── pom.xml
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   ├── services/
│   │   ├── hooks/
│   │   ├── utils/
│   │   ├── App.jsx
│   │   └── main.jsx
│   ├── package.json
│   └── vite.config.js
└── credentials.txt
```

## UI/UX Design Highlights

1. **Dashboard:** Animated cards showing key metrics with gradient backgrounds
2. **Waste Logger:** Sleek form with AI auto-categorization
3. **Analytics Page:** Interactive charts with smooth animations
4. **Goals Tracker:** Progress bars with celebratory animations
5. **Dark/Light Mode:** Seamless theme switching

## Security & Configuration

- All credentials stored in `credentials.txt`
- PostgreSQL database: `waste_tracker` schema (isolated from existing data)
- CORS configured for frontend-backend communication
- Input validation on all endpoints
