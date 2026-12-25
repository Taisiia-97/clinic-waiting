package com.clinicwaiting;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateWaitTimeRequest(
        @Schema(description = "Waiting time in minutes, for example 120 for 2 hours", example = "120")
        @NotNull @Min(0) @Max(600) Integer waitMinutes) {
}
