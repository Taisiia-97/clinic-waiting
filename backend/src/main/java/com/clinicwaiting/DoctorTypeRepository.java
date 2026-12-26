package com.clinicwaiting;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Loads each type together with its waiting times, so the list needs only one query. */
public interface DoctorTypeRepository extends JpaRepository<DoctorType, UUID> {

    @Override
    @EntityGraph(attributePaths = "waitTimes")
    List<DoctorType> findAll(Sort sort);

    @EntityGraph(attributePaths = "waitTimes")
    Optional<DoctorType> findBySlug(String slug);
}
