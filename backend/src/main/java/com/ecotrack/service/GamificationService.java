package com.ecotrack.service;

import com.ecotrack.model.dto.AchievementDTO;
import com.ecotrack.model.dto.ChallengeDTO;
import com.ecotrack.model.dto.LeaderboardEntry;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.*;
import org.jooq.impl.SQLDataType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static com.ecotrack.jooq.tables.Users.USERS;
import static com.ecotrack.jooq.tables.WasteEntries.WASTE_ENTRIES;
import static com.ecotrack.jooq.tables.EnvironmentalImpacts.ENVIRONMENTAL_IMPACTS;
import static com.ecotrack.jooq.tables.RecyclingGoals.RECYCLING_GOALS;
import static com.ecotrack.jooq.tables.SystemSettings.SYSTEM_SETTINGS;
import static com.ecotrack.jooq.tables.WasteCategories.WASTE_CATEGORIES;
import static org.jooq.impl.DSL.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class GamificationService {

    private final DSLContext dsl;

    private enum AchievementType {
        FIRST_ENTRY("First Entry", "Logged your first waste entry", "🌱", 1),
        TEN_ENTRIES("Ten Entries", "Logged 10 waste entries", "📝", 10),
        FIFTY_ENTRIES("Fifty Entries", "Logged 50 waste entries", "📊", 50),
        HUNDRED_ENTRIES("Hundred Entries", "Logged 100 waste entries", "💯", 100),
        FIRST_GOAL_CREATED("First Goal", "Created your first recycling goal", "🎯", 1),
        FIRST_GOAL_COMPLETED("Goal Crusher", "Completed your first recycling goal", "🏆", 1),
        RECYCLE_CHAMPION("Recycle Champion", "Recycled 100kg of waste", "♻️", 100),
        ECO_WARRIOR("Eco Warrior", "Recycled 500kg of waste", "🌍", 500),
        ZERO_WASTE_WEEK("Zero Waste Week", "No landfill waste for 7 consecutive days", "🚫", 7),
        CONSISTENT_TRACKER("Consistent Tracker", "30-day logging streak", "🔥", 30);

        private final String name;
        private final String description;
        private final String icon;
        private final int required;

        AchievementType(String name, String description, String icon, int required) {
            this.name = name;
            this.description = description;
            this.icon = icon;
            this.required = required;
        }

        public String getName() { return name; }
        public String getDescription() { return description; }
        public String getIcon() { return icon; }
        public int getRequired() { return required; }
    }

    private UUID getCurrentUserId() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        var user = dsl.selectFrom(USERS)
                .where(USERS.USERNAME.eq(username))
                .fetchOne();
        if (user == null) {
            throw new RuntimeException("User not found: " + username);
        }
        return user.getId();
    }

    public List<AchievementDTO> getUserAchievements() {
        UUID userId = getCurrentUserId();
        List<AchievementDTO> achievements = new ArrayList<>();

        long totalEntries = dsl.fetchCount(WASTE_ENTRIES,
                WASTE_ENTRIES.USER_ID.eq(userId).and(WASTE_ENTRIES.DELETED_AT.isNull()));

        BigDecimal recycledKg = dsl.select(coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO))
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.DISPOSAL_METHOD.in("recycle", "upcycle", "special_recycling", "scrap", "donate")))
                .fetchOneInto(BigDecimal.class);

        long totalGoalsCreated = dsl.fetchCount(RECYCLING_GOALS,
                RECYCLING_GOALS.USER_ID.eq(userId));

        long totalGoalsCompleted = dsl.fetchCount(RECYCLING_GOALS,
                RECYCLING_GOALS.USER_ID.eq(userId).and(RECYCLING_GOALS.IS_COMPLETED.eq(true)));

        int streak = calculateStreak(userId);

        LocalDate sevenDaysAgo = LocalDate.now().minusDays(7);
        long landfillInLastWeek = dsl.fetchCount(WASTE_ENTRIES,
                WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.DISPOSAL_METHOD.eq("landfill"))
                        .and(WASTE_ENTRIES.CREATED_AT.ge(sevenDaysAgo.atStartOfDay())));

        for (AchievementType type : AchievementType.values()) {
            BigDecimal progress;
            LocalDateTime unlockedAt = null;
            boolean unlocked = false;

            switch (type) {
                case FIRST_ENTRY:
                    progress = BigDecimal.valueOf(Math.min(totalEntries, 1));
                    unlocked = totalEntries >= 1;
                    if (unlocked) {
                        unlockedAt = dsl.select(WASTE_ENTRIES.CREATED_AT)
                                .from(WASTE_ENTRIES)
                                .where(WASTE_ENTRIES.USER_ID.eq(userId).and(WASTE_ENTRIES.DELETED_AT.isNull()))
                                .orderBy(WASTE_ENTRIES.CREATED_AT.asc())
                                .limit(1)
                                .fetchOneInto(LocalDateTime.class);
                    }
                    break;
                case TEN_ENTRIES:
                    progress = BigDecimal.valueOf(Math.min(totalEntries, 10));
                    unlocked = totalEntries >= 10;
                    if (unlocked) {
                        unlockedAt = dsl.select(WASTE_ENTRIES.CREATED_AT)
                                .from(WASTE_ENTRIES)
                                .where(WASTE_ENTRIES.USER_ID.eq(userId).and(WASTE_ENTRIES.DELETED_AT.isNull()))
                                .orderBy(WASTE_ENTRIES.CREATED_AT.asc())
                                .limit(1)
                                .offset(9)
                                .fetchOneInto(LocalDateTime.class);
                    }
                    break;
                case FIFTY_ENTRIES:
                    progress = BigDecimal.valueOf(Math.min(totalEntries, 50));
                    unlocked = totalEntries >= 50;
                    break;
                case HUNDRED_ENTRIES:
                    progress = BigDecimal.valueOf(Math.min(totalEntries, 100));
                    unlocked = totalEntries >= 100;
                    break;
                case FIRST_GOAL_CREATED:
                    progress = BigDecimal.valueOf(Math.min(totalGoalsCreated, 1));
                    unlocked = totalGoalsCreated >= 1;
                    break;
                case FIRST_GOAL_COMPLETED:
                    progress = BigDecimal.valueOf(Math.min(totalGoalsCompleted, 1));
                    unlocked = totalGoalsCompleted >= 1;
                    break;
                case RECYCLE_CHAMPION:
                    progress = recycledKg.min(BigDecimal.valueOf(100));
                    unlocked = recycledKg.compareTo(BigDecimal.valueOf(100)) >= 0;
                    break;
                case ECO_WARRIOR:
                    progress = recycledKg.min(BigDecimal.valueOf(500));
                    unlocked = recycledKg.compareTo(BigDecimal.valueOf(500)) >= 0;
                    break;
                case ZERO_WASTE_WEEK:
                    progress = BigDecimal.valueOf(Math.max(0, 7 - landfillInLastWeek));
                    unlocked = landfillInLastWeek == 0 && totalEntries >= 7;
                    break;
                case CONSISTENT_TRACKER:
                    progress = BigDecimal.valueOf(Math.min(streak, 30));
                    unlocked = streak >= 30;
                    break;
                default:
                    progress = BigDecimal.ZERO;
            }

            achievements.add(AchievementDTO.builder()
                    .id(type.name())
                    .type(type.name())
                    .name(type.getName())
                    .description(type.getDescription())
                    .icon(type.getIcon())
                    .unlockedAt(unlockedAt)
                    .progress(progress)
                    .required(BigDecimal.valueOf(type.getRequired()))
                    .build());
        }

        return achievements;
    }

    public int calculateStreak(UUID userId) {
        var dates = dsl.select(WASTE_ENTRIES.CREATED_AT.cast(LocalDate.class))
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId).and(WASTE_ENTRIES.DELETED_AT.isNull()))
                .groupBy(WASTE_ENTRIES.CREATED_AT.cast(LocalDate.class))
                .orderBy(WASTE_ENTRIES.CREATED_AT.cast(LocalDate.class).desc())
                .fetchInto(LocalDate.class);

        if (dates.isEmpty()) {
            return 0;
        }

        int streak = 0;
        LocalDate expectedDate = LocalDate.now();

        for (LocalDate date : dates) {
            if (date.equals(expectedDate) || date.equals(expectedDate.minusDays(1)) && streak == 0) {
                if (date.equals(expectedDate)) {
                    streak++;
                    expectedDate = expectedDate.minusDays(1);
                } else if (streak == 0 && date.equals(expectedDate.minusDays(1))) {
                    streak = 1;
                    expectedDate = date.minusDays(1);
                }
            } else if (date.equals(expectedDate)) {
                streak++;
                expectedDate = expectedDate.minusDays(1);
            } else {
                break;
            }
        }

        return streak;
    }

    public int getCurrentStreak() {
        UUID userId = getCurrentUserId();
        return calculateStreak(userId);
    }

    public List<LeaderboardEntry> getLeaderboard(String period) {
        LocalDateTime startDate;
        LocalDateTime now = LocalDateTime.now();

        switch (period != null ? period.toLowerCase() : "all-time") {
            case "weekly":
                startDate = now.minusWeeks(1);
                break;
            case "monthly":
                startDate = now.minusMonths(1);
                break;
            default:
                startDate = LocalDateTime.of(2000, 1, 1, 0, 0);
                break;
        }

        Condition baseCondition = WASTE_ENTRIES.DELETED_AT.isNull()
                .and(WASTE_ENTRIES.DISPOSAL_METHOD.in("recycle", "upcycle", "special_recycling", "scrap", "donate"));

        if (!"all-time".equals(period)) {
            baseCondition = baseCondition.and(WASTE_ENTRIES.CREATED_AT.ge(startDate));
        }

        var results = dsl.select(
                        USERS.ID,
                        USERS.USERNAME,
                        coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO).as("total_recycled"),
                        count().as("total_entries")
                )
                .from(WASTE_ENTRIES)
                .join(USERS).on(WASTE_ENTRIES.USER_ID.eq(USERS.ID))
                .where(baseCondition)
                .groupBy(USERS.ID, USERS.USERNAME)
                .orderBy(sum(WASTE_ENTRIES.WEIGHT_KG).desc())
                .limit(50)
                .fetch();

        List<LeaderboardEntry> entries = new ArrayList<>();
        int rank = 1;
        for (var record : results) {
            UUID userId = record.get(USERS.ID);
            int streak = calculateStreak(userId);

            entries.add(LeaderboardEntry.builder()
                    .rank(rank++)
                    .userId(userId.toString())
                    .username(record.get(USERS.USERNAME))
                    .totalRecycledKg(record.get("total_recycled", BigDecimal.class))
                    .totalEntries(record.get("total_entries", Long.class))
                    .streak(streak)
                    .build());
        }

        return entries;
    }

    @Transactional
    public List<AchievementDTO> checkAndAwardAfterWasteEntry() {
        UUID userId = getCurrentUserId();
        List<AchievementDTO> newlyUnlocked = new ArrayList<>();

        String achievementsKey = "achievements:" + userId;
        Set<String> existingAchievements = getStoredAchievements(userId);

        long totalEntries = dsl.fetchCount(WASTE_ENTRIES,
                WASTE_ENTRIES.USER_ID.eq(userId).and(WASTE_ENTRIES.DELETED_AT.isNull()));

        BigDecimal recycledKg = dsl.select(coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO))
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.DISPOSAL_METHOD.in("recycle", "upcycle", "special_recycling", "scrap", "donate")))
                .fetchOneInto(BigDecimal.class);

        int streak = calculateStreak(userId);

        if (totalEntries >= 1 && !existingAchievements.contains("FIRST_ENTRY")) {
            newlyUnlocked.add(buildAchievementDTO(AchievementType.FIRST_ENTRY, LocalDateTime.now()));
            storeAchievement(userId, "FIRST_ENTRY");
        }
        if (totalEntries >= 10 && !existingAchievements.contains("TEN_ENTRIES")) {
            newlyUnlocked.add(buildAchievementDTO(AchievementType.TEN_ENTRIES, LocalDateTime.now()));
            storeAchievement(userId, "TEN_ENTRIES");
        }
        if (totalEntries >= 50 && !existingAchievements.contains("FIFTY_ENTRIES")) {
            newlyUnlocked.add(buildAchievementDTO(AchievementType.FIFTY_ENTRIES, LocalDateTime.now()));
            storeAchievement(userId, "FIFTY_ENTRIES");
        }
        if (totalEntries >= 100 && !existingAchievements.contains("HUNDRED_ENTRIES")) {
            newlyUnlocked.add(buildAchievementDTO(AchievementType.HUNDRED_ENTRIES, LocalDateTime.now()));
            storeAchievement(userId, "HUNDRED_ENTRIES");
        }
        if (recycledKg.compareTo(BigDecimal.valueOf(100)) >= 0 && !existingAchievements.contains("RECYCLE_CHAMPION")) {
            newlyUnlocked.add(buildAchievementDTO(AchievementType.RECYCLE_CHAMPION, LocalDateTime.now()));
            storeAchievement(userId, "RECYCLE_CHAMPION");
        }
        if (recycledKg.compareTo(BigDecimal.valueOf(500)) >= 0 && !existingAchievements.contains("ECO_WARRIOR")) {
            newlyUnlocked.add(buildAchievementDTO(AchievementType.ECO_WARRIOR, LocalDateTime.now()));
            storeAchievement(userId, "ECO_WARRIOR");
        }
        if (streak >= 30 && !existingAchievements.contains("CONSISTENT_TRACKER")) {
            newlyUnlocked.add(buildAchievementDTO(AchievementType.CONSISTENT_TRACKER, LocalDateTime.now()));
            storeAchievement(userId, "CONSISTENT_TRACKER");
        }

        if (!newlyUnlocked.isEmpty()) {
            log.info("User {} unlocked {} new achievements: {}", userId, newlyUnlocked.size(),
                    newlyUnlocked.stream().map(AchievementDTO::getName).collect(Collectors.joining(", ")));
        }

        return newlyUnlocked;
    }

    @Transactional
    public List<AchievementDTO> checkAndAwardAfterGoalCompletion() {
        UUID userId = getCurrentUserId();
        List<AchievementDTO> newlyUnlocked = new ArrayList<>();
        Set<String> existingAchievements = getStoredAchievements(userId);

        long totalGoalsCreated = dsl.fetchCount(RECYCLING_GOALS,
                RECYCLING_GOALS.USER_ID.eq(userId));

        long totalGoalsCompleted = dsl.fetchCount(RECYCLING_GOALS,
                RECYCLING_GOALS.USER_ID.eq(userId).and(RECYCLING_GOALS.IS_COMPLETED.eq(true)));

        if (totalGoalsCreated >= 1 && !existingAchievements.contains("FIRST_GOAL_CREATED")) {
            newlyUnlocked.add(buildAchievementDTO(AchievementType.FIRST_GOAL_CREATED, LocalDateTime.now()));
            storeAchievement(userId, "FIRST_GOAL_CREATED");
        }
        if (totalGoalsCompleted >= 1 && !existingAchievements.contains("FIRST_GOAL_COMPLETED")) {
            newlyUnlocked.add(buildAchievementDTO(AchievementType.FIRST_GOAL_COMPLETED, LocalDateTime.now()));
            storeAchievement(userId, "FIRST_GOAL_COMPLETED");
        }

        if (!newlyUnlocked.isEmpty()) {
            log.info("User {} unlocked {} new achievements after goal completion: {}", userId, newlyUnlocked.size(),
                    newlyUnlocked.stream().map(AchievementDTO::getName).collect(Collectors.joining(", ")));
        }

        return newlyUnlocked;
    }

    private Set<String> getStoredAchievements(UUID userId) {
        String key = "user_achievements_" + userId;
        var record = dsl.selectFrom(SYSTEM_SETTINGS)
                .where(SYSTEM_SETTINGS.KEY.eq(key))
                .fetchOne();
        if (record == null) {
            return new HashSet<>();
        }
        String value = record.getValue().data();
        if (value == null || value.isBlank()) {
            return new HashSet<>();
        }
        return new HashSet<>(Arrays.asList(value.replace("[", "").replace("]", "").replace("\"", "").split(",")));
    }

    private void storeAchievement(UUID userId, String achievementType) {
        String key = "user_achievements_" + userId;
        Set<String> existing = getStoredAchievements(userId);
        existing.add(achievementType);
        String value = existing.stream()
                .map(s -> "\"" + s + "\"")
                .collect(Collectors.joining(",", "[", "]"));

        var existingRecord = dsl.selectFrom(SYSTEM_SETTINGS)
                .where(SYSTEM_SETTINGS.KEY.eq(key))
                .fetchOne();

        if (existingRecord != null) {
            dsl.update(SYSTEM_SETTINGS)
                    .set(SYSTEM_SETTINGS.VALUE, org.jooq.JSONB.valueOf(value))
                    .set(SYSTEM_SETTINGS.UPDATED_AT, LocalDateTime.now())
                    .where(SYSTEM_SETTINGS.KEY.eq(key))
                    .execute();
        } else {
            dsl.insertInto(SYSTEM_SETTINGS)
                    .set(SYSTEM_SETTINGS.KEY, key)
                    .set(SYSTEM_SETTINGS.VALUE, org.jooq.JSONB.valueOf(value))
                    .set(SYSTEM_SETTINGS.DESCRIPTION, "User achievements for user " + userId)
                    .set(SYSTEM_SETTINGS.UPDATED_AT, LocalDateTime.now())
                    .execute();
        }
    }

    private AchievementDTO buildAchievementDTO(AchievementType type, LocalDateTime unlockedAt) {
        return AchievementDTO.builder()
                .id(type.name())
                .type(type.name())
                .name(type.getName())
                .description(type.getDescription())
                .icon(type.getIcon())
                .unlockedAt(unlockedAt)
                .progress(BigDecimal.valueOf(type.getRequired()))
                .required(BigDecimal.valueOf(type.getRequired()))
                .build();
    }

    @Transactional
    public ChallengeDTO createChallenge(String name, String description, String type,
                                         BigDecimal targetValue, String reward,
                                         LocalDateTime startDate, LocalDateTime endDate) {
        UUID creatorId = getCurrentUserId();
        String challengeId = UUID.randomUUID().toString();

        String challengeJson = String.format(
                "{\"id\":\"%s\",\"name\":\"%s\",\"description\":\"%s\",\"type\":\"%s\",\"targetValue\":%s,\"reward\":\"%s\",\"startDate\":\"%s\",\"endDate\":\"%s\",\"participants\":0,\"createdBy\":\"%s\",\"active\":true}",
                challengeId, name, description, type, targetValue, reward,
                startDate.toString(), endDate.toString(), creatorId.toString()
        );

        String key = "challenge_" + challengeId;
        dsl.insertInto(SYSTEM_SETTINGS)
                .set(SYSTEM_SETTINGS.KEY, key)
                .set(SYSTEM_SETTINGS.VALUE, org.jooq.JSONB.valueOf(challengeJson))
                .set(SYSTEM_SETTINGS.DESCRIPTION, "Gamification challenge: " + name)
                .set(SYSTEM_SETTINGS.UPDATED_AT, LocalDateTime.now())
                .set(SYSTEM_SETTINGS.UPDATED_BY, creatorId)
                .execute();

        log.info("Created challenge {} by user {}", challengeId, creatorId);

        return ChallengeDTO.builder()
                .id(challengeId)
                .name(name)
                .description(description)
                .type(type)
                .targetValue(targetValue)
                .reward(reward)
                .startDate(startDate)
                .endDate(endDate)
                .participants(0)
                .isJoined(false)
                .build();
    }

    public List<ChallengeDTO> getActiveChallenges() {
        var records = dsl.selectFrom(SYSTEM_SETTINGS)
                .where(SYSTEM_SETTINGS.KEY.like("challenge_%"))
                .fetch();

        List<ChallengeDTO> challenges = new ArrayList<>();
        UUID currentUserId = getCurrentUserId();
        Set<String> joinedChallenges = getJoinedChallenges(currentUserId);

        for (var record : records) {
            String json = record.getValue().data();
            if (json != null && !json.isBlank()) {
                try {
                    com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                    com.fasterxml.jackson.databind.JsonNode node = mapper.readTree(json);

                    if (node.has("active") && node.get("active").asBoolean()) {
                        String id = node.get("id").asText();
                        challenges.add(ChallengeDTO.builder()
                                .id(id)
                                .name(node.get("name").asText())
                                .description(node.get("description").asText())
                                .type(node.get("type").asText())
                                .targetValue(new BigDecimal(node.get("targetValue").asText()))
                                .reward(node.has("reward") ? node.get("reward").asText() : "")
                                .startDate(LocalDateTime.parse(node.get("startDate").asText()))
                                .endDate(LocalDateTime.parse(node.get("endDate").asText()))
                                .participants(node.has("participants") ? node.get("participants").asInt() : 0)
                                .isJoined(joinedChallenges.contains(id))
                                .build());
                    }
                } catch (Exception e) {
                    log.warn("Failed to parse challenge JSON for key {}: {}", record.getKey(), e.getMessage());
                }
            }
        }

        return challenges;
    }

    @Transactional
    public void joinChallenge(String challengeId) {
        UUID userId = getCurrentUserId();
        String key = "challenge_" + challengeId;

        var record = dsl.selectFrom(SYSTEM_SETTINGS)
                .where(SYSTEM_SETTINGS.KEY.eq(key))
                .fetchOne();

        if (record == null) {
            throw new RuntimeException("Challenge not found: " + challengeId);
        }

        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode node = mapper.readTree(record.getValue().data());
            int participants = node.has("participants") ? node.get("participants").asInt() : 0;

            ObjectNode objectNode = (ObjectNode) node;
            objectNode.put("participants", participants + 1);
            String updatedJson = mapper.writeValueAsString(objectNode);

            dsl.update(SYSTEM_SETTINGS)
                    .set(SYSTEM_SETTINGS.VALUE, org.jooq.JSONB.valueOf(updatedJson))
                    .set(SYSTEM_SETTINGS.UPDATED_AT, LocalDateTime.now())
                    .where(SYSTEM_SETTINGS.KEY.eq(key))
                    .execute();

            addJoinedChallenge(userId, challengeId);

            log.info("User {} joined challenge {}", userId, challengeId);
        } catch (Exception e) {
            throw new RuntimeException("Failed to join challenge: " + e.getMessage());
        }
    }

    private Set<String> getJoinedChallenges(UUID userId) {
        String key = "joined_challenges_" + userId;
        var record = dsl.selectFrom(SYSTEM_SETTINGS)
                .where(SYSTEM_SETTINGS.KEY.eq(key))
                .fetchOne();
        if (record == null) {
            return new HashSet<>();
        }
        String value = record.getValue().data();
        if (value == null || value.isBlank()) {
            return new HashSet<>();
        }
        String cleaned = value.replace("[", "").replace("]", "").replace("\"", "");
        if (cleaned.isBlank()) {
            return new HashSet<>();
        }
        return new HashSet<>(Arrays.asList(cleaned.split(",")));
    }

    private void addJoinedChallenge(UUID userId, String challengeId) {
        String key = "joined_challenges_" + userId;
        Set<String> existing = getJoinedChallenges(userId);
        if (existing.contains(challengeId)) {
            return;
        }
        existing.add(challengeId);
        String value = existing.stream()
                .map(s -> "\"" + s + "\"")
                .collect(Collectors.joining(",", "[", "]"));

        var existingRecord = dsl.selectFrom(SYSTEM_SETTINGS)
                .where(SYSTEM_SETTINGS.KEY.eq(key))
                .fetchOne();

        if (existingRecord != null) {
            dsl.update(SYSTEM_SETTINGS)
                    .set(SYSTEM_SETTINGS.VALUE, org.jooq.JSONB.valueOf(value))
                    .set(SYSTEM_SETTINGS.UPDATED_AT, LocalDateTime.now())
                    .where(SYSTEM_SETTINGS.KEY.eq(key))
                    .execute();
        } else {
            dsl.insertInto(SYSTEM_SETTINGS)
                    .set(SYSTEM_SETTINGS.KEY, key)
                    .set(SYSTEM_SETTINGS.VALUE, org.jooq.JSONB.valueOf(value))
                    .set(SYSTEM_SETTINGS.DESCRIPTION, "Challenges joined by user " + userId)
                    .set(SYSTEM_SETTINGS.UPDATED_AT, LocalDateTime.now())
                    .execute();
        }
    }
}
