package com.clinicwaiting;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Locale;

/** A type of doctor in the clinic, for example a dentist. Workers can add new types. */
@Entity
@Table(name = "doctor_type")
public class DoctorType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String slug;

    private String name;

    protected DoctorType() {
        // Needed by JPA
    }

    public DoctorType(String name) {
        this.name = name.strip().replaceAll("\\s+", " ");
        this.slug = toSlug(this.name);
    }

    public Long getId() {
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

    /** "Eye doctor (ophthalmologist)" becomes "eye-doctor-ophthalmologist". */
    private static String toSlug(String name) {
        return name.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", "-")
                .replaceAll("^-|-$", "");
    }
}
