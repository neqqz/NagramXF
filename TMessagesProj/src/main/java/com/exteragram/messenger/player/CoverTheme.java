package com.exteragram.messenger.player;

import static com.exteragram.messenger.utils.ui.material.ColorTones.withTone;

import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.util.SparseIntArray;

import androidx.core.graphics.ColorUtils;

import com.exteragram.messenger.utils.ui.material.ColorTones;

import org.telegram.ui.ActionBar.Theme;

/**
 * Player colors derived from the cover. Tones follow exteraGram's PlayerColors, and light themes stay light
 * and dark stay dark, so text that keeps the app's own colors remains readable.
 */
public class CoverTheme implements Theme.ResourcesProvider {

    private final Theme.ResourcesProvider base;
    private final SparseIntArray colors = new SparseIntArray();
    private int seed = CoverColorExtractor.NO_SEED;

    public CoverTheme(Theme.ResourcesProvider base) {
        this.base = base;
    }

    /** Returns false when nothing changed, so the caller can skip repainting. */
    public boolean setSeed(int newSeed) {
        if (seed == newSeed) {
            return false;
        }
        seed = newSeed;
        colors.clear();
        if (seed == CoverColorExtractor.NO_SEED) {
            return true;
        }
        final boolean dark = !ColorTones.isLightSurface(Theme.getColor(Theme.key_dialogBackground, base));
        final int background = withTone(seed, dark ? 10f : 96f, 8.0);
        final int text = withTone(seed, dark ? 93f : 10f, 4.0);
        final int secondary = withTone(seed, dark ? 70f : 44f, 10.0);
        final int accent = withTone(seed, dark ? 80f : 40f, 48.0);
        final int track = withTone(seed, dark ? 24f : 87f, 16.0);
        colors.put(Theme.key_dialogBackground, background);
        colors.put(Theme.key_player_background, background);
        colors.put(Theme.key_player_actionBarTitle, text);
        colors.put(Theme.key_player_actionBarSubtitle, secondary);
        colors.put(Theme.key_player_time, secondary);
        colors.put(Theme.key_player_button, withTone(seed, dark ? 90f : 14f, 8.0));
        colors.put(Theme.key_player_progress, accent);
        colors.put(Theme.key_player_progressBackground, track);
        colors.put(Theme.key_player_progressCachedBackground, ColorUtils.blendARGB(track, accent, 0.35f));
        return true;
    }

    @Override
    public int getColor(int key) {
        final int index = colors.indexOfKey(key);
        return index >= 0 ? colors.valueAt(index) : Theme.getColor(key, base);
    }

    @Override
    public boolean isDark() {
        return base != null ? base.isDark() : Theme.isCurrentThemeDark();
    }

    @Override
    public boolean isCompactMode() {
        return base != null ? base.isCompactMode() : Theme.ResourcesProvider.super.isCompactMode();
    }

    @Override
    public Drawable getDrawable(String drawableKey) {
        return base != null ? base.getDrawable(drawableKey) : null;
    }

    @Override
    public Paint getPaint(String paintKey) {
        return base != null ? base.getPaint(paintKey) : Theme.getThemePaint(paintKey);
    }
}
