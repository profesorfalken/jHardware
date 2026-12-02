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

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.jutils.jhardware.info.HardwareFactory;
import org.jutils.jhardware.info.InfoType;
import org.jutils.jhardware.model.BiosInfo;
import org.jutils.jhardware.model.ComponentInfo;
import org.jutils.jhardware.model.DisplayInfo;
import org.jutils.jhardware.model.GraphicsCardInfo;
import org.jutils.jhardware.model.MemoryInfo;
import org.jutils.jhardware.model.MotherboardInfo;
import org.jutils.jhardware.model.NetworkInfo;
import org.jutils.jhardware.model.OSInfo;
import org.jutils.jhardware.model.ProcessorInfo;
import org.jutils.jhardware.util.CommandRunner;
import org.jutils.jhardware.util.OsFamily;
import org.jutils.jhardware.util.SystemCommandRunner;

/**
 * Configurable entry point for hardware snapshots.
 *
 * <p>Unlike the static {@link HardwareInfo} facade, this service accepts an
 * explicit {@link OsFamily}, {@link CommandRunner} and optional
 * {@link CachePolicy}, which makes platform selection and caching testable
 * without spawning real commands.</p>
 *
 * <p>Caching is disabled by default to preserve the one-shot behavior of 1.0.x.
 * Enable it with {@link CachePolicy#ttl(java.time.Duration)} when the same
 * component is read repeatedly in a short period.</p>
 */
public final class HardwareInfoService {

    private final OsFamily osFamily;
    private final CommandRunner commandRunner;
    private final CachePolicy cachePolicy;
    private final long ttlNanos;
    private final ConcurrentMap<InfoType, CacheEntry> cache
            = new ConcurrentHashMap<>();
    private final Object cacheLock = new Object();

    /**
     * Creates a service for the current machine without caching.
     */
    public HardwareInfoService() {
        this(OsFamily.current(), SystemCommandRunner.defaultRunner(),
                CachePolicy.disabled());
    }

    /**
     * @param osFamily      target OS family
     * @param commandRunner command runner, {@code null} for the default
     */
    public HardwareInfoService(OsFamily osFamily, CommandRunner commandRunner) {
        this(osFamily, commandRunner, CachePolicy.disabled());
    }

    /**
     * @param osFamily      target OS family
     * @param commandRunner command runner, {@code null} for the default
     * @param cachePolicy   cache policy, {@code null} for no caching
     */
    public HardwareInfoService(OsFamily osFamily, CommandRunner commandRunner,
            CachePolicy cachePolicy) {
        this.osFamily = osFamily == null ? OsFamily.current() : osFamily;
        this.commandRunner = commandRunner == null
                ? SystemCommandRunner.defaultRunner() : commandRunner;
        this.cachePolicy = cachePolicy == null
                ? CachePolicy.disabled() : cachePolicy;
        this.ttlNanos = this.cachePolicy.isEnabled()
                ? this.cachePolicy.getTtl().toNanos() : 0L;
    }

    public OsFamily getOsFamily() {
        return osFamily;
    }

    public CommandRunner getCommandRunner() {
        return commandRunner;
    }

    public CachePolicy getCachePolicy() {
        return cachePolicy;
    }

    public boolean isCacheEnabled() {
        return cachePolicy.isEnabled();
    }

    public ProcessorInfo getProcessorInfo() {
        return (ProcessorInfo) getInfo(InfoType.PROCESSOR);
    }

    public MemoryInfo getMemoryInfo() {
        return (MemoryInfo) getInfo(InfoType.MEMORY);
    }

    public BiosInfo getBiosInfo() {
        return (BiosInfo) getInfo(InfoType.BIOS);
    }

    public MotherboardInfo getMotherboardInfo() {
        return (MotherboardInfo) getInfo(InfoType.MOTHERBOARD);
    }

    public OSInfo getOSInfo() {
        return (OSInfo) getInfo(InfoType.OS);
    }

    public NetworkInfo getNetworkInfo() {
        return (NetworkInfo) getInfo(InfoType.NETWORK);
    }

    public DisplayInfo getDisplayInfo() {
        return (DisplayInfo) getInfo(InfoType.DISPLAY);
    }

    public GraphicsCardInfo getGraphicsCardInfo() {
        return (GraphicsCardInfo) getInfo(InfoType.GRAPHICSCARD);
    }

    /**
     * Reads every component once and returns the aggregate snapshot.
     *
     * @return the snapshot
     */
    public HardwareSnapshot getSnapshot() {
        return new HardwareSnapshot(getProcessorInfo(), getMemoryInfo(),
                getBiosInfo(), getMotherboardInfo(), getOSInfo(),
                getNetworkInfo(), getDisplayInfo(), getGraphicsCardInfo());
    }

    /**
     * @param type component type
     * @return the component snapshot
     */
    public ComponentInfo getInfo(InfoType type) {
        Objects.requireNonNull(type, "type");
        if (!cachePolicy.isEnabled()) {
            return load(type);
        }

        long now = System.nanoTime();
        CacheEntry entry = cache.get(type);
        if (entry != null && entry.isValid(now, ttlNanos)) {
            return entry.value;
        }

        synchronized (cacheLock) {
            now = System.nanoTime();
            entry = cache.get(type);
            if (entry != null && entry.isValid(now, ttlNanos)) {
                return entry.value;
            }
            ComponentInfo value = load(type);
            cache.put(type, new CacheEntry(value, now));
            return value;
        }
    }

    /**
     * Removes one component from the cache.
     *
     * @param type component type
     */
    public void invalidate(InfoType type) {
        cache.remove(Objects.requireNonNull(type, "type"));
    }

    /**
     * Removes every cached component.
     */
    public void invalidateAll() {
        cache.clear();
    }

    private ComponentInfo load(InfoType type) {
        return HardwareFactory.get(type, osFamily, commandRunner).getInfo();
    }

    private static final class CacheEntry {

        private final ComponentInfo value;
        private final long createdAtNanos;

        CacheEntry(ComponentInfo value, long createdAtNanos) {
            this.value = value;
            this.createdAtNanos = createdAtNanos;
        }

        boolean isValid(long nowNanos, long ttlNanos) {
            return nowNanos - createdAtNanos < ttlNanos;
        }
    }
}
