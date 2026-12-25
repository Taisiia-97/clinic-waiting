package com.clinicwaiting;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/wait-times")
public class WaitTimeController {

    private final WaitTimeService service;

    public WaitTimeController(WaitTimeService service) {
        this.service = service;
    }

    @GetMapping
    public List<WaitTimeResponse> getAll() {
        return service.getAll();
    }

    @GetMapping("/{type}")
    public WaitTimeResponse getOne(@PathVariable("type") String type) {
        return service.getOne(findType(type));
    }

    @PutMapping("/{type}")
    public WaitTimeResponse update(
            @PathVariable("type") String type, @Valid @RequestBody UpdateWaitTimeRequest request) {
        return service.update(findType(type), request.waitMinutes());
    }

    private static DoctorType findType(String slug) {
        return DoctorType.fromSlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown type of doctor"));
    }
}
