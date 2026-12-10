package com.victorvsi.studentmanager.enrollment.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** The assessment name is immutable, so it is not part of the update. */
public record GradeUpdateRequest(
    @NotNull @DecimalMin("0.00") @DecimalMax("10.00") @Digits(integer = 2, fraction = 2)
        BigDecimal score,
    @NotNull @Min(1) @Max(10) Integer weight) {}
