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

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

/**
 * User defined display names per subject, configured as {@code "Ev=Religion, Swd=Sport"}.
 * The key may be the subject abbreviation (Ev) or the official name (Evangelische Religionslehre), case does not
 * matter. Entries are separated by comma, semicolon or line break.
 *
 * @author Simon Scherer - Initial contribution
 */
@NonNullByDefault
public final class SubjectNames {

    /** No own names. */
    public static final SubjectNames NONE = new SubjectNames(Map.of());

    private final Map<String, String> names;
    /** official name -> abbreviation, learned from the timetable (homework often carries only the name) */
    private final Map<String, String> abbreviations = new ConcurrentHashMap<>();

    private SubjectNames(Map<String, String> names) {
        this.names = names;
    }

    /** Remember which abbreviation belongs to an official subject name. */
    public void learn(@Nullable String abbreviation, @Nullable String fullName) {
        if (names.isEmpty() || abbreviation == null || abbreviation.isEmpty() || fullName == null
                || fullName.isEmpty()) {
            return;
        }
        abbreviations.put(fullName.trim().toLowerCase(Locale.ROOT), abbreviation.trim());
    }

    /**
     * Reads the configuration, e.g. "Ev=Religion, Swd=Sport".
     *
     * @param config the configured text, may be null or empty
     * @return the names
     */
    public static SubjectNames parse(@Nullable String config) {
        if (config == null || config.isBlank()) {
            return NONE;
        }
        Map<String, String> map = new HashMap<>();
        for (String entry : config.split("[,;\\n]")) {
            int eq = entry.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = entry.substring(0, eq).trim();
            String value = entry.substring(eq + 1).trim();
            if (!key.isEmpty() && !value.isEmpty()) {
                map.put(key.toLowerCase(Locale.ROOT), value);
            }
        }
        return map.isEmpty() ? NONE : new SubjectNames(map);
    }

    /** The configured name for this subject (abbreviation is checked first), or null. */
    public @Nullable String lookup(@Nullable String abbreviation, @Nullable String fullName) {
        if (names.isEmpty()) {
            return null;
        }
        String v = abbreviation == null || abbreviation.isEmpty() ? null
                : names.get(abbreviation.trim().toLowerCase(Locale.ROOT));
        if (v == null && fullName != null && !fullName.isEmpty()) {
            String key = fullName.trim().toLowerCase(Locale.ROOT);
            v = names.get(key);
            String learned = abbreviations.get(key);
            if (v == null && learned != null) {
                v = names.get(learned.toLowerCase(Locale.ROOT));
            }
        }
        return v;
    }

    /** @return the number of configured names */
    public int size() {
        return names.size();
    }
}
