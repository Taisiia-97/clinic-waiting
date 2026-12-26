package com.clinicwaiting;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** The last waiting time that staff saved. DoctorType knows which times belong to it. */
@Entity
@Table(name = "wait_time")
public class WaitTime {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private int waitMinutes;

    private Instant updatedAt;

    protected WaitTime() {
        // Needed by JPA
    }

    public WaitTime(int waitMinutes, Instant updatedAt) {
        this.waitMinutes = waitMinutes;
        this.updatedAt = updatedAt;
    }

    public void change(int waitMinutes, Instant updatedAt) {
        this.waitMinutes = waitMinutes;
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public int getWaitMinutes() {
        return waitMinutes;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
