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

import java.io.Serializable;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import org.jutils.jhardware.info.InfoType;
import org.jutils.jhardware.model.BatteryInfo;
import org.jutils.jhardware.model.BiosInfo;
import org.jutils.jhardware.model.ComponentInfo;
import org.jutils.jhardware.model.DisplayInfo;
import org.jutils.jhardware.model.GraphicsCardInfo;
import org.jutils.jhardware.model.MemoryInfo;
import org.jutils.jhardware.model.MotherboardInfo;
import org.jutils.jhardware.model.NetworkInfo;
import org.jutils.jhardware.model.OSInfo;
import org.jutils.jhardware.model.ProcessorInfo;
import org.jutils.jhardware.model.StorageInfo;

/**
 * Aggregate of all hardware components.
 *
 * <p>Use {@link HardwareInfoService#getSnapshot()} to obtain the components in
 * one call. They are read sequentially and are not an atomic system snapshot.
 * The individual components are the same mutable model objects returned by the
 * service; treat them as read-only.</p>
 */
public final class HardwareSnapshot implements Serializable {

    private static final long serialVersionUID = 2L;

    private final ProcessorInfo processor;
    private final MemoryInfo memory;
    private final BiosInfo bios;
    private final MotherboardInfo motherboard;
    private final OSInfo os;
    private final NetworkInfo network;
    private final DisplayInfo displays;
    private final GraphicsCardInfo graphicsCards;
    private final BatteryInfo battery;
    private final StorageInfo storage;

    /**
     * @param processor     CPU information
     * @param memory        physical memory information
     * @param bios          BIOS information
     * @param motherboard   motherboard information
     * @param os            operating-system information
     * @param network        network interfaces
     * @param displays       display devices
     * @param graphicsCards  graphics cards
     */
    public HardwareSnapshot(ProcessorInfo processor, MemoryInfo memory,
            BiosInfo bios, MotherboardInfo motherboard, OSInfo os,
            NetworkInfo network, DisplayInfo displays,
            GraphicsCardInfo graphicsCards) {
        this(processor, memory, bios, motherboard, os, network, displays,
                graphicsCards, new BatteryInfo(), new StorageInfo());
    }

    /**
     * @param processor     CPU information
     * @param memory        physical memory information
     * @param bios          BIOS information
     * @param motherboard   motherboard information
     * @param os            operating-system information
     * @param network       network interfaces
     * @param displays      display devices
     * @param graphicsCards graphics cards
     * @param battery       battery information
     * @param storage       storage devices
     */
    public HardwareSnapshot(ProcessorInfo processor, MemoryInfo memory,
            BiosInfo bios, MotherboardInfo motherboard, OSInfo os,
            NetworkInfo network, DisplayInfo displays,
            GraphicsCardInfo graphicsCards, BatteryInfo battery,
            StorageInfo storage) {
        this.processor = Objects.requireNonNull(processor, "processor");
        this.memory = Objects.requireNonNull(memory, "memory");
        this.bios = Objects.requireNonNull(bios, "bios");
        this.motherboard = Objects.requireNonNull(motherboard, "motherboard");
        this.os = Objects.requireNonNull(os, "os");
        this.network = Objects.requireNonNull(network, "network");
        this.displays = Objects.requireNonNull(displays, "displays");
        this.graphicsCards = Objects.requireNonNull(graphicsCards, "graphicsCards");
        this.battery = Objects.requireNonNull(battery, "battery");
        this.storage = Objects.requireNonNull(storage, "storage");
    }

    public ProcessorInfo getProcessor() {
        return processor;
    }

    public MemoryInfo getMemory() {
        return memory;
    }

    public BiosInfo getBios() {
        return bios;
    }

    public MotherboardInfo getMotherboard() {
        return motherboard;
    }

    public OSInfo getOs() {
        return os;
    }

    public NetworkInfo getNetwork() {
        return network;
    }

    public DisplayInfo getDisplays() {
        return displays;
    }

    public GraphicsCardInfo getGraphicsCards() {
        return graphicsCards;
    }

    public BatteryInfo getBattery() {
        return battery;
    }

    public StorageInfo getStorage() {
        return storage;
    }

    /**
     * @return an unmodifiable map with every component keyed by its type
     */
    public Map<InfoType, ComponentInfo> getAll() {
        EnumMap<InfoType, ComponentInfo> components = new EnumMap<>(InfoType.class);
        components.put(InfoType.PROCESSOR, processor);
        components.put(InfoType.MEMORY, memory);
        components.put(InfoType.BIOS, bios);
        components.put(InfoType.MOTHERBOARD, motherboard);
        components.put(InfoType.OS, os);
        components.put(InfoType.NETWORK, network);
        components.put(InfoType.DISPLAY, displays);
        components.put(InfoType.GRAPHICSCARD, graphicsCards);
        components.put(InfoType.BATTERY, battery);
        components.put(InfoType.STORAGE, storage);
        return Collections.unmodifiableMap(components);
    }

    /**
     * @param type component type
     * @return the component, never {@code null}
     */
    public ComponentInfo get(InfoType type) {
        switch (Objects.requireNonNull(type, "type")) {
            case PROCESSOR:
                return processor;
            case MEMORY:
                return memory;
            case BIOS:
                return bios;
            case MOTHERBOARD:
                return motherboard;
            case OS:
                return os;
            case NETWORK:
                return network;
            case DISPLAY:
                return displays;
            case GRAPHICSCARD:
                return graphicsCards;
            case BATTERY:
                return battery;
            case STORAGE:
                return storage;
            default:
                throw new IllegalArgumentException("Unknown component type: " + type);
        }
    }
}
