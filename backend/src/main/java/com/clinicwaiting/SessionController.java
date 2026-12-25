package com.clinicwaiting;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Tells Angular if a worker is logged in, for example after a page refresh. */
@Tag(name = "Worker login")
@RestController
public class SessionController {

    /** Returns 204 for a logged-in worker. SecurityConfig answers 401 for everyone else. */
    @Operation(summary = "Check if a worker is logged in")
    @ApiResponse(responseCode = "204", description = "A worker is logged in")
    @ApiResponse(responseCode = "401", description = "Nobody is logged in")
    @GetMapping("/api/session")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void check() {
        // The status code is the whole answer
    }
}
