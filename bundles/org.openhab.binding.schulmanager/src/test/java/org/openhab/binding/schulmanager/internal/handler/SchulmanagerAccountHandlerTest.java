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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openhab.binding.schulmanager.internal.SchulmanagerBindingConstants;
import org.openhab.binding.schulmanager.internal.api.SchulmanagerClient;
import org.openhab.binding.schulmanager.internal.api.SchulmanagerException;
import org.openhab.core.config.core.Configuration;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.ThingUID;
import org.openhab.core.thing.binding.ThingHandlerCallback;

/**
 * Tests the lifecycle of {@link SchulmanagerAccountHandler}. Mockito has no null annotations, hence the suppression.
 *
 * @author Simon Scherer - Initial contribution
 */
@NonNullByDefault
@SuppressWarnings("null")
public class SchulmanagerAccountHandlerTest {

    private static final long WAIT_SECONDS = 20;
    private static final long RETRY_SECONDS = 1;

    private final Bridge bridge = mock(Bridge.class);
    private final ThingHandlerCallback callback = mock(ThingHandlerCallback.class);
    private final SchulmanagerClient client = mock(SchulmanagerClient.class);
    private final Semaphore logins = new Semaphore(0);

    private final SchulmanagerAccountHandler handler = new SchulmanagerAccountHandler(bridge,
            (username, password, userId, userDevice, twoFactorCode) -> client, () -> ZoneId.of("Europe/Berlin"),
            mock(DeviceStore.class), RETRY_SECONDS);

    @BeforeEach
    public void setUp() {
        when(bridge.getUID()).thenReturn(new ThingUID(SchulmanagerBindingConstants.THING_TYPE_ACCOUNT, "test"));
        when(bridge.getConfiguration())
                .thenReturn(new Configuration(Map.of("username", "user@example.org", "password", "secret")));
        handler.setCallback(callback);
    }

    @AfterEach
    public void tearDown() {
        handler.dispose();
    }

    @Test
    public void whenLoginFailsThenItIsRetried() throws Exception {
        doAnswer(i -> {
            logins.release();
            throw new SchulmanagerException("no connection");
        }).when(client).login();

        handler.initialize();

        assertTrue(logins.tryAcquire(2, WAIT_SECONDS, TimeUnit.SECONDS));
        verify(callback, atLeastOnce()).statusUpdated(eq(bridge), argThat(s -> s.getStatus() == ThingStatus.OFFLINE
                && s.getStatusDetail() == ThingStatusDetail.COMMUNICATION_ERROR));
    }

    @Test
    public void whenDisposedDuringLoginThenItIsNotRetried() throws Exception {
        CountDownLatch finished = new CountDownLatch(1);
        doAnswer(i -> {
            logins.release();
            try {
                new CountDownLatch(1).await(WAIT_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                // like the HTTP client, which reports the interruption as failed request
            }
            finished.countDown();
            throw new SchulmanagerException("Interrupted");
        }).when(client).login();
        handler.initialize();
        assertTrue(logins.tryAcquire(WAIT_SECONDS, TimeUnit.SECONDS));

        handler.dispose();

        assertTrue(finished.await(WAIT_SECONDS, TimeUnit.SECONDS));
        assertFalse(logins.tryAcquire(RETRY_SECONDS * 4, TimeUnit.SECONDS));
        verify(callback, never()).statusUpdated(eq(bridge), argThat(s -> s.getStatus() == ThingStatus.OFFLINE));
    }
}
