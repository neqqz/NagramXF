/*
 * Based on the exteraGram plugins engine (GPL-3.0-or-later, Copyright @exteraGram, 2022-2026).
 */
package com.exteragram.messenger.plugins.hooks;

import com.exteragram.hook.HookHandle;

import org.telegram.messenger.FileLog;

import java.util.concurrent.atomic.AtomicBoolean;

public class PartialHookRecord implements HookRecord {
    private final HookHandle handle;
    private final AtomicBoolean cleanedUp = new AtomicBoolean();

    public PartialHookRecord(HookHandle handle) {
        this.handle = handle;
    }

    @Override
    public void cleanup() {
        if (!cleanedUp.compareAndSet(false, true)) {
            return;
        }
        try {
            handle.unhook();
        } catch (Throwable t) {
            FileLog.e("Error during partial hook cleanup", t);
        }
    }

    @Override
    public boolean matches(Object criteria) {
        return criteria == handle;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PartialHookRecord && ((PartialHookRecord) other).handle == handle;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(handle);
    }
}
