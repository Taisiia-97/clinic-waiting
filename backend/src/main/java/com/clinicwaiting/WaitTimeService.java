package com.clinicwaiting;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WaitTimeService {

    private final DoctorTypeService doctorTypes;
    private final ClinicProperties clinic;
    private final Clock clock;

    public WaitTimeService(DoctorTypeService doctorTypes, ClinicProperties clinic, Clock clock) {
        this.doctorTypes = doctorTypes;
        this.clinic = clinic;
        this.clock = clock;
    }

    public List<WaitTimeResponse> getAll() {
        Instant now = clock.instant();
        return doctorTypes.getAll().stream()
                .map(type -> toResponse(type, now))
                .toList();
    }

    public WaitTimeResponse getOne(DoctorType type) {
        return toResponse(type, clock.instant());
    }

    @Transactional
    public WaitTimeResponse update(String slug, int waitMinutes) {
        Instant now = clock.instant();
        DoctorType type = doctorTypes.find(slug);
        // JPA saves the change at the end of the transaction
        type.changeWaitTime(waitMinutes, now.truncatedTo(ChronoUnit.SECONDS));
        return toResponse(type, now);
    }

    private WaitTimeResponse toResponse(DoctorType type, Instant now) {
        WaitTime saved = type.getCurrentWaitTime();
        if (!clinic.isOpenAt(now)) {
            return withoutTime(type, WaitTimeStatus.CLOSED);
        }
        // A time saved on another day is never shown today
        if (saved == null || !clinic.dateOf(saved.getUpdatedAt()).equals(clinic.dateOf(now))) {
            return withoutTime(type, WaitTimeStatus.NO_DATA);
        }
        return new WaitTimeResponse(type.getSlug(), type.getName(), WaitTimeStatus.AVAILABLE,
                saved.getWaitMinutes(), saved.getUpdatedAt(), clinic.openingHours());
    }

    private WaitTimeResponse withoutTime(DoctorType type, WaitTimeStatus status) {
        return new WaitTimeResponse(type.getSlug(), type.getName(), status, null, null, clinic.openingHours());
    }
}
