package com.clinicwaiting;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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

@Tag(name = "Waiting times", description = "Today's waiting time for each type of doctor")
@RestController
@RequestMapping("/api/wait-times")
public class WaitTimeController {

    private final WaitTimeService service;

    public WaitTimeController(WaitTimeService service) {
        this.service = service;
    }

    @Operation(summary = "Get today's times for all types of doctors", description = "No login needed.")
    @GetMapping
    public List<WaitTimeResponse> getAll() {
        return service.getAll();
    }

    @Operation(summary = "Get today's time for one type of doctor", description = "No login needed.")
    @ApiResponse(responseCode = "200", description = "The time, or the status NO_DATA or CLOSED")
    @ApiResponse(responseCode = "404", description = "Unknown type of doctor", content = @Content)
    @GetMapping("/{type}")
    public WaitTimeResponse getOne(
            @Parameter(example = "surgeon") @PathVariable("type") String type) {
        return service.getOne(findType(type));
    }

    @Operation(summary = "Change today's time for one type of doctor", description = "Only for a logged-in worker.")
    @ApiResponse(responseCode = "200", description = "The new time is saved")
    @ApiResponse(responseCode = "400", description = "The time is not a number from 0 to 600", content = @Content)
    @ApiResponse(responseCode = "401", description = "Nobody is logged in", content = @Content)
    @ApiResponse(responseCode = "404", description = "Unknown type of doctor", content = @Content)
    @PutMapping("/{type}")
    public WaitTimeResponse update(
            @Parameter(example = "surgeon") @PathVariable("type") String type,
            @Valid @RequestBody UpdateWaitTimeRequest request) {
        return service.update(findType(type), request.waitMinutes());
    }

    private static DoctorType findType(String slug) {
        return DoctorType.fromSlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown type of doctor"));
    }
}
