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

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;
import org.openhab.binding.schulmanager.internal.model.DataParser.Schedule;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

/**
 * Tests {@link DataParser} with invented data in the format of Schulmanager.
 *
 * @author Simon Scherer - Initial contribution
 */
@NonNullByDefault
public class DataParserTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Berlin");
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 9);
    private static final String CLASS_HOURS = """
            [{"id":2,"number":"2","from":"08:45:00","until":"09:30:00"},
             {"id":1,"number":"1","from":"08:00:00","until":"08:45:00"}]""";
    private static final String MATHS = """
            {"lessonId":10,"subject":{"abbreviation":"M","name":"Mathematik"},"room":{"name":"A1"},
             "teachers":[{"abbreviation":"Mus","firstname":"Erika","lastname":"Muster"}]}""";
    private static final String MATHS_SUBSTITUTE = """
            {"lessonId":10,"subject":{"abbreviation":"M","name":"Mathematik"},"room":{"name":"B2"},
             "teachers":[{"abbreviation":"Bsp","firstname":"Max","lastname":"Beispiel"}]}""";

    private static JsonElement json(String text) {
        return JsonParser.parseString(text);
    }

    private static Schedule schedule(String lessons) {
        return DataParser.parseSchedule(json(lessons), json(CLASS_HOURS), MONDAY, MONDAY.plusDays(4),
                Lesson.TEACHER_LASTNAME, Lesson.SUBJECT_NAME, SubjectNames.NONE);
    }

    private static Lesson onlyLesson(String entry) {
        List<Lesson> lessons = schedule("[" + entry + "]").lessonsOn(MONDAY);
        assertEquals(1, lessons.size());
        return lessons.get(0);
    }

    @Test
    public void whenLessonIsRegularThenAllValuesAreRead() {
        Lesson lesson = onlyLesson("{\"type\":\"regularLesson\",\"date\":\"2026-11-09\",\"classHour\":{\"id\":1,"
                + "\"number\":\"1\"},\"actualLesson\":" + MATHS + "}");

        assertEquals("2026-11-09-10", lesson.id);
        assertEquals("1", lesson.period);
        assertEquals(LocalTime.of(8, 0), lesson.start);
        assertEquals(LocalTime.of(8, 45), lesson.end);
        assertEquals("Mathematik", lesson.shownSubject);
        assertEquals(List.of("Muster"), lesson.shownTeachers);
        assertEquals(List.of("A1"), lesson.rooms);
        assertEquals(Lesson.STATUS_SCHEDULED, lesson.status);
        assertTrue(lesson.changes.isEmpty());
    }

    @Test
    public void whenLessonIsSubstitutedThenChangesAreNamed() {
        Lesson lesson = onlyLesson("{\"type\":\"changedLesson\",\"date\":\"2026-11-09\",\"classHour\":{\"id\":1,"
                + "\"number\":\"1\"},\"actualLesson\":" + MATHS_SUBSTITUTE + ",\"originalLessons\":[" + MATHS + "]}");

        assertEquals(Lesson.STATUS_CHANGED, lesson.status);
        assertEquals(List.of("teacher", "room"), lesson.changes);
        assertEquals(List.of("Beispiel"), lesson.shownTeachers);
    }

    @Test
    public void whenLessonIsCancelledThenTheOriginalSubjectIsKept() {
        Lesson lesson = onlyLesson("{\"type\":\"cancelledLesson\",\"date\":\"2026-11-09\",\"classHour\":{\"id\":1,"
                + "\"number\":\"1\"},\"originalLessons\":[" + MATHS + "]}");

        assertTrue(lesson.isCancelled());
        assertEquals("Mathematik", lesson.subjectFull);
        assertTrue(lesson.rooms.isEmpty());
    }

    @Test
    public void whenCourseIsSplitAcrossRoomsThenItIsOneLesson() {
        String start = "{\"type\":\"regularLesson\",\"date\":\"2026-11-09\",\"classHour\":{\"id\":1,\"number\":\"1\"},"
                + "\"actualLesson\":";
        List<Lesson> lessons = schedule("[" + start + MATHS + "}," + start + MATHS.replace("\"A1\"", "\"A2\"") + "}]")
                .lessonsOn(MONDAY);

        assertEquals(1, lessons.size());
        assertEquals(List.of("A1", "A2"), lessons.get(0).rooms);
    }

    @Test
    public void whenLessonsAreUnsortedThenTheyAreSortedByTime() {
        String second = "{\"type\":\"regularLesson\",\"date\":\"2026-11-09\",\"classHour\":{\"id\":2,\"number\":\"2\"},"
                + "\"actualLesson\":" + MATHS.replace("10", "11") + "}";
        String first = "{\"type\":\"regularLesson\",\"date\":\"2026-11-09\",\"classHour\":{\"id\":1,\"number\":\"1\"},"
                + "\"actualLesson\":" + MATHS + "}";

        Schedule schedule = schedule("[" + second + "," + first + "]");

        assertEquals(List.of("1", "2"), schedule.lessonsOn(MONDAY).stream().map(l -> l.period).toList());
        assertEquals(List.of("1", "2"), schedule.periods.stream().map(p -> p.number).toList());
    }

    @Test
    public void whenDataIsUnexpectedThenTheScheduleIsEmpty() {
        for (String data : List.of("[]", "{}", "null", "[null,1,\"x\"]")) {
            assertTrue(schedule(data).lessonsOn(MONDAY).isEmpty(), data);
        }
    }

    @Test
    public void whenExamSpansPeriodsThenBothAreShown() {
        List<Exam> exams = DataParser.parseExams(json("""
                [{"id":5,"date":"2026-11-13","type":{"name":"Schulaufgabe"},
                  "subject":{"abbreviation":"E","name":"Englisch"},
                  "startClassHour":{"number":"1","from":"08:00:00","until":"08:45:00"},
                  "endClassHour":{"number":"2","from":"08:45:00","until":"09:30:00"}}]"""), null, ZONE,
                SubjectNames.NONE, null, null);

        assertEquals(1, exams.size());
        Exam exam = exams.get(0);
        assertEquals("Englisch", exam.subject);
        assertEquals("1–2", exam.period);
        assertEquals(LocalTime.of(9, 30), exam.end);
        assertFalse(exam.schoolEvent);
    }

    @Test
    public void whenEventsComeFromTheCalendarThenTimesAreLocalAndTheEndDayIsInclusive() {
        List<Exam> events = DataParser.parseExams(null, null, ZONE, SubjectNames.NONE, json("""
                {"nonRecurringEvents":[
                  {"id":1,"summary":"Elternabend","start":"2026-11-17T18:00:00.000Z","end":"2026-11-17T19:00:00.000Z"},
                  {"id":2,"summary":"Ferien","categoryId":-1,"allDay":true,
                   "start":"2026-12-24T00:00:00.000Z","end":"2027-01-09T00:00:00.000Z"}]}"""), null);

        assertEquals(2, events.size());
        assertEquals(LocalTime.of(19, 0), events.get(0).start);
        assertTrue(events.get(1).holiday);
        assertEquals(LocalDate.of(2026, 12, 24), events.get(1).date);
        assertEquals(LocalDate.of(2027, 1, 8), events.get(1).endDate);
    }

    @Test
    public void whenHomeworkIsParsedThenTheNewestComesFirst() {
        List<Homework> homework = DataParser.parseHomework(json("""
                [{"date":"2026-11-09","subject":"Deutsch","homework":"Seite 1"},
                 {"date":"2026-11-10","subject":{"name":"Latein"},"homework":"Seite 2"},
                 {"date":"2026-11-11"}]""").getAsJsonArray(), SubjectNames.NONE);

        assertEquals(List.of("Latein", "Deutsch"), homework.stream().map(h -> h.subject).toList());
    }

    @Test
    public void whenTextContainsHtmlThenItIsPlainText() {
        assertEquals("Grüße\nab & zu", DataParser.plainText("<p>Gr&uuml;&szlig;e<br/>ab &amp; zu</p>"));
    }

    @Test
    public void whenAbbreviationIsUnknownThenItStays() {
        assertEquals("Muster/Xyz", DataParser.mapAbbreviations("Mus/Xyz", Map.of("Mus", "Muster")));
    }
}
