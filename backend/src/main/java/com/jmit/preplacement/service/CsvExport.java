package com.jmit.preplacement.service;

import com.jmit.preplacement.dto.CohortDtos.StudentRow;
import java.util.List;

/**
 * Turns a student list into CSV that opens correctly in Excel.
 * A cell that starts with = + - or @ would be run as a formula by Excel, and names and emails come from users,
 * so such cells get a leading apostrophe. Cells with commas, quotes or line breaks are quoted.
 */
public final class CsvExport {
    private CsvExport() { }

    static String cell(Object value) {
        String s = value == null ? "" : String.valueOf(value);
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            s = "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    public static String placements(List<com.jmit.preplacement.dto.PlacementDtos.PlacementView> rows) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Student,Department,Batch,Company,Role,Package (LPA),Offer date\r\n");
        for (var p : rows) {
            sb.append(String.join(",", cell(p.studentName()), cell(p.department()), cell(p.batch()), cell(p.company()),
                    cell(p.jobRole()), cell(p.packageLpa()), cell(p.offeredOn()))).append("\r\n");
        }
        return sb.toString();
    }

    public static String students(List<StudentRow> rows) {
        StringBuilder sb = new StringBuilder("﻿");   // byte-order mark so Excel reads it as UTF-8
        sb.append("Name,Email,Batch,Mentor,Technical %,Non-technical %,Readiness,Band,Topics tried,")
                .append("Last login,Last active,Minutes in app,Logins,Days inactive\r\n");
        for (StudentRow r : rows) {
            sb.append(String.join(",",
                    cell(r.name()), cell(r.email()), cell(r.batch()), cell(r.mentorName()),
                    cell(r.technicalPercent()), cell(r.softSkillsPercent()), cell(r.readiness()), cell(r.band()),
                    cell(r.topicsTried()), cell(r.lastLoginAt()), cell(r.lastActiveAt()), cell(r.minutesSpent()),
                    cell(r.loginCount()), cell(r.inactiveDays()))).append("\r\n");
        }
        return sb.toString();
    }
}
