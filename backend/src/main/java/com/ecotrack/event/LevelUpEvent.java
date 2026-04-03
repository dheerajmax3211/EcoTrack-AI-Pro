package com.ecotrack.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;
import java.util.UUID;

@Getter
public class LevelUpEvent extends ApplicationEvent {
    private final UUID userId;
    private final int newLevel;
    private final int totalXp;

    public LevelUpEvent(Object source, UUID userId, int newLevel, int totalXp) {
        super(source);
        this.userId = userId;
        this.newLevel = newLevel;
        this.totalXp = totalXp;
    }
}
