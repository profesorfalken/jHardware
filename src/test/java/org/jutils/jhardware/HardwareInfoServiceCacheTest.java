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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.jutils.jhardware.info.InfoType;
import org.jutils.jhardware.util.FakeCommandRunner;
import org.jutils.jhardware.util.OsFamily;

class HardwareInfoServiceCacheTest {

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
    void expiredEntryIsReloaded() throws Exception {
        FakeCommandRunner runner = FakeCommandRunner.failure("xrandr missing");
        HardwareInfoService service = new HardwareInfoService(OsFamily.LINUX,
                runner, CachePolicy.ttl(Duration.ofMillis(5)));

        service.getDisplayInfo();
        Thread.sleep(20L);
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
        assertEquals(8, snapshot.getAll().size());
        assertTrue(snapshot.get(InfoType.PROCESSOR)
                == snapshot.getProcessor());
    }
}
