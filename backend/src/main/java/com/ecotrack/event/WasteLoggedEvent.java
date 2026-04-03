package com.ecotrack.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;
import java.math.BigDecimal;
import java.util.UUID;

@Getter
public class WasteLoggedEvent extends ApplicationEvent {
    private final UUID wasteLogId;
    private final UUID userId;
    private final String category;
    private final BigDecimal weightKg;
    private final String disposalMethod;

    public WasteLoggedEvent(Object source, UUID wasteLogId, UUID userId, String category, BigDecimal weightKg, String disposalMethod) {
        super(source);
        this.wasteLogId = wasteLogId;
        this.userId = userId;
        this.category = category;
        this.weightKg = weightKg;
        this.disposalMethod = disposalMethod;
    }
}
