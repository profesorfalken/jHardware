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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import org.junit.jupiter.api.Test;
import org.jutils.jhardware.info.InfoType;
import org.jutils.jhardware.model.BiosInfo;
import org.jutils.jhardware.model.DisplayInfo;
import org.jutils.jhardware.model.GraphicsCardInfo;
import org.jutils.jhardware.model.MemoryInfo;
import org.jutils.jhardware.model.MotherboardInfo;
import org.jutils.jhardware.model.NetworkInfo;
import org.jutils.jhardware.model.OSInfo;
import org.jutils.jhardware.model.ProcessorInfo;

class HardwareSnapshotTest {

    @Test
    void exposesTypedComponentsAndMap() {
        ProcessorInfo cpu = new ProcessorInfo();
        cpu.setModelName("Test CPU");
        MemoryInfo memory = new MemoryInfo();
        BiosInfo bios = new BiosInfo();
        MotherboardInfo board = new MotherboardInfo();
        OSInfo os = new OSInfo();
        NetworkInfo network = new NetworkInfo();
        DisplayInfo displays = new DisplayInfo();
        GraphicsCardInfo gpus = new GraphicsCardInfo();

        HardwareSnapshot snapshot = new HardwareSnapshot(cpu, memory, bios,
                board, os, network, displays, gpus);

        assertSame(cpu, snapshot.getProcessor());
        assertSame(memory, snapshot.getMemory());
        assertSame(bios, snapshot.getBios());
        assertSame(board, snapshot.getMotherboard());
        assertSame(os, snapshot.getOs());
        assertSame(network, snapshot.getNetwork());
        assertSame(displays, snapshot.getDisplays());
        assertSame(gpus, snapshot.getGraphicsCards());
        assertEquals(10, snapshot.getAll().size());
        assertSame(cpu, snapshot.get(InfoType.PROCESSOR));
        assertSame(snapshot.getBattery(), snapshot.get(InfoType.BATTERY));
        assertSame(snapshot.getStorage(), snapshot.get(InfoType.STORAGE));
    }

    @Test
    void snapshotRoundTripsThroughSerialization() throws Exception {
        ProcessorInfo cpu = new ProcessorInfo();
        cpu.setModelName("Serializable CPU");
        HardwareSnapshot original = new HardwareSnapshot(cpu, new MemoryInfo(),
                new BiosInfo(), new MotherboardInfo(), new OSInfo(), new NetworkInfo(),
                new DisplayInfo(), new GraphicsCardInfo());

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(original);
        }
        HardwareSnapshot copy;
        try (ObjectInputStream in = new ObjectInputStream(
                new ByteArrayInputStream(bytes.toByteArray()))) {
            copy = (HardwareSnapshot) in.readObject();
        }

        assertEquals("Serializable CPU", copy.getProcessor().getModelName());
        assertEquals(10, copy.getAll().size());
        assertSame(copy.getBattery(), copy.get(InfoType.BATTERY));
        assertSame(copy.getStorage(), copy.get(InfoType.STORAGE));
    }

    @Test
    void mapIsUnmodifiable() {
        HardwareSnapshot snapshot = new HardwareSnapshot(new ProcessorInfo(),
                new MemoryInfo(), new BiosInfo(), new MotherboardInfo(),
                new OSInfo(), new NetworkInfo(), new DisplayInfo(),
                new GraphicsCardInfo());

        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.getAll().clear());
    }

    @Test
    void rejectsNullComponents() {
        assertThrows(NullPointerException.class,
                () -> new HardwareSnapshot(null, new MemoryInfo(), new BiosInfo(),
                        new MotherboardInfo(), new OSInfo(), new NetworkInfo(),
                        new DisplayInfo(), new GraphicsCardInfo()));
    }
}
