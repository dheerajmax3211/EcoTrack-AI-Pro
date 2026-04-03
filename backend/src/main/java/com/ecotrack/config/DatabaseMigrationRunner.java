package com.ecotrack.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DatabaseMigrationRunner implements CommandLineRunner {

    private final DSLContext dsl;

    @Override
    public void run(String... args) {
        try {
            dsl.execute("ALTER TABLE waste_tracker.users ADD COLUMN IF NOT EXISTS xp INTEGER DEFAULT 0");
            dsl.execute("ALTER TABLE waste_tracker.users ADD COLUMN IF NOT EXISTS level INTEGER DEFAULT 1");
            dsl.execute("ALTER TABLE waste_tracker.users ADD COLUMN IF NOT EXISTS streak INTEGER DEFAULT 0");
            dsl.execute("ALTER TABLE waste_tracker.users ADD COLUMN IF NOT EXISTS last_active_date DATE");
            dsl.execute("ALTER TABLE waste_tracker.users ADD COLUMN IF NOT EXISTS neighborhood VARCHAR(10)");
            log.info("Database migration completed successfully");
        } catch (Exception e) {
            log.error("Database migration failed: {}", e.getMessage());
        }
    }
}
