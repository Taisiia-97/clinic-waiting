package com.clinicwaiting;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DoctorTypeRepository extends JpaRepository<DoctorType, Long> {

    Optional<DoctorType> findBySlug(String slug);
}
