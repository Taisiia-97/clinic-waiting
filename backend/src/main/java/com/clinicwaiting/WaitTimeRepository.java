package com.clinicwaiting;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WaitTimeRepository extends JpaRepository<WaitTime, DoctorType> {
}
