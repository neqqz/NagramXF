package com.exteragram.messenger.player.motion;

import com.exteragram.messenger.player.TrackQuery;

import java.util.Collection;

import org.telegram.messenger.AndroidUtilities;

/** Canvas videos need an account on the service; this build does not ship the login, so it is never available. */
public final class SpotifyCanvasRepository {
    private SpotifyCanvasRepository() {
    }

    public static boolean isLoggedIn() {
        return false;
    }

    public static void logout() {
    }

    public static boolean owns(String videoPath) {
        return false;
    }

    public static void setWantedKeys(Collection<String> keys) {
    }

    public static void fetch(TrackQuery query, boolean priority, CanvasRepository.Callback callback) {
        AndroidUtilities.runOnUIThread(() -> callback.onResult(null));
    }
}
