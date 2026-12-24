/*
 * Copyright (c) 2010-2026 Contributors to the openHAB project
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.openhab.binding.schulmanager.internal.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

/**
 * One timetable entry as it actually takes place (format follows the "schema_version 1" export of the Home
 * Assistant integration).
 *
 * @author Simon Scherer - Initial contribution
 */
@NonNullByDefault
public class Lesson {

    /** Configuration value: show teachers by abbreviation. */
    public static final String TEACHER_ABBREVIATION = "abbreviation";
    /** Configuration value: show teachers by last name. */
    public static final String TEACHER_LASTNAME = "lastname";
    /** Configuration value: show teachers by first and last name. */
    public static final String TEACHER_NAME = "name";
    /** Configuration value: show subjects by abbreviation. */
    public static final String SUBJECT_ABBREVIATION = "abbreviation";
    /** Configuration value: show subjects by name. */
    public static final String SUBJECT_NAME = "name";

    /** Status of a lesson as planned. */
    public static final String STATUS_SCHEDULED = "scheduled";
    /** Status of a substitution or room change. */
    public static final String STATUS_CHANGED = "changed";
    /** Status of a cancelled lesson. */
    public static final String STATUS_CANCELLED = "cancelled";

    /** Schulmanager ID of the lesson, may be empty. */
    public String id = "";
    /** Day of the lesson. */
    public @Nullable LocalDate date;
    /** Number of the period, e.g. "3". */
    public String period = "";
    /** Start of the lesson, if known. */
    public @Nullable LocalTime start;
    /** End of the lesson, if known. */
    public @Nullable LocalTime end;
    /** Subject abbreviation, e.g. "Geo". */
    public String subject = "";
    /** Official subject name, e.g. "Geographie". */
    public String subjectFull = "";
    /** Course name given by the school ("WU Klettern"), "" if it only repeats the subject. */
    public String courseLabel = "";
    /** Subject as shown: own name (subjectNames), course name, or subject per subjectDisplay. */
    public String shownSubject = "";
    /** Class or course group, if delivered. */
    public @Nullable String group;
    /** Teacher abbreviations (key for change detection). */
    public List<String> teachers = new ArrayList<>();
    /** Full names "Vorname Nachname" (abbreviation if the school sends no name), same order as teachers. */
    public List<String> teacherNames = new ArrayList<>();
    /** Last names of the teachers, in the order of the abbreviations. */
    public List<String> teacherLastnames = new ArrayList<>();
    /** Teachers as configured for display (teacherDisplay). */
    public List<String> shownTeachers = new ArrayList<>();
    /** Rooms of the lesson. */
    public List<String> rooms = new ArrayList<>();
    /** lesson, event or unknown */
    public String kind = "lesson";
    /** scheduled, changed, cancelled */
    public String status = STATUS_SCHEDULED;
    /** cancellation, subject, teacher, room, special */
    public List<String> changes = new ArrayList<>();
    /** Notes of the school about the lesson, e.g. the reason of a change. */
    public List<String> notes = new ArrayList<>();
    /** The lesson as planned, for substitutions and cancellations. */
    public @Nullable Original original;
    /** Type of the entry as delivered by Schulmanager. */
    public String sourceType = "";

    /** The lesson as originally planned before a change. */
    public static class Original {
        /** Subject abbreviation as planned. */
        public String subject = "";
        /** Official subject name as planned. */
        public String subjectFull = "";
        /** Course name as planned, see Lesson#courseLabel. */
        public String courseLabel = "";
        /** Teacher abbreviations as planned. */
        public List<String> teachers = new ArrayList<>();
        /** Full teacher names as planned. */
        public List<String> teacherNames = new ArrayList<>();
        /** Teacher last names as planned. */
        public List<String> teacherLastnames = new ArrayList<>();
        /** Teachers as shown. */
        public List<String> shownTeachers = new ArrayList<>();
        /** Subject as shown. */
        public String shownSubject = "";
        /** Rooms as planned. */
        public List<String> rooms = new ArrayList<>();
        /** Class or course group as planned. */
        public @Nullable String group;
    }

    /**
     * Sets the shown teacher and subject names, with own names per subject or course.
     *
     * @param teacherMode one of the TEACHER_ values
     * @param subjectMode one of the SUBJECT_ values
     * @param names own names from the configuration
     */
    public void applyDisplay(String teacherMode, String subjectMode, SubjectNames names) {
        applyTeacherDisplay(teacherMode);
        shownSubject = shown(names, subjectMode, subject, subjectFull, courseLabel);
        Original o = original;
        if (o != null) {
            o.shownSubject = shown(names, subjectMode, o.subject, o.subjectFull, o.courseLabel);
        }
    }

    /**
     * Own name for the course (subjectNames, key = course name), the school's course name, own name for the subject,
     * or the subject as configured - in this order.
     */
    private static String shown(SubjectNames names, String mode, String abbr, String full, String course) {
        if (!course.isEmpty()) {
            String ownCourse = names.lookup(course, null);
            return ownCourse != null ? ownCourse : course;
        }
        String own = names.lookup(abbr, full);
        return own != null ? own : subjectText(mode, abbr, full);
    }

    private static String subjectText(String mode, String abbr, String full) {
        if (SUBJECT_NAME.equals(mode)) {
            return full.isEmpty() ? abbr : full;
        }
        return abbr.isEmpty() ? full : abbr;
    }

    /**
     * Sets the shown teacher names.
     *
     * @param mode one of the TEACHER_ values
     */
    public void applyTeacherDisplay(String mode) {
        shownTeachers = pick(mode, teachers, teacherNames, teacherLastnames);
        Original o = original;
        if (o != null) {
            o.shownTeachers = pick(mode, o.teachers, o.teacherNames, o.teacherLastnames);
        }
    }

    private static List<String> pick(String mode, List<String> abbr, List<String> names, List<String> last) {
        List<String> chosen = TEACHER_NAME.equals(mode) ? names : TEACHER_LASTNAME.equals(mode) ? last : abbr;
        return new ArrayList<>(chosen.size() == abbr.size() ? chosen : abbr);
    }

    /** "Anna Becker (Bec)" for each teacher; just the abbreviation if no name is known. */
    public static String fullTeacherText(List<String> abbr, List<String> names) {
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < abbr.size(); i++) {
            String n = i < names.size() ? names.get(i) : abbr.get(i);
            parts.add(n.equals(abbr.get(i)) ? n : n + " (" + abbr.get(i) + ")");
        }
        return String.join(", ", parts);
    }

    /** @return true if the lesson is cancelled */
    public boolean isCancelled() {
        return STATUS_CANCELLED.equals(status);
    }

    /** @return true for a substitution, room change or cancellation */
    public boolean isChanged() {
        return !STATUS_SCHEDULED.equals(status) || !changes.isEmpty();
    }

    /** Short German description of the change, e.g. "Entfall", "Vertretung (Hof)", "Raum 204". */
    public String describeChange() {
        if (isCancelled()) {
            return "Entfall";
        }
        List<String> parts = new ArrayList<>();
        if (changes.contains("special")) {
            parts.add("Sonderstunde");
        }
        Original o = original;
        if (changes.contains("subject") && o != null) {
            parts.add("statt " + (o.shownSubject.isEmpty() ? o.subject : o.shownSubject));
        }
        if (changes.contains("teacher")) {
            parts.add("Vertretung" + (shownTeachers.isEmpty() ? "" : " (" + String.join(", ", shownTeachers) + ")"));
        }
        if (changes.contains("room")) {
            parts.add("Raum " + String.join(", ", rooms));
        }
        if (parts.isEmpty() && !STATUS_SCHEDULED.equals(status)) {
            parts.add("Geändert");
        }
        return String.join(", ", parts);
    }

    /** One line, e.g. "3. Std 09:45 M (Bec) R 204 – Vertretung (Hof)". */
    public String toLine() {
        StringBuilder sb = new StringBuilder();
        if (!period.isEmpty()) {
            sb.append(period).append(". Std");
        }
        LocalTime s = start;
        if (s != null) {
            sb.append(sb.length() > 0 ? " " : "").append(s.toString());
        }
        String subj = !shownSubject.isEmpty() ? shownSubject : subject.isEmpty() ? subjectFull : subject;
        sb.append(sb.length() > 0 ? " " : "").append(subj);
        if (!shownTeachers.isEmpty()) {
            sb.append(" (").append(String.join(", ", shownTeachers)).append(")");
        }
        if (!rooms.isEmpty()) {
            sb.append(" R ").append(String.join(", ", rooms));
        }
        String change = describeChange();
        if (!change.isEmpty()) {
            sb.append(" – ").append(change);
        }
        if (!notes.isEmpty()) {
            sb.append(" – ").append(String.join("; ", notes));
        }
        return sb.toString();
    }
}
