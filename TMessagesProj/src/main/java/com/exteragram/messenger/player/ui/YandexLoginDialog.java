package com.exteragram.messenger.player.ui;

import android.content.Context;

import org.telegram.ui.ActionBar.Theme;

public final class YandexLoginDialog {
    public interface Callback {
        void onResult(boolean success);
    }

    private YandexLoginDialog() {
    }

    public static void show(Context context, Theme.ResourcesProvider resourcesProvider, Callback callback) {
        callback.onResult(false);
    }
}
