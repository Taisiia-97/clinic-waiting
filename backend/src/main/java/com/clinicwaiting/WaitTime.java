package com.clinicwaiting;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** The last waiting time that staff saved for one type of doctor. */
@Entity
@Table(name = "wait_time")
public class WaitTime {

    @Id
    @Enumerated(EnumType.STRING)
    private DoctorType doctorType;

    private int waitMinutes;

    private Instant updatedAt;

    protected WaitTime() {
        // Needed by JPA
    }

    public WaitTime(DoctorType doctorType, int waitMinutes, Instant updatedAt) {
        this.doctorType = doctorType;
        this.waitMinutes = waitMinutes;
        this.updatedAt = updatedAt;
    }

    public DoctorType getDoctorType() {
        return doctorType;
    }

    public int getWaitMinutes() {
        return waitMinutes;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
