package com.clinicwaiting;

import java.time.Instant;

/** waitMinutes and updatedAt are null unless the status is AVAILABLE. */
public record WaitTimeResponse(
        String type,
        String name,
        WaitTimeStatus status,
        Integer waitMinutes,
        Instant updatedAt,
        String openingHours) {
}
