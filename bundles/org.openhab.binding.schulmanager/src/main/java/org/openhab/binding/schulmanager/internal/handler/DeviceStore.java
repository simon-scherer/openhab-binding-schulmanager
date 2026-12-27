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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.openhab.core.OpenHAB;
import org.openhab.core.storage.Storage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/**
 * Keeps the remembered two-factor devices of an account in the storage of openHAB, so they survive restarts also for
 * things defined in .things files (whose configuration the binding cannot change).
 * Up to version 3.0.0 they were kept in a file in $OPENHAB_USERDATA/schulmanager, which is taken over once.
 *
 * @author Simon Scherer - Initial contribution
 */
@NonNullByDefault
public class DeviceStore {

    private final Logger logger = LoggerFactory.getLogger(DeviceStore.class);
    private final Storage<String> storage;
    private final String key;
    private final Path legacyFile;

    /**
     * @param storage storage of the binding
     * @param thingUid UID of the bridge, the key in the storage
     */
    public DeviceStore(Storage<String> storage, String thingUid) {
        this(storage, thingUid, Path.of(OpenHAB.getUserDataFolder(), "schulmanager"));
    }

    /** With another folder of the former files, for tests. */
    DeviceStore(Storage<String> storage, String thingUid, Path legacyFolder) {
        this.storage = storage;
        this.key = thingUid;
        this.legacyFile = legacyFolder.resolve(thingUid.replaceAll("[^A-Za-z0-9_.-]", "_") + ".json");
    }

    /** @return the remembered devices, an empty list if there are none */
    public synchronized List<JsonObject> load() {
        String stored = storage.get(key);
        if (stored != null) {
            // the storage writes with a delay, so the former file is deleted only when the entry was read back
            deleteLegacyFile();
            return parse(stored);
        }
        List<JsonObject> devices = loadLegacyFile();
        if (!devices.isEmpty()) {
            save(devices);
            logger.debug("Remembered two-factor devices taken over from {}", legacyFile);
        }
        return devices;
    }

    /**
     * Saves the remembered devices.
     *
     * @param devices the devices, one per school account
     */
    public synchronized void save(List<JsonObject> devices) {
        JsonArray array = new JsonArray();
        devices.forEach(array::add);
        storage.put(key, array.toString());
    }

    /** Deletes the remembered devices, used when the bridge is removed. */
    public synchronized void delete() {
        storage.remove(key);
        deleteLegacyFile();
    }

    private List<JsonObject> parse(String json) {
        List<JsonObject> devices = new ArrayList<>();
        try {
            JsonElement root = JsonParser.parseString(json);
            // the former file wrapped the list in an object
            JsonElement list = root.isJsonObject() ? root.getAsJsonObject().get("devices") : root;
            if (list != null && list.isJsonArray()) {
                for (JsonElement e : list.getAsJsonArray()) {
                    if (e.isJsonObject()) {
                        devices.add(e.getAsJsonObject());
                    }
                }
            }
        } catch (JsonParseException e) {
            logger.warn("Cannot read the remembered two-factor devices of {}", key);
        }
        return devices;
    }

    private List<JsonObject> loadLegacyFile() {
        if (!Files.exists(legacyFile)) {
            return new ArrayList<>();
        }
        try {
            return parse(Files.readString(legacyFile, StandardCharsets.UTF_8));
        } catch (IOException e) {
            logger.warn("Cannot read the remembered two-factor devices ({}): {}", legacyFile, e.getMessage());
            return new ArrayList<>();
        }
    }

    private void deleteLegacyFile() {
        try {
            if (Files.deleteIfExists(legacyFile)) {
                logger.debug("Deleted {}, its content is in the openHAB storage", legacyFile);
            }
        } catch (IOException e) {
            logger.debug("Cannot delete {}: {}", legacyFile, e.getMessage());
        }
    }
}
