package com.clinicwaiting;

import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DoctorTypeService {

    private final DoctorTypeRepository repository;

    public DoctorTypeService(DoctorTypeRepository repository) {
        this.repository = repository;
    }

    /** All types in alphabetical order, so patients find a doctor quickly. */
    public List<DoctorType> getAll() {
        return repository.findAll(Sort.by(Sort.Order.by("name").ignoreCase()));
    }

    public DoctorType find(String slug) {
        return repository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown type of doctor"));
    }

    public DoctorType add(String name) {
        try {
            return repository.save(new DoctorType(name));
        } catch (DataIntegrityViolationException error) {
            // The database allows each slug only once, also when two workers add the same type together
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This type of doctor already exists", error);
        }
    }
}
