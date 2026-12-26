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
package org.openhab.binding.schulmanager.internal.api;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jetty.client.HttpClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openhab.binding.schulmanager.internal.api.SchulmanagerException.AuthException;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Tests the HTTP communication of {@link SchulmanagerClient} with a real Jetty client against a local server.
 * All data is invented.
 *
 * @author Simon Scherer - Initial contribution
 */
@NonNullByDefault
public class SchulmanagerClientTest {

    private static final String LOGIN_OK = "{\"jwt\":\"token-1\",\"user\":{\"id\":1,\"institutionId\":2,"
            + "\"associatedParents\":[{\"student\":{\"id\":3,\"firstname\":\"Jörg\",\"lastname\":\"Müßig\",\"classId\":4}}]}}";

    private final HttpClient http = new HttpClient();
    private final HttpServer server;
    private final AtomicInteger logins = new AtomicInteger();
    private final AtomicInteger calls = new AtomicInteger();
    private final List<String> authorization = new CopyOnWriteArrayList<>();
    private final List<String> loginBodies = new CopyOnWriteArrayList<>();

    private volatile int loginStatus = 200;
    private volatile int rejectedCalls = 0;
    private volatile String callData = "\"ok\"";

    public SchulmanagerClientTest() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    }

    @BeforeEach
    public void setUp() throws Exception {
        server.createContext("/", e -> answer(e, 200, "<html></html>"));
        server.createContext("/api/login", e -> {
            logins.incrementAndGet();
            loginBodies.add(new String(e.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            answer(e, loginStatus, loginStatus == 200 ? LOGIN_OK : "Unauthorized");
        });
        server.createContext("/api/calls", e -> {
            authorization.add(String.valueOf(e.getRequestHeaders().getFirst("Authorization")));
            boolean reject = calls.incrementAndGet() <= rejectedCalls;
            answer(e, reject ? 401 : 200,
                    reject ? "Unauthorized" : "{\"results\":[{\"status\":200,\"data\":" + callData + "}]}");
        });
        server.start();
        http.start();
    }

    @AfterEach
    public void tearDown() throws Exception {
        http.stop();
        server.stop(0);
    }

    /** Like Schulmanager: no charset in the content type and no WWW-Authenticate header with 401. */
    private static void answer(HttpExchange exchange, int status, String text) throws IOException {
        try (exchange) {
            exchange.getRequestBody().readAllBytes();
            byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }

    private SchulmanagerClient client() {
        String base = "http://" + server.getAddress().getAddress().getHostAddress() + ":"
                + server.getAddress().getPort();
        return new SchulmanagerClient(http, base, "user@example.org", "pässword", null, null, null, null);
    }

    private static JsonArray anyRequest() {
        JsonArray requests = new JsonArray();
        requests.add(SchulmanagerClient.request("schedules", "get-class-hours", null));
        return requests;
    }

    @Test
    public void loginSendsAndReadsUtf8() throws SchulmanagerException {
        SchulmanagerClient client = client();
        client.login();
        assertTrue(client.hasToken());
        assertEquals("Jörg", client.getStudents().get(0).firstname);
        JsonObject sent = JsonParser.parseString(loginBodies.get(0)).getAsJsonObject();
        assertEquals("pässword", sent.get("password").getAsString());
    }

    @Test
    public void rejectedLoginIsAnAuthException() {
        loginStatus = 401;
        assertThrows(AuthException.class, () -> client().login());
    }

    @Test
    public void expiredSessionLogsInAgain() throws SchulmanagerException {
        rejectedCalls = 1;
        JsonArray results = client().calls(anyRequest());
        assertEquals(1, results.size());
        assertEquals(2, logins.get());
        assertEquals(List.of("Bearer token-1", "Bearer token-1"), authorization);
    }

    @Test
    public void responsesLargerThanTheDefaultBufferAreRead() throws SchulmanagerException {
        int length = 5 * 1024 * 1024;
        callData = "\"" + "x".repeat(length) + "\"";
        JsonArray results = client().calls(anyRequest());
        assertEquals(length, results.get(0).getAsJsonObject().get("data").getAsString().length());
    }

    @Test
    public void unreachableServerIsASchulmanagerException() {
        SchulmanagerClient client = client();
        server.stop(0);
        SchulmanagerException e = assertThrows(SchulmanagerException.class, client::login);
        assertFalse(e instanceof AuthException);
    }
}
