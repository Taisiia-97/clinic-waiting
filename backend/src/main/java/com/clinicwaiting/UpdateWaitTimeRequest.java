package com.clinicwaiting;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateWaitTimeRequest(@NotNull @Min(0) @Max(600) Integer waitMinutes) {
}
