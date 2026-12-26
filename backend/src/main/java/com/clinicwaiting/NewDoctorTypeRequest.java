package com.clinicwaiting;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record NewDoctorTypeRequest(
        @Schema(description = "The name that patients see. It needs at least one letter.", example = "Neurologist")
        @NotNull @Size(max = 60) @Pattern(regexp = ".*\\p{L}.*") String name) {
}
