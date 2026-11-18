package com.jmit.preplacement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Request and response shapes for departments. */
public final class DepartmentDtos {
    private DepartmentDtos() { }

    /** The short code is kept upper-case; letters, digits and hyphen only, so it is safe in filters and file names. */
    public record DepartmentInput(
            @NotBlank @Size(min = 2, max = 20) @Pattern(regexp = "[A-Za-z0-9-]+", message = "use letters, digits and hyphen only") String code,
            @NotBlank @Size(max = 100) String name) { }

    public record DepartmentView(Long id, String code, String name, int students, int staff, int topics) { }

    /** A new topic. departmentId null makes it shared by every department (Admin only). */
    public record TopicInput(
            @NotBlank @Size(min = 2, max = 40) @Pattern(regexp = "[a-z0-9-]+", message = "use lower-case letters, digits and hyphen only") String code,
            @NotBlank @Size(max = 100) String name,
            @NotBlank String track,
            @Size(max = 300) String blurb,
            Long departmentId) { }

    public record TopicView(Long id, String code, String name, String track, String department) { }
}
