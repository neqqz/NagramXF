package com.exteragram.messenger.player.motion;

public final class SpotifyAuth {
    public interface Callback {
        void onResult(boolean success);
    }

    private SpotifyAuth() {
    }

    public static void login(android.content.Context context, Callback callback) {
        callback.onResult(false);
    }

    public static void cancel() {
    }
}
