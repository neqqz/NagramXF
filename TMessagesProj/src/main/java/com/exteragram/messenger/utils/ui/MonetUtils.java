package com.exteragram.messenger.utils.ui;

import android.graphics.Color;
import android.os.Build;

import androidx.annotation.ColorInt;

import org.telegram.messenger.ApplicationLoader;

/** The secondary container colors of the system palette (Material You), with a fixed fallback. */
public final class MonetUtils {
    private MonetUtils() {
    }

    @ColorInt
    public static int getSecondaryContainerColor(boolean dark) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return ApplicationLoader.applicationContext.getColor(dark
                    ? android.R.color.system_secondary_container_dark : android.R.color.system_secondary_container_light);
        }
        return dark ? Color.rgb(0x4A, 0x44, 0x58) : Color.rgb(0xE8, 0xDE, 0xF8);
    }

    @ColorInt
    public static int getOnSecondaryContainerColor(boolean dark) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return ApplicationLoader.applicationContext.getColor(dark
                    ? android.R.color.system_on_secondary_container_dark : android.R.color.system_on_secondary_container_light);
        }
        return dark ? Color.rgb(0xE8, 0xDE, 0xF8) : Color.rgb(0x1D, 0x19, 0x2B);
    }
}
