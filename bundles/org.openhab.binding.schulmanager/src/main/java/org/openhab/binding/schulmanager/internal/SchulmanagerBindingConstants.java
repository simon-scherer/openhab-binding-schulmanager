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
package org.openhab.binding.schulmanager.internal;

import java.util.Set;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.openhab.core.thing.ThingTypeUID;

/**
 * Constants of the Schulmanager binding: thing types, channel groups, channel IDs and properties.
 *
 * @author Simon Scherer - Initial contribution
 */
@NonNullByDefault
public final class SchulmanagerBindingConstants {

    /** ID of this binding. */
    public static final String BINDING_ID = "schulmanager";

    /** Bridge for one Schulmanager login. */
    public static final ThingTypeUID THING_TYPE_ACCOUNT = new ThingTypeUID(BINDING_ID, "account");
    /** One child of an account. */
    public static final ThingTypeUID THING_TYPE_STUDENT = new ThingTypeUID(BINDING_ID, "student");
    /** All thing types this binding creates handlers for. */
    public static final Set<ThingTypeUID> SUPPORTED_THING_TYPES = Set.of(THING_TYPE_ACCOUNT, THING_TYPE_STUDENT);

    // ------------------------------------------------------------------ account (bridge) channels

    /** Number of unread parent letters. */
    public static final String CH_LETTERS_UNREAD = "letters-unread";
    /** Titles of the unread parent letters, one per line. */
    public static final String CH_LETTERS_LIST = "letters-list";
    /** Latest parent letters with text, JSON for the widget sm_elternbriefe. */
    public static final String CH_LETTERS_WIDGET = "letters-widget";
    /** Number of unread messenger messages. */
    public static final String CH_MESSAGES_UNREAD = "messages-unread";
    /** Time of the last successful update of the account. */
    public static final String CH_LAST_UPDATE = "last-update";

    // ------------------------------------------------------------------ student channel groups

    /** Channel group of the timetable. */
    public static final String GROUP_SCHEDULE = "schedule";
    /** Channel group of exams and school events. */
    public static final String GROUP_EXAMS = "exams";
    /** Channel group of the homework. */
    public static final String GROUP_HOMEWORK = "homework";
    /** Channel group with general information. */
    public static final String GROUP_INFO = "info";

    // ------------------------------------------------------------------ group schedule

    /** Timetable of today as text. */
    public static final String CH_TODAY = "today";
    /** Timetable of tomorrow as text. */
    public static final String CH_TOMORROW = "tomorrow";
    /** Timetable of the next day with lessons as text. */
    public static final String CH_NEXT_DAY = "next-day";
    /** Date of the next day with lessons. */
    public static final String CH_NEXT_DAY_DATE = "next-day-date";
    /** Current lesson, break or "Kein Unterricht". */
    public static final String CH_CURRENT_LESSON = "current-lesson";
    /** Next lesson of today. */
    public static final String CH_NEXT_LESSON = "next-lesson";
    /** Number of substitutions, cancellations and room changes today. */
    public static final String CH_CHANGES_TODAY = "changes-today";
    /** Number of changes tomorrow. */
    public static final String CH_CHANGES_TOMORROW = "changes-tomorrow";
    /** Changes of today and tomorrow as text. */
    public static final String CH_CHANGES_SUMMARY = "changes-summary";
    /** Start of the first lesson today. */
    public static final String CH_FIRST_LESSON_TODAY = "first-lesson-today";
    /** End of the last lesson today. */
    public static final String CH_LAST_LESSON_TODAY = "last-lesson-today";
    /** Start of the first lesson of the next school day. */
    public static final String CH_FIRST_LESSON_NEXT_DAY = "first-lesson-next-day";
    /** Complete timetable as JSON. */
    public static final String CH_SCHEDULE_JSON = "json";
    /** Trigger channel, fires when the changes from today on change. */
    public static final String CH_SCHEDULE_CHANGED = "changed";

    // ------------------------------------------------------------------ group exams

    /** Next exam as text. */
    public static final String CH_EXAM_NEXT = "next";
    /** Date of the next exam. */
    public static final String CH_EXAM_NEXT_DATE = "next-date";
    /** Days until the next exam. */
    public static final String CH_EXAM_DAYS_UNTIL = "days-until-next";
    /** Number of exams in the next 14 days. */
    public static final String CH_EXAM_COUNT_14 = "count-next-14-days";
    /** Upcoming exams, one per line. */
    public static final String CH_EXAM_LIST = "list";
    /** Next school event as text. */
    public static final String CH_EXAM_NEXT_EVENT = "next-school-event";
    /** Date of the next school event. */
    public static final String CH_EXAM_NEXT_EVENT_DATE = "next-school-event-date";
    /** Exams and school events as JSON. */
    public static final String CH_EXAM_JSON = "json";
    /** Trigger channel, fires with the text of a new exam. */
    public static final String CH_EXAM_NEW = "new";

    // ------------------------------------------------------------------ group homework

    /** Latest homework as text. */
    public static final String CH_HW_LATEST = "latest";
    /** Date of the latest homework. */
    public static final String CH_HW_LATEST_DATE = "latest-date";
    /** Number of homework entries of the last 7 days. */
    public static final String CH_HW_COUNT_RECENT = "count-recent";
    /** Homework of the last 14 days, one per line. */
    public static final String CH_HW_LIST = "list";
    /** Homework as JSON. */
    public static final String CH_HW_JSON = "json";
    /** Trigger channel, fires with the text of new homework. */
    public static final String CH_HW_NEW = "new";

    // ------------------------------------------------------------------ group info

    /** Time of the last successful update of the student. */
    public static final String CH_INFO_LAST_UPDATE = "last-update";
    /** Name of the school. */
    public static final String CH_INFO_SCHOOL = "school";

    /** Prepared JSON for the Main UI widgets, in the groups schedule, exams and homework. */
    public static final String CH_WIDGET = "widget";

    // ------------------------------------------------------------------ account (bridge) properties

    /** Students of the account: ID, name and school. */
    public static final String PROPERTY_STUDENTS = "students";
    /** Number of schools the account is logged in to. */
    public static final String PROPERTY_SCHOOLS = "schools";
    /** Whether a device for the two-factor login is remembered. */
    public static final String PROPERTY_TWO_FACTOR_DEVICE = "twoFactorDevice";

    private SchulmanagerBindingConstants() {
    }
}
