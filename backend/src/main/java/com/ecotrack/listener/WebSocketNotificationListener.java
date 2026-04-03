package com.ecotrack.listener;

import com.ecotrack.event.GoalCompletedEvent;
import com.ecotrack.event.LevelUpEvent;
import com.ecotrack.event.WasteLoggedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class WebSocketNotificationListener {

    private final SimpMessagingTemplate messagingTemplate;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onWasteLogged(WasteLoggedEvent event) {
        messagingTemplate.convertAndSendToUser(
                event.getUserId().toString(),
                "/queue/waste-logged",
                Map.of(
                        "type", "WASTE_LOGGED",
                        "category", event.getCategory(),
                        "weightKg", event.getWeightKg(),
                        "disposalMethod", event.getDisposalMethod()
                ));
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onGoalCompleted(GoalCompletedEvent event) {
        messagingTemplate.convertAndSendToUser(
                event.getUserId().toString(),
                "/queue/goal-completed",
                Map.of(
                        "type", "GOAL_COMPLETED",
                        "goalName", event.getGoalName(),
                        "category", event.getCategory()
                ));
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onLevelUp(LevelUpEvent event) {
        messagingTemplate.convertAndSendToUser(
                event.getUserId().toString(),
                "/queue/level-up",
                Map.of(
                        "type", "LEVEL_UP",
                        "level", event.getNewLevel(),
                        "totalXp", event.getTotalXp()
                ));
    }
}
