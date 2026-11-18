package com.jmit.preplacement.domain;

/**
 * What a user is allowed to do.
 * STUDENT practises. FACULTY is a mentor: sees and manages only their own mentees, and manages questions and videos.
 * HOD is the head of department: everything a mentor can do, plus sees every mentor and student and creates mentors.
 *
 * <p>Only STUDENT and FACULTY are ever stored in the users.role column. An HOD is a FACULTY row with the head flag
 * set, and User.effectiveRole() reports HOD for it. Reason: databases from earlier versions restrict that column
 * to the old values, and "ddl-auto=update" cannot widen the restriction, so storing a new value would break them.
 * (FACULTY is also the name screens show as "Mentor".)
 *
 * <p>VIEWER is the real head of department, who may look at everything the admin sees but change nothing.
 * Like HOD it is never stored: it is a FACULTY row with the viewer flag, reported by User.effectiveRole().
 */
public enum Role { STUDENT, FACULTY, HOD, VIEWER }
