package com.clinicwaiting;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Doctor types", description = "The types of doctors that patients can choose")
@RestController
public class DoctorTypeController {

    private final DoctorTypeService doctorTypes;
    private final WaitTimeService waitTimes;

    public DoctorTypeController(DoctorTypeService doctorTypes, WaitTimeService waitTimes) {
        this.doctorTypes = doctorTypes;
        this.waitTimes = waitTimes;
    }

    @Operation(summary = "Add a new type of doctor",
            description = "Only for a logged-in worker. The new type has no waiting time yet.")
    @ApiResponse(responseCode = "201", description = "The new type is saved, and patients can choose it")
    @ApiResponse(responseCode = "400", description = "The name has no letters or is longer than 60 characters",
            content = @Content)
    @ApiResponse(responseCode = "401", description = "Nobody is logged in", content = @Content)
    @ApiResponse(responseCode = "409", description = "This type of doctor already exists", content = @Content)
    @PostMapping("/api/doctor-types")
    @ResponseStatus(HttpStatus.CREATED)
    public WaitTimeResponse add(@Valid @RequestBody NewDoctorTypeRequest request) {
        return waitTimes.getOne(doctorTypes.add(request.name()));
    }
}
