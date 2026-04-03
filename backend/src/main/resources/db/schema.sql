-- EcoTrack AI Pro - Enterprise Database Schema
-- Run this script to set up the complete database

-- Create schema if not exists
CREATE SCHEMA IF NOT EXISTS waste_tracker;

-- Set search path
SET search_path TO waste_tracker;

-- ==========================================
-- 1. USERS & AUTHENTICATION TABLES
-- ==========================================

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) UNIQUE NOT NULL,
    username VARCHAR(100) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    avatar_url VARCHAR(500),
    is_active BOOLEAN DEFAULT true,
    is_email_verified BOOLEAN DEFAULT false,
    email_verification_token VARCHAR(255),
    password_reset_token VARCHAR(255),
    password_reset_expires TIMESTAMP,
    last_login_at TIMESTAMP,
    failed_login_attempts INTEGER DEFAULT 0,
    locked_until TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP
);

CREATE TABLE roles (
    id SERIAL PRIMARY KEY,
    name VARCHAR(50) UNIQUE NOT NULL,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE user_roles (
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    role_id INTEGER REFERENCES roles(id) ON DELETE CASCADE,
    granted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    granted_by UUID REFERENCES users(id),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    token VARCHAR(500) UNIQUE NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    is_revoked BOOLEAN DEFAULT false,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    device_info JSONB
);

CREATE TABLE api_keys (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    key_hash VARCHAR(255) UNIQUE NOT NULL,
    prefix VARCHAR(20) NOT NULL,
    permissions JSONB DEFAULT '[]',
    expires_at TIMESTAMP,
    last_used_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMP
);

-- ==========================================
-- 2. WASTE MANAGEMENT TABLES
-- ==========================================

CREATE TABLE waste_categories (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) UNIQUE NOT NULL,
    description TEXT,
    icon VARCHAR(50),
    color VARCHAR(20),
    disposal_methods JSONB DEFAULT '[]',
    recycling_tips JSONB DEFAULT '[]',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE waste_entries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    category_id INTEGER REFERENCES waste_categories(id),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    weight_kg DECIMAL(10, 3) NOT NULL,
    quantity INTEGER DEFAULT 1,
    disposal_method VARCHAR(50) NOT NULL,
    location VARCHAR(255),
    notes TEXT,
    image_urls JSONB DEFAULT '[]',
    ai_confidence DECIMAL(5, 4),
    ai_suggested_category VARCHAR(100),
    is_verified BOOLEAN DEFAULT false,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP
);

CREATE TABLE waste_images (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    waste_entry_id UUID REFERENCES waste_entries(id) ON DELETE CASCADE,
    url VARCHAR(500) NOT NULL,
    thumbnail_url VARCHAR(500),
    file_size INTEGER,
    mime_type VARCHAR(100),
    is_primary BOOLEAN DEFAULT false,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 3. GOALS & PROGRESS TABLES
-- ==========================================

CREATE TABLE recycling_goals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    category_id INTEGER REFERENCES waste_categories(id),
    target_kg DECIMAL(10, 3) NOT NULL,
    current_kg DECIMAL(10, 3) DEFAULT 0,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_active BOOLEAN DEFAULT true,
    is_completed BOOLEAN DEFAULT false,
    completed_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CHECK (end_date >= start_date),
    CHECK (target_kg > 0)
);

CREATE TABLE goal_progress (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    goal_id UUID REFERENCES recycling_goals(id) ON DELETE CASCADE,
    waste_entry_id UUID REFERENCES waste_entries(id),
    amount_kg DECIMAL(10, 3) NOT NULL,
    recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    notes TEXT
);

-- ==========================================
-- 4. ANALYTICS & IMPACT TABLES
-- ==========================================

CREATE TABLE environmental_impacts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    waste_entry_id UUID REFERENCES waste_entries(id) ON DELETE SET NULL,
    user_id UUID REFERENCES users(id),
    co2_saved_kg DECIMAL(10, 4) DEFAULT 0,
    energy_saved_kwh DECIMAL(10, 4) DEFAULT 0,
    trees_equivalent DECIMAL(10, 4) DEFAULT 0,
    water_saved_liters DECIMAL(10, 4) DEFAULT 0,
    landfill_diverted_kg DECIMAL(10, 4) DEFAULT 0,
    calculated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE analytics_events (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID REFERENCES users(id),
    event_type VARCHAR(100) NOT NULL,
    event_data JSONB,
    session_id VARCHAR(100),
    ip_address INET,
    user_agent TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE daily_stats (
    date DATE PRIMARY KEY,
    user_id UUID REFERENCES users(id),
    total_entries INTEGER DEFAULT 0,
    total_weight_kg DECIMAL(10, 3) DEFAULT 0,
    recycled_kg DECIMAL(10, 3) DEFAULT 0,
    composted_kg DECIMAL(10, 3) DEFAULT 0,
    landfill_kg DECIMAL(10, 3) DEFAULT 0,
    co2_saved_kg DECIMAL(10, 4) DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 5. AI & INSIGHTS TABLES
-- ==========================================

CREATE TABLE ai_insights (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id),
    insight_type VARCHAR(100) NOT NULL,
    title VARCHAR(255) NOT NULL,
    recommendation TEXT NOT NULL,
    priority VARCHAR(20) DEFAULT 'MEDIUM',
    category VARCHAR(100),
    metadata JSONB DEFAULT '{}',
    is_read BOOLEAN DEFAULT false,
    is_actioned BOOLEAN DEFAULT false,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP
);

CREATE TABLE ai_conversations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id),
    session_id VARCHAR(100) NOT NULL,
    message TEXT NOT NULL,
    response TEXT,
    model_used VARCHAR(100),
    tokens_used INTEGER,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE ai_embeddings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    waste_entry_id UUID REFERENCES waste_entries(id) ON DELETE CASCADE,
    embedding vector(1536),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 6. NOTIFICATIONS & SYSTEM TABLES
-- ==========================================

CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    type VARCHAR(50) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    action_url VARCHAR(500),
    is_read BOOLEAN DEFAULT false,
    read_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID REFERENCES users(id),
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id VARCHAR(100) NOT NULL,
    old_values JSONB,
    new_values JSONB,
    ip_address INET,
    user_agent TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE system_settings (
    id SERIAL PRIMARY KEY,
    key VARCHAR(100) UNIQUE NOT NULL,
    value JSONB NOT NULL,
    description TEXT,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_by UUID REFERENCES users(id)
);

-- ==========================================
-- INDEXES FOR PERFORMANCE
-- ==========================================

CREATE INDEX idx_waste_entries_user_id ON waste_entries(user_id);
CREATE INDEX idx_waste_entries_category_id ON waste_entries(category_id);
CREATE INDEX idx_waste_entries_created_at ON waste_entries(created_at DESC);
CREATE INDEX idx_waste_entries_disposal_method ON waste_entries(disposal_method);
CREATE INDEX idx_waste_entries_deleted_at ON waste_entries(deleted_at) WHERE deleted_at IS NOT NULL;

CREATE INDEX idx_recycling_goals_user_id ON recycling_goals(user_id);
CREATE INDEX idx_recycling_goals_is_active ON recycling_goals(is_active);
CREATE INDEX idx_recycling_goals_end_date ON recycling_goals(end_date);

CREATE INDEX idx_environmental_impacts_user_id ON environmental_impacts(user_id);
CREATE INDEX idx_environmental_impacts_waste_entry_id ON environmental_impacts(waste_entry_id);

CREATE INDEX idx_ai_insights_user_id ON ai_insights(user_id);
CREATE INDEX idx_ai_insights_priority ON ai_insights(priority);
CREATE INDEX idx_ai_insights_is_read ON ai_insights(is_read);

CREATE INDEX idx_notifications_user_id ON notifications(user_id);
CREATE INDEX idx_notifications_is_read ON notifications(is_read);
CREATE INDEX idx_notifications_created_at ON notifications(created_at DESC);

CREATE INDEX idx_audit_logs_entity_type ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_logs_user_id ON audit_logs(user_id);
CREATE INDEX idx_audit_logs_created_at ON audit_logs(created_at DESC);

CREATE INDEX idx_analytics_events_user_id ON analytics_events(user_id);
CREATE INDEX idx_analytics_events_event_type ON analytics_events(event_type);
CREATE INDEX idx_analytics_events_created_at ON analytics_events(created_at DESC);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_token ON refresh_tokens(token);

CREATE INDEX idx_daily_stats_user_id ON daily_stats(user_id);
CREATE INDEX idx_daily_stats_date ON daily_stats(date DESC);

-- ==========================================
-- TRIGGERS FOR AUDIT & AUTO-UPDATE
-- ==========================================

CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_users_updated_at BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_waste_entries_updated_at BEFORE UPDATE ON waste_entries
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_recycling_goals_updated_at BEFORE UPDATE ON recycling_goals
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_system_settings_updated_at BEFORE UPDATE ON system_settings
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- Audit trigger function
CREATE OR REPLACE FUNCTION audit_trigger_function()
RETURNS TRIGGER AS $$
BEGIN
    IF (TG_OP = 'DELETE') THEN
        INSERT INTO audit_logs(action, entity_type, entity_id, old_values, ip_address)
        VALUES(TG_OP, TG_TABLE_NAME, OLD.id::text, to_jsonb(OLD), inet_client_addr());
        RETURN OLD;
    ELSIF (TG_OP = 'UPDATE') THEN
        INSERT INTO audit_logs(action, entity_type, entity_id, old_values, new_values, ip_address)
        VALUES(TG_OP, TG_TABLE_NAME, NEW.id::text, to_jsonb(OLD), to_jsonb(NEW), inet_client_addr());
        RETURN NEW;
    ELSIF (TG_OP = 'INSERT') THEN
        INSERT INTO audit_logs(action, entity_type, entity_id, new_values, ip_address)
        VALUES(TG_OP, TG_TABLE_NAME, NEW.id::text, to_jsonb(NEW), inet_client_addr());
        RETURN NEW;
    END IF;
    RETURN NULL;
END;
$$ language 'plpgsql';

-- Add audit triggers to key tables
CREATE TRIGGER audit_waste_entries
    AFTER INSERT OR UPDATE OR DELETE ON waste_entries
    FOR EACH ROW EXECUTE FUNCTION audit_trigger_function();

CREATE TRIGGER audit_recycling_goals
    AFTER INSERT OR UPDATE OR DELETE ON recycling_goals
    FOR EACH ROW EXECUTE FUNCTION audit_trigger_function();

-- ==========================================
-- SEED DATA
-- ==========================================

-- Insert default roles
INSERT INTO roles (name, description) VALUES
('ADMIN', 'Full system access'),
('MANAGER', 'Can manage waste entries and goals'),
('USER', 'Basic waste tracking access')
ON CONFLICT (name) DO NOTHING;

-- Insert waste categories
INSERT INTO waste_categories (name, description, icon, color, disposal_methods, recycling_tips) VALUES
('organic', 'Food scraps, yard waste, and other biodegradable materials', 'apple', '#22c55e', 
 '["compost", "anaerobic_digestion"]',
 '["Start a home compost bin", "Use fruit scraps for garden mulch", "Consider vermicomposting"]'),
('plastic', 'Plastic containers, bottles, and packaging', 'package', '#f59e0b',
 '["recycle", "upcycle"]',
 '["Rinse containers before recycling", "Remove labels when possible", "Check local recycling guidelines"]'),
('paper', 'Newspapers, cardboard, office paper', 'file-text', '#3b82f6',
 '["recycle", "compost"]',
 '["Flatten cardboard boxes", "Remove plastic windows from envelopes", "Keep paper dry and clean"]'),
('glass', 'Glass bottles, jars, and containers', 'glass-water', '#06b6d4',
 '["recycle", "upcycle"]',
 '["Rinse glass containers", "Remove metal lids", "Sort by color if required"]'),
('metal', 'Aluminum cans, steel containers, scrap metal', 'recycle', '#6b7280',
 '["recycle", "scrap"]',
 '["Rinse aluminum cans", "Flatten cans to save space", "Remove paper labels"]'),
('electronics', 'Electronic devices, batteries, e-waste', 'cpu', '#8b5cf6',
 '["special_recycling", "donate"]',
 '["Back up data before disposal", "Remove batteries separately", "Find certified e-waste recyclers"]'),
('general', 'Miscellaneous waste items', 'trash-2', '#ef4444',
 '["landfill", "recycle"]',
 '["Reduce consumption", "Reuse when possible", "Recycle properly"]')
ON CONFLICT (name) DO NOTHING;

-- Insert system settings
INSERT INTO system_settings (key, value, description) VALUES
('app_name', '"EcoTrack AI Pro"', 'Application name'),
('max_file_upload_size', '10485760', 'Maximum file upload size in bytes (10MB)'),
('ai_confidence_threshold', '0.7', 'Minimum AI confidence threshold for auto-categorization'),
('default_pagination_limit', '20', 'Default number of items per page'),
('goal_reminder_frequency', '"weekly"', 'How often to send goal reminders')
ON CONFLICT (key) DO UPDATE SET value = EXCLUDED.value;

-- Create admin user (password: admin123)
INSERT INTO users (id, email, username, password_hash, first_name, last_name, is_active, is_email_verified) VALUES
('00000000-0000-0000-0000-000000000001', 
 'admin@ecotrack.com', 
 'admin',
 '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
 'System',
 'Administrator',
 true,
 true)
ON CONFLICT DO NOTHING;

-- Assign admin role
INSERT INTO user_roles (user_id, role_id)
SELECT '00000000-0000-0000-0000-000000000001', id FROM roles WHERE name = 'ADMIN'
ON CONFLICT DO NOTHING;

-- Create materialized view for analytics
CREATE MATERIALIZED VIEW mv_user_analytics AS
SELECT 
    u.id as user_id,
    u.username,
    COUNT(DISTINCT we.id) as total_entries,
    COALESCE(SUM(we.weight_kg), 0) as total_weight_kg,
    COALESCE(SUM(ei.co2_saved_kg), 0) as total_co2_saved_kg,
    COALESCE(SUM(ei.energy_saved_kwh), 0) as total_energy_saved_kwh,
    COALESCE(SUM(ei.trees_equivalent), 0) as total_trees_equivalent,
    COUNT(DISTINCT rg.id) as total_goals,
    COUNT(DISTINCT CASE WHEN rg.is_completed THEN rg.id END) as completed_goals
FROM users u
LEFT JOIN waste_entries we ON u.id = we.user_id AND we.deleted_at IS NULL
LEFT JOIN environmental_impacts ei ON we.id = ei.waste_entry_id
LEFT JOIN recycling_goals rg ON u.id = rg.user_id
GROUP BY u.id, u.username;

CREATE UNIQUE INDEX idx_mv_user_analytics_user_id ON mv_user_analytics(user_id);

-- Function to refresh materialized view
CREATE OR REPLACE FUNCTION refresh_mv_user_analytics()
RETURNS void AS $$
BEGIN
    REFRESH MATERIALIZED VIEW CONCURRENTLY mv_user_analytics;
END;
$$ LANGUAGE plpgsql;
