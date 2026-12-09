/*
 * Hook point for the exteraGram plugins SDK (intents.py hooks handleIntent).
 * Upstream: exteraGram, GPL-3.0-or-later with ADDITIONAL_TERMS.md.
 */
package com.exteragram.messenger.utils;

import android.content.Intent;

public final class IntentsController {
    public static final IntentsController INSTANCE = new IntentsController();

    private IntentsController() {
    }

    // shortcut: upstream also routes plugin deeplinks here; the fork only needs the hook point, so this never consumes.
    public boolean handleIntent(Intent intent) {
        return false;
    }
}
