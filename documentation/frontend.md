# EcoTrack AI Pro - Frontend Documentation

## Tech Stack

| Dependency | Version | Purpose |
|---|---|---|
| React | 18.2.0 | UI library |
| React DOM | 18.2.0 | DOM rendering |
| TypeScript | 5.3.3 | Type safety |
| Vite | 5.1.4 | Build tool & dev server |
| React Router DOM | 6.22.2 | Client-side routing |
| Axios | 1.6.7 | HTTP client |
| React Query (TanStack) | 5.24.1 | Server state management |
| Framer Motion | 11.0.8 | Animations |
| Three.js | 0.183.2 | 3D rendering |
| React Three Fiber | 8.18.0 | React renderer for Three.js |
| React Three Drei | 9.122.0 | Three.js helpers |
| React Three Postprocessing | 3.0.4 | Post-processing effects |
| Recharts | 2.12.2 | Charts & graphs |
| Zustand | 5.0.12 | State management |
| Zod | 3.22.4 | Schema validation |
| Lucide React | 0.344.0 | Icon library |
| STOMP.js | 7.3.0 | WebSocket protocol |
| SockJS Client | 1.6.1 | WebSocket fallback |
| Tailwind CSS | 3.4.1 | Utility-first CSS |
| Vitest | 1.3.1 | Unit testing |
| Testing Library | 14.2.1 | Component testing |
| MSW | 2.0.0 | API mocking |

---

## Project Setup

### Prerequisites
- Node.js 18+
- npm or yarn

### Steps

1. **Navigate to frontend**
   ```bash
   cd frontend
   ```

2. **Install dependencies**
   ```bash
   npm install
   ```

3. **Start development server**
   ```bash
   npm run dev
   ```
   The app runs on `http://localhost:3015` by default.

4. **Build for production**
   ```bash
   npm run build
   ```

5. **Preview production build**
   ```bash
   npm run preview
   ```

### Available Scripts

| Script | Command | Description |
|---|---|---|
| dev | `vite` | Start dev server |
| build | `tsc -b && vite build` | Type check + production build |
| preview | `vite preview` | Preview production build |
| test | `vitest` | Run tests |
| test:ui | `vitest --ui` | Run tests with UI |
| test:coverage | `vitest --coverage` | Run tests with coverage |
| lint | `eslint . --ext ts,tsx` | Lint TypeScript files |
| typecheck | `tsc --noEmit` | Type check without emitting |

---

## Architecture

### Overview

The frontend is a React 18 SPA built with TypeScript and Vite. It follows a component-based architecture with:

- **React Router** for client-side navigation with protected routes
- **Axios** for HTTP communication with the backend API
- **Custom hooks** (`useAuth`, `useToast`, `useInView`) for reusable logic
- **Framer Motion** for page transitions, staggered animations, and micro-interactions
- **Three.js + React Three Fiber** for 3D EcoTree visualization
- **Zustand** for lightweight global state management
- **Zod** for runtime form/data validation

### Routing Structure

```
/login          -> Login page (redirects to / if authenticated)
/               -> Dashboard (protected)
/waste          -> Waste Log (protected)
/goals          -> Recycling Goals (protected)
/insights       -> AI Insights (protected)
```

### Protected Routes

The `PrivateRoute` component wraps all protected pages. It checks `useAuth()` for authentication status:
- If `loading` is true, shows a spinner
- If `isAuthenticated` is false, redirects to `/login`
- If authenticated, renders the child component

### API Integration

The frontend communicates with the backend at `http://localhost:8085/api/v1/` via Axios. API calls are organized in `services/api.ts` with dedicated modules:
- `wasteAPI` - CRUD for waste entries
- `goalAPI` - Goal management
- `dashboardAPI` - Dashboard data
- `aiAPI` - AI categorization and insights
- `authAPI` - Authentication

Authentication is handled via JWT tokens stored in localStorage, attached as `Authorization: Bearer <token>` headers.

### Custom Hooks

| Hook | Purpose |
|---|---|
| `useAuth` | Authentication state, login, logout, user profile |
| `useToast` | Toast notification system (success, error) |
| `useInView` | Intersection Observer for scroll-triggered animations |

---

## Pages

### Login (`/login`)

- Entry point for unauthenticated users
- Redirects to `/` if user is already authenticated
- Uses `useAuth` hook for login
- Styled with gradient background and glass-card form

### Dashboard (`/`)

The main landing page after login. Displays:

**Data fetched:** `GET /api/v1/dashboard`

**Sections:**
1. **Header** - Gradient banner with current month, total entry count, and "View Report" button
2. **Stats Grid** (4 cards):
   - Total Waste Tracked (kg)
   - Recycled (kg)
   - CO2 Saved (kg)
   - Water Saved (L)
3. **3D EcoTree Scene** - Interactive 3D tree whose health/scale reflects the user's recycling behavior
4. **Waste by Category** - Horizontal bar chart showing weight distribution per category
5. **Active Goals** - Progress cards for each active goal with percentage bars
6. **Environmental Impact** - 4 impact cards (energy, water, trees, CO2)
7. **AI Insights** - Up to 3 recent insights with priority badges

**Calculations:**
- `diversionRate = (recycledKg + compostedKg) / totalWeightKg * 100`
- `engagementBonus = min(20, totalEntries * 2)`
- `wasteScore = min(100, diversionRate + engagementBonus)` - drives the EcoTree health
- `recyclingRatio = totalDiverted / totalWeightKg` - drives canopy color

**Report Modal:** Opens a full-screen modal with detailed breakdown and a "Download Report" button that generates a `.txt` file.

### Waste Log (`/waste`)

CRUD interface for waste entries with AI-powered auto-categorization.

**Data fetched:** `GET /api/v1/waste`

**Features:**
- **Add Entry Form** - Fields: name, category, weight (kg), disposal method, location, notes, optional photo upload
- **AI Auto-Categorization** - When the user types an item name (>3 chars), a debounced (500ms) call to `POST /api/v1/ai/categorize` suggests category and disposal method with confidence score and tips
- **Image Upload** - Optional photo with preview, uploaded via `POST /api/v1/waste/upload-image`
- **Search & Filter** - Text search by name, filter by category tabs (all, organic, plastic, paper, glass, metal, electronics, general)
- **Delete** - Soft delete with confirmation toast

**Categories with icons:**
- organic (Apple), plastic (Package), paper (FileText), glass (GlassWater), metal (Recycle), electronics (Cpu), general (Trash2)

**Disposal methods:** recycle, compost, landfill, donate, special_recycling

### Goals (`/goals`)

Goal management page for setting and tracking recycling targets.

**Data fetched:** `GET /api/v1/goals`

**Features:**
- **Create Goal Form** - Fields: goal name, target weight (kg), start date, end date
- **Goal Cards** - Display progress bar, percentage, current/target kg, date range
- **Quick Progress Buttons** - "+1 kg" and "+5 kg" buttons call `PATCH /api/v1/goals/{id}/progress`
- **Delete** - Remove a goal
- **Completion Detection** - Goals with progress >= 100% show a trophy icon and "Goal Achieved!" badge
- **Progress Color Coding:**
  - >= 100%: green
  - >= 75%: blue
  - >= 50%: yellow
  - < 50%: orange

### AI Insights (`/insights`)

Displays AI-generated recommendations about waste patterns.

**Data fetched:** `GET /api/v1/ai/insights`

**Features:**
- **Generate Insights Button** - Calls `POST /api/v1/ai/analyze` to generate fresh insights
- **Summary Cards** - Count of insights by priority (HIGH, MEDIUM, LOW)
- **Priority Filters** - Filter by all, HIGH, MEDIUM, or LOW priority
- **Insight Cards** - Each shows priority badge, insight type, category, title, recommendation, and optional tips list
- **AI Waste Categorizer Info Section** - Explains how the AI categorization feature works with example prompts

---

## Components

### Layout (`components/Layout.tsx`)

The main application shell wrapping all protected pages.

**Structure:**
- **Sidebar** (280px on desktop, slide-out on mobile):
  - Logo with animated Leaf icon
  - Navigation links: Dashboard, Waste Log, Goals, AI Insights
  - Active indicator with Framer Motion `layoutId` animation
  - User section with name, email, and sign-out button
- **Mobile Support** - Hamburger menu toggle with overlay backdrop
- **Page Transitions** - Each route change triggers a fade-in + slide-up animation

### MagneticCursor (`components/Cursor/MagneticCursor.tsx`)

Custom cursor replacement (desktop only, hidden on mobile).

**Implementation:**
- Uses Framer Motion `useMotionValue` and `useSpring` for smooth cursor tracking
- **Trail effect** - Larger, semi-transparent circle following behind with lower stiffness (50 vs 150)
- **Main cursor** - 12px emerald circle with `mix-blend-difference`
- Both use `pointer-events-none` and high z-index (9998/9999)

### CountUp (`components/Animations/CountUp.tsx`)

Animated number counter component.

**Props:** `end`, `duration` (default 2000ms), `suffix`, `prefix`, `decimals` (default 0)

**Behavior:**
- Uses `useInView` hook to trigger animation only when scrolled into view
- Easing: cubic ease-out (`1 - (1 - progress)^3`)
- Formats numbers with comma separators
- Uses `requestAnimationFrame` for smooth 60fps animation

### StaggerGrid / StaggerItem (`components/Animations/`)

Staggered animation container for grid layouts. Items animate in sequence with incremental delays.

### Scene (`components/3d/Scene.tsx`)

Three.js canvas wrapper for the EcoTree.

**Props:** `wasteScore` (0-100), `recyclingRatio` (0-1)

**Setup:**
- Camera: position [0, 2, 5], FOV 50
- Lighting: ambient (0.4), directional (1.0), green point light
- Environment preset: "forest"
- OrbitControls: auto-rotate at 0.5 speed, no zoom/pan, polar angle clamped

### EcoTree (`components/3d/EcoTree.tsx`)

3D tree model whose appearance reflects user behavior.

**Scaling:**
- `scale = 0.5 + max(0.5, wasteScore / 100) * 2`
- Range: 1.0x (worst) to 2.5x (best)

**Canopy Color (based on recycling ratio):**
- > 0.7: `#10b981` (emerald green)
- > 0.4: `#84cc16` (lime)
- > 0.2: `#eab308` (yellow)
- <= 0.2: `#d97706` (amber/brown)

**Structure:**
- Trunk: cylinder geometry, brown material
- Canopy: sphere with `MeshDistortMaterial` (organic, wobbly appearance)
- Additional canopy clusters for fullness
- 12 small orbiting spheres (leaves/fruit)
- Gentle rotation animation via `useFrame`
- Float animation via Drei's `Float` component

### ReportModal (inline in Dashboard.tsx)

Full-screen modal for environmental impact reports.

**Features:**
- Escape key to close
- Body scroll lock when open
- Animated backdrop and modal entrance
- Sections: key metrics, waste breakdown bars, goals progress, impact summary
- Download button generates a formatted `.txt` report file

### Accessibility Components

- **SkipLink** - Keyboard navigation skip link
- **OfflineBanner** - Displays when network connection is lost

---

## API Integration

### Axios Configuration

All API calls go through a centralized Axios instance configured in `services/api.ts`:
- Base URL: `http://localhost:8085/api/v1`
- Auth header: `Authorization: Bearer <token>` (read from localStorage)
- JSON content type by default

### API Modules

| Module | Endpoints Used |
|---|---|
| `authAPI` | POST /auth/login, POST /auth/register, POST /auth/refresh |
| `wasteAPI` | GET/POST/PUT/DELETE /waste, POST /waste/upload-image |
| `goalAPI` | GET/POST/PUT/DELETE /goals, PATCH /goals/{id}/progress |
| `dashboardAPI` | GET /dashboard, GET /dashboard/analytics, GET /dashboard/impact |
| `aiAPI` | POST /ai/categorize, POST /ai/analyze, GET /ai/insights, GET /ai/insights/recent |

### Error Handling

- API errors are caught with try/catch
- `useToast` hook displays error messages to the user
- Failed requests fall back to empty/default state (not crashing the UI)
- Loading spinners shown during async operations

### WebSocket (STOMP)

The frontend connects to the backend WebSocket endpoint (`/ws`) using SockJS + STOMP for real-time notifications:
- `/user/queue/waste-logged` - Real-time waste entry confirmation
- `/user/queue/goal-completed` - Goal completion celebration
- `/user/queue/level-up` - Level up notification

---

## Styling

### Design System

- **Glass morphism** - `glass-card` class: semi-transparent backgrounds with backdrop blur
- **Gradient accents** - Emerald-to-teal primary gradients throughout
- **Mesh background** - `bg-mesh` class for subtle textured background
- **Responsive** - Mobile-first with breakpoints at lg (1024px) and xl (1280px)

### Animation Patterns

- **Page transitions** - Fade in + slide up on route change
- **Card hover effects** - Scale, shadow, and glow on hover
- **Progress bars** - Animated width on mount
- **Staggered lists** - Sequential entry animations with incremental delays
- **Number counters** - CountUp animation triggered on scroll into view
- **3D scene** - Auto-rotating tree with floating animation
