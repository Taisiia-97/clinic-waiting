package com.clinicwaiting;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class WaitTimeService {

    private final WaitTimeRepository repository;
    private final DoctorTypeService doctorTypes;
    private final ClinicProperties clinic;
    private final Clock clock;

    public WaitTimeService(WaitTimeRepository repository, DoctorTypeService doctorTypes,
            ClinicProperties clinic, Clock clock) {
        this.repository = repository;
        this.doctorTypes = doctorTypes;
        this.clinic = clinic;
        this.clock = clock;
    }

    public List<WaitTimeResponse> getAll() {
        Instant now = clock.instant();
        Map<Long, WaitTime> saved = repository.findAll().stream()
                .collect(Collectors.toMap(WaitTime::getDoctorTypeId, Function.identity()));
        return doctorTypes.getAll().stream()
                .map(type -> toResponse(type, saved.get(type.getId()), now))
                .toList();
    }

    public WaitTimeResponse getOne(DoctorType type) {
        return toResponse(type, repository.findById(type.getId()).orElse(null), clock.instant());
    }

    public WaitTimeResponse update(DoctorType type, int waitMinutes) {
        Instant now = clock.instant();
        WaitTime saved = repository.save(
                new WaitTime(type.getId(), waitMinutes, now.truncatedTo(ChronoUnit.SECONDS)));
        return toResponse(type, saved, now);
    }

    private WaitTimeResponse toResponse(DoctorType type, WaitTime saved, Instant now) {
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
