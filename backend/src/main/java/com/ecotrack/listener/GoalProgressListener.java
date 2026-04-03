package com.ecotrack.listener;

import com.ecotrack.event.GoalCompletedEvent;
import com.ecotrack.event.WasteLoggedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static com.ecotrack.jooq.tables.RecyclingGoals.RECYCLING_GOALS;
import static com.ecotrack.jooq.tables.WasteCategories.WASTE_CATEGORIES;

@Component
@RequiredArgsConstructor
@Slf4j
public class GoalProgressListener {

    private final DSLContext dsl;
    private final ApplicationEventPublisher eventPublisher;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onWasteLogged(WasteLoggedEvent event) {
        log.info("Processing goal progress for waste log {} (category: {}, weight: {}kg)",
                event.getWasteLogId(), event.getCategory(), event.getWeightKg());

        var goals = dsl.selectFrom(RECYCLING_GOALS)
                .where(RECYCLING_GOALS.USER_ID.eq(event.getUserId())
                        .and(RECYCLING_GOALS.IS_ACTIVE.eq(true))
                        .and(RECYCLING_GOALS.IS_COMPLETED.eq(false)))
                .fetch();

        for (var goal : goals) {
            boolean matchesCategory = goal.getCategoryId() == null;
            if (!matchesCategory && event.getCategory() != null && !event.getCategory().isBlank()) {
                var cat = dsl.selectFrom(WASTE_CATEGORIES)
                        .where(WASTE_CATEGORIES.NAME.eq(event.getCategory().toLowerCase()))
                        .fetchOne();
                if (cat != null && cat.getId().equals(goal.getCategoryId())) {
                    matchesCategory = true;
                }
            }

            if (matchesCategory) {
                BigDecimal newCurrent = (goal.getCurrentKg() != null ? goal.getCurrentKg() : BigDecimal.ZERO)
                        .add(event.getWeightKg());
                boolean isCompleted = newCurrent.compareTo(goal.getTargetKg()) >= 0;

                dsl.update(RECYCLING_GOALS)
                        .set(RECYCLING_GOALS.CURRENT_KG, newCurrent)
                        .set(RECYCLING_GOALS.IS_COMPLETED, isCompleted)
                        .set(RECYCLING_GOALS.COMPLETED_AT, isCompleted ? LocalDateTime.now() : null)
                        .set(RECYCLING_GOALS.UPDATED_AT, LocalDateTime.now())
                        .where(RECYCLING_GOALS.ID.eq(goal.getId()))
                        .execute();

                log.info("Updated goal {} progress: {}/{} kg (completed: {})",
                        goal.getName(), newCurrent, goal.getTargetKg(), isCompleted);

                if (isCompleted) {
                    eventPublisher.publishEvent(new GoalCompletedEvent(
                            this, goal.getId(), event.getUserId(), goal.getName(), event.getCategory()));
                }
            }
        }
    }
}
