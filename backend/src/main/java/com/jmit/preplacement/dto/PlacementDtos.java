package com.jmit.preplacement.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Request and response shapes for placement outcomes. */
public final class PlacementDtos {
    private PlacementDtos() { }

    /** studentEmail identifies the student; the server checks the caller may record for that student. */
    public record PlacementInput(
            @NotBlank @Email String studentEmail,
            @NotBlank @Size(max = 120) String company,
            @Size(max = 120) String jobRole,
            @DecimalMin("0.0") @DecimalMax("999.0") BigDecimal packageLpa,
            LocalDate offeredOn) { }

    /** packageLpa is hidden (null) for anyone who may not see it. */
    public record PlacementView(Long id, Long studentId, String studentName, String department, String batch,
                                String company, String jobRole, BigDecimal packageLpa, LocalDate offeredOn) { }

    /** One department row (or the college total). placementPercent = students with at least one offer / students. */
    public record DeptStats(String department, int students, int placedStudents, int placementPercent, int offers,
                            Double averageLpa, Double medianLpa, Double highestLpa, List<CompanyCount> topCompanies) { }

    public record CompanyCount(String company, int offers) { }

    public record StatsResponse(DeptStats total, List<DeptStats> departments) { }
}
