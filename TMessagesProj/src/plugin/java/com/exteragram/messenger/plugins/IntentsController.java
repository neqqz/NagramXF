package com.exteragram.messenger.plugins;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChannelAdminLogActivity;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.ProfileActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Dispatches intent/file-open events to the Python plugin SDK.
 */
public final class IntentsController {
    public static final int PLACE_UNKNOWN = 0;
    public static final int PLACE_CHAT_ACTIVITY = 1;
    public static final int PLACE_FILTERED_SEARCH_VIEW = 2;
    public static final int PLACE_SHARED_MEDIA_LAYOUT = 3;
    public static final int PLACE_SEARCH_DOWNLOADS_CONTAINER = 4;
    public static final int PLACE_CHANNEL_ADMIN_LOG_ACTIVITY = 5;

    private IntentsController() {
    }

    public static int resolvePlace(BaseFragment parentFragment) {
        if (parentFragment == null) {
            return PLACE_UNKNOWN;
        }
        if (parentFragment instanceof ChatActivity) {
            return PLACE_CHAT_ACTIVITY;
        }
        if (parentFragment instanceof ProfileActivity) {
            return PLACE_SHARED_MEDIA_LAYOUT;
        }
        if (parentFragment instanceof ChannelAdminLogActivity) {
            return PLACE_CHANNEL_ADMIN_LOG_ACTIVITY;
        }
        return PLACE_UNKNOWN;
    }

    public static boolean dispatchBeforeIntent(Intent intent) {
        if (!PluginsController.isPluginEngineAvailable()) {
            return false;
        }
        try {
            return PythonPluginsEngine.INSTANCE.dispatchIntentHook(intent, true);
        } catch (Throwable t) {
            FileLog.e(t);
            return false;
        }
    }

    public static void dispatchAfterIntent(Intent intent) {
        if (!PluginsController.isPluginEngineAvailable()) {
            return;
        }
        try {
            PythonPluginsEngine.INSTANCE.dispatchIntentHook(intent, false);
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    public static boolean handleViewIntent(Intent intent, BaseFragment fragment) {
        if (intent == null || fragment == null || !Intent.ACTION_VIEW.equals(intent.getAction())) {
            return false;
        }
        Uri uri = intent.getData();
        if (uri == null || AndroidUtilities.isInternalUri(uri)) {
            return false;
        }
        String fileName = resolveViewFileName(uri);
        if (!PluginsController.isPluginFileName(fileName)) {
            return false;
        }
        try {
            File tempFile = copyUriToTempFile(uri, fileName);
            PluginsController.getInstance().showInstallDialog(fragment, tempFile.getAbsolutePath(), false);
        } catch (Throwable t) {
            FileLog.e("Failed to handle plugin view intent for " + uri, t);
            BulletinFactory.of(fragment)
                    .createErrorBulletin(LocaleController.getString(R.string.ErrorOccurred))
                    .show();
        }
        return true;
    }

    private static String resolveViewFileName(Uri uri) {
        String displayName = null;
        if (ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) {
            try (Cursor cursor = ApplicationLoader.applicationContext.getContentResolver()
                    .query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    displayName = cursor.getString(0);
                }
            } catch (Throwable t) {
                FileLog.e(t);
            }
        }
        return !TextUtils.isEmpty(displayName) ? displayName : uri.getLastPathSegment();
    }

    private static File copyUriToTempFile(Uri uri, String fileName) throws Exception {
        String ext = PluginsController.getPluginExtension(fileName);
        if (ext == null) {
            ext = PluginsConstants.PLUGINS_EXT;
        }
        File tempDir = new File(ApplicationLoader.getFilesDirFixed(), "temp");
        if (!tempDir.exists() && !tempDir.mkdirs()) {
            throw new IllegalStateException("Failed to create temp dir");
        }
        File tempFile = new File(tempDir, "plugin_view_" + System.currentTimeMillis() + ext);
        try (InputStream in = ApplicationLoader.applicationContext.getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(tempFile)) {
            if (in == null) {
                throw new IllegalStateException("InputStream is null");
            }
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
        }
        tempFile.deleteOnExit();
        return tempFile;
    }

    public static boolean dispatchFileOpen(int place, File file, String fileName, MessageObject message, Activity activity, BaseFragment parentFragment) {
        if (!PluginsController.isPluginEngineAvailable()) {
            return false;
        }
        try {
            return PythonPluginsEngine.INSTANCE.onFileOpen(place, file, fileName, message, activity, parentFragment);
        } catch (Throwable t) {
            FileLog.e(t);
            return false;
        }
    }
}
