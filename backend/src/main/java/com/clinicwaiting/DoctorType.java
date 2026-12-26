package com.clinicwaiting;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** A type of doctor in the clinic, for example a dentist. Workers can add new types. */
@Entity
@Table(name = "doctor_type")
public class DoctorType {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String slug;

    private String name;

    /** Empty until a worker saves the first time. The column is in the wait_time table. */
    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "doctor_type_id", nullable = false, updatable = false)
    private List<WaitTime> waitTimes = new ArrayList<>();

    protected DoctorType() {
        // Needed by JPA
    }

    public DoctorType(String name) {
        this.name = name.strip().replaceAll("\\s+", " ");
        this.slug = toSlug(this.name);
    }

    public UUID getId() {
        return id;
    }

    /** The name used in the URL, for example /api/wait-times/eye-doctor. It is unique. */
    public String getSlug() {
        return slug;
    }

    /** The name that patients see, for example "Eye doctor". */
    public String getName() {
        return name;
    }

    /** The newest waiting time, or null when nobody has saved one. */
    public WaitTime getCurrentWaitTime() {
        return waitTimes.stream().max(Comparator.comparing(WaitTime::getUpdatedAt)).orElse(null);
    }

    /** There is one clinic now, so a change replaces the current time and does not keep a history. */
    public void changeWaitTime(int waitMinutes, Instant updatedAt) {
        WaitTime current = getCurrentWaitTime();
        if (current == null) {
            waitTimes.add(new WaitTime(waitMinutes, updatedAt));
        } else {
            current.change(waitMinutes, updatedAt);
        }
    }

    /** "Eye doctor (ophthalmologist)" becomes "eye-doctor-ophthalmologist". */
    private static String toSlug(String name) {
        return name.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", "-")
                .replaceAll("^-|-$", "");
    }
}
