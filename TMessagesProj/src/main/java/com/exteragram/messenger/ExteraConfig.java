package com.exteragram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import com.exteragram.messenger.badges.BadgesController;
import com.exteragram.messenger.plugins.PluginsConstants;
import com.exteragram.messenger.plugins.PluginsController;

import org.telegram.messenger.ApplicationLoader;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class ExteraConfig {
    private static final Object sync = new Object();
    private static boolean configLoaded;
    private static boolean initialized;

    public static SharedPreferences preferences;
    public static SharedPreferences.Editor editor;
    public static boolean pluginsEngine;
    public static boolean pluginsSafeMode;
    public static boolean pluginsDevMode;
    public static boolean pluginsCompactView;
    public static boolean pluginsDisableArtOpts;
    public static boolean pluginsPySdkAutoUpdate;
    public static boolean pluginsPySdkBetaVersions;
    public static long sdkUpdateScheduleTimestamp;
    public static Set<String> pinnedPlugins = Collections.emptySet();
    public static boolean showFeedTab;
    public static boolean useOfficialNews;
    public static boolean showFeedUnreadCounter = true;

    public static int getSectionRadiusDp() {
        return 12;
    }

    public static boolean getSectionsSeparatedHeaders() {
        return false;
    }

    private ExteraConfig() {
    }

    public enum DrawerItem {
        PLUGINS(102);

        public final int id;

        DrawerItem(int id) {
            this.id = id;
        }

        public static DrawerItem getById(int id) {
            for (DrawerItem item : values()) {
                if (item.id == id) {
                    return item;
                }
            }
            return null;
        }
    }

    public static void loadConfig() {
        synchronized (sync) {
            if (configLoaded) {
                return;
            }
            Context context = ApplicationLoader.applicationContext;
            if (context == null) {
                return;
            }
            preferences = context.getSharedPreferences("exteraconfig", Context.MODE_PRIVATE);
            editor = preferences.edit();
            pluginsEngine = PluginsController.isPluginEngineSupported() && preferences.getBoolean("pluginsEngine", false);
            pluginsSafeMode = preferences.getBoolean("pluginsSafeMode", false);
            pluginsDevMode = preferences.getBoolean("pluginsDevMode", false);
            pluginsCompactView = preferences.getBoolean("pluginsCompactView", false);
            pluginsDisableArtOpts = preferences.getBoolean("pluginsDisableArtOpts", false);
            pluginsPySdkAutoUpdate = preferences.getBoolean("pluginsPySdkAutoUpdate", false);
            pluginsPySdkBetaVersions = preferences.getBoolean("pluginsPySdkBetaVersions", false);
            sdkUpdateScheduleTimestamp = preferences.getLong("sdkUpdateScheduleTimestamp", 0L);
            pinnedPlugins = new HashSet<>(preferences.getStringSet("pinnedPlugins", Collections.emptySet()));
            showFeedTab = preferences.getBoolean("showFeedTab", false);
            useOfficialNews = preferences.getBoolean("useOfficialNews", false);
            showFeedUnreadCounter = preferences.getBoolean("showFeedUnreadCounter", true);
            configLoaded = true;
        }
    }

    public static void reloadConfig() {
        synchronized (sync) {
            configLoaded = false;
        }
        loadConfig();
    }

    public static boolean getShowFeedTab() {
        loadConfig();
        return showFeedTab;
    }

    public static void setShowFeedTab(boolean value) {
        loadConfig();
        showFeedTab = value;
        editor.putBoolean("showFeedTab", value).apply();
    }

    public static boolean getUseOfficialNews() {
        loadConfig();
        return useOfficialNews;
    }

    public static void setUseOfficialNews(boolean value) {
        loadConfig();
        useOfficialNews = value;
        editor.putBoolean("useOfficialNews", value).apply();
    }

    public static boolean getShowFeedUnreadCounter() {
        loadConfig();
        return showFeedUnreadCounter;
    }

    public static void setShowFeedUnreadCounter(boolean value) {
        loadConfig();
        showFeedUnreadCounter = value;
        editor.putBoolean("showFeedUnreadCounter", value).apply();
    }

    // Music player (Material 3 style), ported from exteraGram.
    public static boolean getNewPlayerStyle() {
        return xyz.nextalone.nagram.NaConfig.INSTANCE.getNewPlayerStyle().Bool();
    }

    public static boolean getPlayerCoverColors() {
        loadConfig();
        return preferences.getBoolean("playerCoverColors", false);
    }

    public static void setPlayerCoverColors(boolean value) {
        loadConfig();
        editor.putBoolean("playerCoverColors", value).apply();
    }

    public static boolean getPlayerMiniCoverColors() {
        loadConfig();
        return preferences.getBoolean("playerMiniCoverColors", false);
    }

    public static void setPlayerMiniCoverColors(boolean value) {
        loadConfig();
        editor.putBoolean("playerMiniCoverColors", value).apply();
    }

    public static boolean getLyricsOnline() {
        loadConfig();
        return preferences.getBoolean("lyricsOnline", false);
    }

    public static void setLyricsOnline(boolean value) {
        loadConfig();
        editor.putBoolean("lyricsOnline", value).apply();
    }

    public static boolean getPlayerMotionCovers() {
        loadConfig();
        return preferences.getBoolean("playerMotionCovers", false);
    }

    public static void setPlayerMotionCovers(boolean value) {
        loadConfig();
        editor.putBoolean("playerMotionCovers", value).apply();
    }

    public static boolean getPlayerSpotifyCanvas() {
        loadConfig();
        return preferences.getBoolean("playerSpotifyCanvas", false);
    }

    public static void setPlayerSpotifyCanvas(boolean value) {
        loadConfig();
        editor.putBoolean("playerSpotifyCanvas", value).apply();
    }

    public static boolean getPlayerYandexCanvas() {
        loadConfig();
        return preferences.getBoolean("playerYandexCanvas", false);
    }

    public static void setPlayerYandexCanvas(boolean value) {
        loadConfig();
        editor.putBoolean("playerYandexCanvas", value).apply();
    }

    public static boolean getPlayerRhythmBackground() {
        loadConfig();
        return preferences.getBoolean("playerRhythmBackground", true);
    }

    public static void setPlayerRhythmBackground(boolean value) {
        loadConfig();
        editor.putBoolean("playerRhythmBackground", value).apply();
    }

    public static boolean getPlayerParticles() {
        loadConfig();
        return preferences.getBoolean("playerParticles", false);
    }

    public static void setPlayerParticles(boolean value) {
        loadConfig();
        editor.putBoolean("playerParticles", value).apply();
    }

    public static boolean getPlayerSpeedPitch() {
        loadConfig();
        return preferences.getBoolean("playerSpeedPitch", false);
    }

    public static void setPlayerSpeedPitch(boolean value) {
        loadConfig();
        editor.putBoolean("playerSpeedPitch", value).apply();
    }

    public static int getLyricsProgress() {
        loadConfig();
        return preferences.getInt("lyricsProgress", 1);
    }

    public static void setLyricsProgress(int value) {
        loadConfig();
        editor.putInt("lyricsProgress", value).apply();
    }

    public static int getLyricsSubtitle() {
        loadConfig();
        return preferences.getInt("lyricsSubtitle", 1);
    }

    public static void setLyricsSubtitle(int value) {
        loadConfig();
        editor.putInt("lyricsSubtitle", value).apply();
    }

    public static int getPlayerMode() {
        loadConfig();
        return preferences.getInt("playerMode", 0);
    }

    public static void setPlayerMode(int value) {
        loadConfig();
        editor.putInt("playerMode", value).apply();
    }

    public static Set<String> getLyricsProviders() {
        loadConfig();
        return new HashSet<>(preferences.getStringSet("lyricsProviders", new HashSet<>(java.util.Arrays.asList("lrclib", "lrcmux"))));
    }

    public static void setLyricsProviders(Set<String> value) {
        loadConfig();
        editor.putStringSet("lyricsProviders", new HashSet<>(value)).apply();
    }

    public static void init() {
        synchronized (sync) {
            if (initialized) {
                return;
            }
            initialized = true;
        }
        loadConfig();
        BadgesController.INSTANCE.init();
        PluginsController.getInstance().init(() -> PluginsController.getInstance().executeOnAppEvent(PluginsConstants.APP_START));
    }
}
