package com.ecotrack.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;
import java.util.UUID;

@Getter
public class GoalCompletedEvent extends ApplicationEvent {
    private final UUID goalId;
    private final UUID userId;
    private final String goalName;
    private final String category;

    public GoalCompletedEvent(Object source, UUID goalId, UUID userId, String goalName, String category) {
        super(source);
        this.goalId = goalId;
        this.userId = userId;
        this.goalName = goalName;
        this.category = category;
    }
}
