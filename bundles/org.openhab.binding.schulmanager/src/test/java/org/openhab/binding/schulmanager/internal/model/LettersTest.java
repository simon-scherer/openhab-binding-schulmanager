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
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;
import org.openhab.binding.schulmanager.internal.model.Letters.Letter;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Tests {@link Letters} with invented data in the format of Schulmanager.
 *
 * @author Simon Scherer - Initial contribution
 */
@NonNullByDefault
public class LettersTest {

    private static final String LIST = """
            [{"id":1,"title":"Wandertag","sentDate":"2026-11-02T09:00:00.000Z","answerDeadline":"2026-11-06T22:00:00.000Z",
              "studentStatuses":[{"studentId":7,"readTimestamp":"2026-11-02T10:00:00.000Z"}]},
             {"id":2,"title":"Elternabend","sentDate":"2026-11-08T09:12:00.000Z",
              "studentStatuses":[{"studentId":7,"readTimestamp":null}]}]""";

    private static List<Letter> letters() {
        return Letters.parseList(JsonParser.parseString(LIST).getAsJsonArray(), ZoneId.of("Europe/Berlin"));
    }

    private static JsonObject widgetEntry(int index, Map<String, JsonObject> details) {
        return Letters.widget(letters(), details, Map.of("7", "Max"), LocalDate.of(2026, 11, 9))
                .getAsJsonArray("letters").get(index).getAsJsonObject();
    }

    @Test
    public void whenListIsParsedThenTheNewestComesFirstWithItsReadState() {
        List<Letter> letters = letters();

        assertEquals(List.of("2", "1"), letters.stream().map(l -> l.id).toList());
        assertTrue(letters.get(0).unread);
        assertFalse(letters.get(1).unread);
    }

    @Test
    public void whenDeadlineIsOverThenItIsMarked() {
        assertTrue(widgetEntry(1, Map.of()).get("dlx").getAsBoolean());
    }

    @Test
    public void whenTextIsMissingThenTheEntryIsPending() {
        assertTrue(widgetEntry(0, Map.of()).get("pending").getAsBoolean());
    }

    @Test
    public void whenDetailsAreLoadedThenTextAndAttachmentsAreShown() {
        JsonObject detail = JsonParser.parseString(
                """
                        {"text":"<p>Hallo</p>","attachments":[{"file":"[1,\\"letters\\",\\"application/pdf\\",\\"Info.pdf\\"]"}]}""")
                .getAsJsonObject();

        JsonObject entry = widgetEntry(0, Map.of("2", detail));

        assertFalse(entry.get("pending").getAsBoolean());
        assertEquals("Hallo", entry.get("txt").getAsString());
        assertEquals("Info.pdf", entry.getAsJsonArray("att").get(0).getAsString());
    }
}
