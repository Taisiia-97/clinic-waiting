package com.clinicwaiting;

import java.util.Arrays;
import java.util.Optional;

/** The fixed list of doctor types in this version. */
public enum DoctorType {
    GENERAL_DOCTOR("general-doctor", "General doctor"),
    PEDIATRICIAN("pediatrician", "Pediatrician"),
    DENTIST("dentist", "Dentist"),
    SURGEON("surgeon", "Surgeon");

    private final String slug;
    private final String displayName;

    DoctorType(String slug, String displayName) {
        this.slug = slug;
        this.displayName = displayName;
    }

    /** The name used in the URL, for example /api/wait-times/surgeon. */
    public String slug() {
        return slug;
    }

    public String displayName() {
        return displayName;
    }

    public static Optional<DoctorType> fromSlug(String slug) {
        return Arrays.stream(values()).filter(type -> type.slug.equals(slug)).findFirst();
    }
}
