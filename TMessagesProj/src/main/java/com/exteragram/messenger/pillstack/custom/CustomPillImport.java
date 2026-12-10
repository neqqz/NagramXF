package com.exteragram.messenger.pillstack.custom;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.net.Uri;
import android.text.TextUtils;
import android.widget.Toast;

import com.exteragram.messenger.pillstack.core.PillRegistry;
import com.google.gson.JsonParser;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;

/** Import of .pill files (exteraGram format) with a confirmation that names where data goes. */
public final class CustomPillImport {

    private static final int MAX_SIZE = 64 * 1024;

    private CustomPillImport() {
    }

    private static CustomPillSpec read(File file) {
        try {
            if (!file.isFile() || file.length() > MAX_SIZE) return null;
            String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).replace("﻿", "").trim();
            if (!text.startsWith("{")) return null;
            return CustomPillSpec.fromJson(JsonParser.parseString(text), false);
        } catch (Exception | StackOverflowError e) {
            FileLog.e(e);
            return null;
        }
    }

    /** What the request carries about the user besides the request itself. */
    private static String shared(CustomPillSpec spec) {
        StringBuilder request = new StringBuilder(spec.url).append(' ').append(spec.body);
        for (CustomPillSpec.Header header : spec.headers) request.append(' ').append(header.value);
        ArrayList<String> shared = new ArrayList<>();
        for (String var : new String[]{CustomPillFetcher.VAR_LANG, CustomPillFetcher.VAR_CURRENCY}) {
            if (request.indexOf("{" + var + "}") >= 0) shared.add(var);
        }
        if (CustomPillFetcher.needsLocation(spec)) shared.add(getString(R.string.AttachLocation));
        return TextUtils.join(", ", shared);
    }

    private static void toast(CharSequence text) {
        Toast.makeText(ApplicationLoader.applicationContext, text, Toast.LENGTH_LONG).show();
    }

    public static void show(Context context, File file) {
        show(context, file, null);
    }

    public static void show(Context context, File file, Runnable onAdded) {
        if (context == null) return;
        CustomPillSpec spec = read(file);
        if (spec == null) {
            toast(getString(R.string.CustomPillImportInvalid));
            return;
        }
        if (spec.http && !spec.secrets.isEmpty()) {
            toast(getString(R.string.CustomPillImportNeedsSecrets));
            return;
        }
        StringBuilder message = new StringBuilder(spec.name).append("\n\n");
        if (spec.http) {
            String host = Uri.parse(spec.url.trim()).getHost();
            message.append(getString(R.string.CustomPillImportHost)).append(": ").append(TextUtils.isEmpty(host) ? spec.url : host);
            String shared = shared(spec);
            if (!shared.isEmpty()) {
                message.append('\n').append(getString(R.string.CustomPillImportShares)).append(": ").append(shared);
            }
        } else {
            message.append(getString(R.string.CustomPillImportNoRequests));
        }
        new AlertDialog.Builder(context)
                .setTitle(getString(R.string.CustomPillImportTitle))
                .setMessage(message.toString())
                .setPositiveButton(getString(R.string.CustomPillImportAdd), (dialog, which) -> {
                    // Registry first: its static init registers saved pills and must not happen mid-save.
                    PillRegistry.getRegisteredPills();
                    spec.id = CustomPillStore.allocateId();
                    if (spec.id == 0) {
                        toast(getString(R.string.CustomPillImportInvalid));
                        return;
                    }
                    CustomPillStore.save(spec, true, null, null);
                    toast(getString(R.string.CustomPillImportAdded));
                    if (onAdded != null) {
                        onAdded.run();
                    }
                })
                .setNegativeButton(getString(R.string.Cancel), null)
                .show();
    }
}
