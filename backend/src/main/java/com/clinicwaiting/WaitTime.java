package com.clinicwaiting;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** The last waiting time that staff saved for one type of doctor. */
@Entity
@Table(name = "wait_time")
public class WaitTime {

    @Id
    private Long doctorTypeId;

    private int waitMinutes;

    private Instant updatedAt;

    protected WaitTime() {
        // Needed by JPA
    }

    public WaitTime(Long doctorTypeId, int waitMinutes, Instant updatedAt) {
        this.doctorTypeId = doctorTypeId;
        this.waitMinutes = waitMinutes;
        this.updatedAt = updatedAt;
    }

    public Long getDoctorTypeId() {
        return doctorTypeId;
    }

    public int getWaitMinutes() {
        return waitMinutes;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
