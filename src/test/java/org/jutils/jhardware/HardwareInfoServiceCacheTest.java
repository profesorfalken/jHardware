/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.jutils.jhardware;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.jutils.jhardware.info.InfoType;
import org.jutils.jhardware.util.FakeCommandRunner;
import org.jutils.jhardware.util.OsFamily;

class HardwareInfoServiceCacheTest {

    @Test
    void invalidatingOneTypeKeepsOtherCachedEntries() {
        HardwareInfoService service = new HardwareInfoService(OsFamily.LINUX,
                FakeCommandRunner.failure("unused"),
                CachePolicy.ttl(Duration.ofSeconds(30)));

        Object first = service.getMemoryInfo();
        service.invalidate(InfoType.DISPLAY);
        Object second = service.getMemoryInfo();

        assertSame(first, second);
    }

    @Test
    void invalidatingDisplayAlsoInvalidatesGraphicsCard() {
        FakeCommandRunner runner = FakeCommandRunner.failure("tools missing");
        HardwareInfoService service = new HardwareInfoService(OsFamily.LINUX,
                runner, CachePolicy.ttl(Duration.ofSeconds(30)));

        service.getGraphicsCardInfo();
        int before = runner.invocations();
        service.invalidate(InfoType.DISPLAY);
        service.getGraphicsCardInfo();

        assertTrue(runner.invocations() > before);
    }

    @Test
    void nullTypeUsesIllegalArgumentException() {
        HardwareInfoService service = new HardwareInfoService(OsFamily.LINUX,
                FakeCommandRunner.failure("xrandr missing"));

        assertThrows(IllegalArgumentException.class, () -> service.getInfo(null));
    }

    @Test
    void cachesRepeatedComponentReads() {
        FakeCommandRunner runner = FakeCommandRunner.failure("xrandr missing");
        HardwareInfoService service = new HardwareInfoService(OsFamily.LINUX,
                runner, CachePolicy.ttl(Duration.ofSeconds(30)));

        service.getDisplayInfo();
        service.getDisplayInfo();

        assertEquals(1, runner.invocations());
    }

    @Test
    void invalidateForcesAReload() {
        FakeCommandRunner runner = FakeCommandRunner.failure("xrandr missing");
        HardwareInfoService service = new HardwareInfoService(OsFamily.LINUX,
                runner, CachePolicy.ttl(Duration.ofSeconds(30)));

        service.getDisplayInfo();
        service.invalidate(InfoType.DISPLAY);
        service.getDisplayInfo();

        assertEquals(2, runner.invocations());
    }

    @Test
    void invalidateAllForcesAReload() {
        FakeCommandRunner runner = FakeCommandRunner.failure("xrandr missing");
        HardwareInfoService service = new HardwareInfoService(OsFamily.LINUX,
                runner, CachePolicy.ttl(Duration.ofSeconds(30)));

        service.getDisplayInfo();
        service.invalidateAll();
        service.getDisplayInfo();

        assertEquals(2, runner.invocations());
    }

    @Test
    void expiredEntryIsReloaded() {
        FakeCommandRunner runner = FakeCommandRunner.failure("xrandr missing");
        AtomicLong clock = new AtomicLong();
        HardwareInfoService service = new HardwareInfoService(OsFamily.LINUX,
                runner, CachePolicy.ttl(Duration.ofMillis(5)), clock::get);

        service.getDisplayInfo();
        clock.addAndGet(Duration.ofMillis(10).toNanos());
        service.getDisplayInfo();

        assertEquals(2, runner.invocations());
    }

    @Test
    void cachingIsDisabledByDefault() {
        FakeCommandRunner runner = FakeCommandRunner.failure("xrandr missing");
        HardwareInfoService service = new HardwareInfoService(OsFamily.LINUX, runner);

        service.getDisplayInfo();
        service.getDisplayInfo();

        assertFalse(service.isCacheEnabled());
        assertEquals(2, runner.invocations());
    }

    @Test
    void ttlStartsAfterTheProviderReturns() {
        AtomicLong clock = new AtomicLong();
        FakeCommandRunner runner = new FakeCommandRunner(command -> {
            clock.addAndGet(Duration.ofMillis(100).toNanos());
            return FakeCommandRunner.result(command, -1, "", "failure");
        });
        HardwareInfoService service = new HardwareInfoService(OsFamily.LINUX,
                runner, CachePolicy.ttl(Duration.ofMillis(50)), clock::get);

        service.getDisplayInfo();
        service.getDisplayInfo();

        assertEquals(1, runner.invocations());
    }

    @Test
    void invalidateAllDuringLoadPreventsTheStaleValueFromBeingCached()
            throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch proceed = new CountDownLatch(1);
        FakeCommandRunner runner = new FakeCommandRunner(command -> {
            started.countDown();
            try {
                proceed.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            return FakeCommandRunner.result(command, -1, "", "failure");
        });
        HardwareInfoService service = new HardwareInfoService(OsFamily.LINUX,
                runner, CachePolicy.ttl(Duration.ofSeconds(30)));
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<?> first = executor.submit(service::getDisplayInfo);
            assertTrue(started.await(5, TimeUnit.SECONDS));
            service.invalidateAll();
            proceed.countDown();
            first.get(5, TimeUnit.SECONDS);
            service.getDisplayInfo();
            assertEquals(2, runner.invocations());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void snapshotContainsEveryComponent() {
        FakeCommandRunner runner = FakeCommandRunner.failure("tools missing");
        HardwareInfoService service = new HardwareInfoService(OsFamily.LINUX,
                runner, CachePolicy.ttl(Duration.ofSeconds(30)));

        HardwareSnapshot snapshot = service.getSnapshot();

        assertNotNull(snapshot);
        assertNotNull(snapshot.getProcessor());
        assertNotNull(snapshot.getMemory());
        assertNotNull(snapshot.getBios());
        assertNotNull(snapshot.getMotherboard());
        assertNotNull(snapshot.getOs());
        assertNotNull(snapshot.getNetwork());
        assertNotNull(snapshot.getDisplays());
        assertNotNull(snapshot.getGraphicsCards());
        assertEquals(10, snapshot.getAll().size());
        assertTrue(snapshot.get(InfoType.PROCESSOR)
                == snapshot.getProcessor());
        assertNotNull(snapshot.getBattery());
        assertNotNull(snapshot.getStorage());
    }
}
