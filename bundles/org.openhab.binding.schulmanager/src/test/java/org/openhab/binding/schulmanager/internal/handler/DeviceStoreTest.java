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
package org.openhab.binding.schulmanager.internal.handler;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openhab.core.test.storage.VolatileStorage;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Tests {@link DeviceStore}, in particular the takeover of the file of earlier versions.
 *
 * @author Simon Scherer - Initial contribution
 */
@NonNullByDefault
public class DeviceStoreTest {

    private static final String THING_UID = "schulmanager:account:test";
    private static final JsonObject DEVICE = JsonParser.parseString("{\"userId\":1,\"key\":\"abc\"}").getAsJsonObject();

    private final VolatileStorage<String> storage = new VolatileStorage<>();
    private @TempDir @Nullable Path folder;

    private Path folder() {
        Path path = folder;
        if (path == null) {
            throw new IllegalStateException("no temporary folder");
        }
        return path;
    }

    private DeviceStore store() {
        return new DeviceStore(storage, THING_UID, folder());
    }

    private Path writeLegacyFile(String content) throws IOException {
        return Files.writeString(folder().resolve("schulmanager_account_test.json"), content);
    }

    @Test
    public void whenNothingIsStoredThenTheListIsEmpty() {
        assertTrue(store().load().isEmpty());
    }

    @Test
    public void whenSavedThenDevicesAreLoadedAgain() {
        store().save(List.of(DEVICE));

        assertEquals(List.of(DEVICE), store().load());
    }

    @Test
    public void whenOnlyTheFormerFileExistsThenItIsTakenOver() throws IOException {
        Path file = writeLegacyFile("{\"devices\":[" + DEVICE + "]}");

        assertEquals(List.of(DEVICE), store().load());
        assertTrue(Files.exists(file), "kept until the storage was read back");

        assertEquals(List.of(DEVICE), store().load());
        assertFalse(Files.exists(file));
    }

    @Test
    public void whenTheContentIsInvalidThenTheListIsEmpty() throws IOException {
        writeLegacyFile("{broken");

        assertTrue(store().load().isEmpty());
    }

    @Test
    public void whenDeletedThenNothingIsLeft() throws IOException {
        Path file = writeLegacyFile("{\"devices\":[" + DEVICE + "]}");
        DeviceStore store = store();
        store.load();

        store.delete();

        assertFalse(Files.exists(file));
        assertFalse(storage.containsKey(THING_UID));
    }
}
