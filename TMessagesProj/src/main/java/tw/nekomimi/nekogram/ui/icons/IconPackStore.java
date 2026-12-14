package tw.nekomimi.nekogram.ui.icons;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.VectorDrawable;
import android.util.LruCache;
import android.widget.Toast;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.SvgHelper;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Custom .icons packs. The file format is the one from exteraGram (GPL-3.0-or-later). */
public final class IconPackStore {

    public static final class PackInfo {
        public final String id;
        public final String name;
        public final String author;

        PackInfo(String id, String name, String author) {
            this.id = id;
            this.name = name;
            this.author = author;
        }
    }

    private static final class Pack {
        String id;
        String name;
        String author;
        final Map<String, File> icons = new HashMap<>();
    }

    private static final LruCache<Integer, Bitmap> cache = new LruCache<Integer, Bitmap>(8 << 20) {
        @Override
        protected int sizeOf(Integer key, Bitmap value) {
            return value.getByteCount();
        }
    };
    private static volatile Pack active;
    private static volatile boolean loaded;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("naxf_icon_packs", Context.MODE_PRIVATE);
    }

    private static File root() {
        File dir = new File(ApplicationLoader.applicationContext.getFilesDir(), "icon_packs");
        dir.mkdirs();
        return dir;
    }

    private static Pack read(File dir) {
        try {
            File metadata = new File(dir, "metadata.json");
            if (metadata.length() > 256 * 1024) throw new IOException("metadata.json is too large");
            JSONObject json = new JSONObject(new String(Files.readAllBytes(metadata.toPath()), StandardCharsets.UTF_8));
            Pack pack = new Pack();
            pack.id = json.getString("packId");
            pack.name = json.getString("packName");
            pack.author = json.optString("author", "Unknown");
            if (!IconPackZip.isValidId(pack.id)) throw new IOException("Invalid pack id");
            JSONObject icons = json.optJSONObject("icons");
            if (icons != null) {
                for (Iterator<String> it = icons.keys(); it.hasNext(); ) {
                    String name = it.next();
                    pack.icons.put(name, IconPackZip.inside(dir, icons.getString(name)));
                }
            }
            return pack;
        } catch (Exception | StackOverflowError e) {
            FileLog.e(e);
            return null;
        }
    }

    private static Pack active() {
        if (!loaded) {
            synchronized (IconPackStore.class) {
                if (!loaded) {
                    String id = prefs().getString("active", null);
                    active = id == null ? null : read(new File(root(), id));
                    loaded = true;
                }
            }
        }
        return active;
    }

    /** Returns the replacement from the active pack, or null to keep the app's own icon. */
    static Drawable getDrawable(Resources resources, int id, Drawable original) {
        Pack pack = active();
        // Only plain icons: code may cast shapes, layers and animations to their own type.
        if (pack == null || !(original instanceof BitmapDrawable || original instanceof VectorDrawable)) {
            return null;
        }
        Bitmap bitmap = cache.get(id);
        if (bitmap == null) {
            try {
                File file = pack.icons.get(resources.getResourceEntryName(id));
                if (file == null || !file.isFile()) return null;
                int width = Math.max(1, original.getIntrinsicWidth());
                int height = Math.max(1, original.getIntrinsicHeight());
                bitmap = decode(file, width, height);
                if (bitmap == null) return null;
                bitmap.setDensity(resources.getDisplayMetrics().densityDpi);
                cache.put(id, bitmap);
            } catch (Exception | OutOfMemoryError e) {
                FileLog.e(e);
                return null;
            }
        }
        return new BitmapDrawable(resources, bitmap);
    }

    private static Bitmap decode(File file, int width, int height) {
        if (file.getName().toLowerCase().endsWith(".svg")) {
            return SvgHelper.getBitmap(file, width, height, false);
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getPath(), options);
        if (options.outWidth <= 0 || options.outHeight <= 0) return null;
        options.inSampleSize = 1;
        while (options.outWidth / (options.inSampleSize * 2) >= width && options.outHeight / (options.inSampleSize * 2) >= height) {
            options.inSampleSize *= 2;
        }
        if ((long) (options.outWidth / options.inSampleSize) * (options.outHeight / options.inSampleSize) > 4_000_000L) return null;
        options.inJustDecodeBounds = false;
        Bitmap bitmap = BitmapFactory.decodeFile(file.getPath(), options);
        return bitmap == null ? null : Bitmap.createScaledBitmap(bitmap, width, height, true);
    }

    private static void setActive(String id) {
        // commit: the user is told to restart the app right after this.
        prefs().edit().putString("active", id).commit();
        cache.evictAll();
        loaded = false;
    }

    private static Pack install(File archive) throws Exception {
        File temp = new File(root(), ".install");
        delete(temp);
        try {
            if (!temp.mkdirs()) throw new IOException("Cannot create " + temp);
            IconPackZip.extract(archive, temp);
            Pack pack = read(temp);
            // A dot prefix is reserved for the temporary folder.
            if (pack == null || pack.id.startsWith(".") || pack.icons.isEmpty()) {
                throw new IOException("Not an icon pack: bad or empty metadata.json");
            }
            File target = new File(root(), pack.id);
            delete(target);
            if (!temp.renameTo(target)) throw new IOException("Cannot save the pack");
            return pack;
        } finally {
            delete(temp);
        }
    }

    private static void delete(File file) {
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) delete(child);
        }
        file.delete();
    }

    public static void showInstallDialog(Context context, File file) {
        if (context == null) return;
        new AlertDialog.Builder(context)
                .setTitle(getString(R.string.IconPacks))
                .setMessage(getString(R.string.IconPackInstallConfirm) + "\n\n" + file.getName())
                .setPositiveButton(getString(R.string.IconPackInstall), (d, w) -> Utilities.globalQueue.postRunnable(() -> {
                    String message;
                    try {
                        Pack pack = install(file);
                        setActive(pack.id);
                        message = pack.name + " (" + pack.author + "): " + getString(R.string.IconPackRestart);
                    } catch (Exception e) {
                        FileLog.e(e);
                        message = String.valueOf(e.getMessage());
                    }
                    String text = message;
                    AndroidUtilities.runOnUIThread(() -> Toast.makeText(ApplicationLoader.applicationContext, text, Toast.LENGTH_LONG).show());
                }))
                .setNegativeButton(getString(R.string.Cancel), null)
                .show();
    }

    public static String getActivePackId() {
        Pack current = active();
        return current != null ? current.id : null;
    }

    public static String getActivePackName() {
        Pack current = active();
        return current != null ? current.name : null;
    }

    public static List<PackInfo> getInstalledPacks() {
        List<PackInfo> packs = new ArrayList<>();
        File[] dirs = root().listFiles();
        if (dirs != null) {
            for (File dir : dirs) {
                Pack pack = dir.getName().startsWith(".") ? null : read(dir);
                if (pack != null) {
                    packs.add(new PackInfo(pack.id, pack.name, pack.author));
                }
            }
        }
        return packs;
    }

    public static void activatePack(String id) {
        setActive(id);
    }

    public static void deletePack(String id) {
        if (id.equals(getActivePackId())) {
            setActive(null);
        }
        delete(new File(root(), id));
    }

    public static void deleteActivePack() {
        Pack current = active();
        if (current != null) {
            setActive(null);
            delete(new File(root(), current.id));
        }
    }

    /** Pick an installed pack or turn packs off; the neutral button removes the active one. */
    public static void showManageDialog(Context context) {
        if (context == null) return;
        List<Pack> packs = new ArrayList<>();
        File[] dirs = root().listFiles();
        if (dirs != null) {
            for (File dir : dirs) {
                Pack pack = dir.getName().startsWith(".") ? null : read(dir);
                if (pack != null) packs.add(pack);
            }
        }
        Pack current = active();
        CharSequence[] items = new CharSequence[packs.size() + 1];
        items[0] = (current == null ? "✓ " : "") + getString(R.string.Default);
        for (int i = 0; i < packs.size(); i++) {
            Pack pack = packs.get(i);
            items[i + 1] = (current != null && current.id.equals(pack.id) ? "✓ " : "") + pack.name;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(context)
                .setTitle(getString(R.string.IconPacks))
                .setItems(items, (d, which) -> {
                    setActive(which == 0 ? null : packs.get(which - 1).id);
                    Toast.makeText(context, getString(R.string.IconPackRestart), Toast.LENGTH_LONG).show();
                })
                .setNegativeButton(getString(R.string.Cancel), null);
        if (current != null) {
            builder.setNeutralButton(getString(R.string.Delete), (d, w) -> {
                setActive(null);
                delete(new File(root(), current.id));
                Toast.makeText(context, getString(R.string.IconPackRestart), Toast.LENGTH_LONG).show();
            });
        }
        builder.show();
    }

    // ---- editing (the format stays exteraGram's: metadata.json + icon files) ----

    private static File packDir(String id) throws IOException {
        if (!IconPackZip.isValidId(id) || id.startsWith(".")) throw new IOException("Invalid pack id");
        return new File(root(), id);
    }

    private static JSONObject readMeta(File dir) throws Exception {
        File metadata = new File(dir, "metadata.json");
        if (metadata.length() > 256 * 1024) throw new IOException("metadata.json is too large");
        return new JSONObject(new String(Files.readAllBytes(metadata.toPath()), StandardCharsets.UTF_8));
    }

    private static void writeMeta(String id, File dir, JSONObject json) throws Exception {
        Files.write(new File(dir, "metadata.json").toPath(), json.toString(2).getBytes(StandardCharsets.UTF_8));
        if (id.equals(getActivePackId())) {
            // the edited pack is the active one: drop decoded bitmaps and re-read it
            cache.evictAll();
            loaded = false;
        }
    }

    /** Creates an empty pack and returns its id. */
    public static String createPack(String name, String author) throws Exception {
        String id = "pack_" + System.currentTimeMillis();
        File dir = packDir(id);
        if (!dir.mkdirs()) throw new IOException("Cannot create " + dir);
        JSONObject json = new JSONObject();
        json.put("packId", id);
        json.put("packName", name);
        json.put("author", author);
        json.put("version", "1.0");
        json.put("icons", new JSONObject());
        writeMeta(id, dir, json);
        return id;
    }

    public static void updatePackInfo(String id, String name, String author) throws Exception {
        File dir = packDir(id);
        JSONObject json = readMeta(dir);
        json.put("packName", name);
        json.put("author", author);
        writeMeta(id, dir, json);
    }

    public static PackInfo getPack(String id) {
        try {
            Pack pack = read(packDir(id));
            return pack == null ? null : new PackInfo(pack.id, pack.name, pack.author);
        } catch (IOException e) {
            return null;
        }
    }

    /** Names of the drawables this pack replaces, sorted. */
    public static List<String> getPackIcons(String id) {
        List<String> names = new ArrayList<>();
        try {
            Pack pack = read(packDir(id));
            if (pack != null) names.addAll(pack.icons.keySet());
        } catch (IOException ignored) {
        }
        java.util.Collections.sort(names);
        return names;
    }

    /** Saves an image as the replacement for the drawable iconName (a raster image or an .svg). */
    public static void setIcon(String id, String iconName, File source, String extension) throws Exception {
        if (!iconName.matches("[A-Za-z0-9_]{1,128}")) throw new IOException("Bad icon name");
        extension = extension.toLowerCase(java.util.Locale.ROOT);
        if (!extension.matches("png|webp|jpg|jpeg|svg")) throw new IOException("Unsupported image type");
        if (source.length() > 10L << 20) throw new IOException("Image is too large");
        if (!extension.equals("svg")) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(source.getPath(), options);
            if (options.outWidth <= 0 || options.outHeight <= 0) throw new IOException("Not an image");
        }
        File dir = packDir(id);
        JSONObject json = readMeta(dir);
        JSONObject icons = json.optJSONObject("icons");
        if (icons == null) icons = new JSONObject();
        String old = icons.optString(iconName, null);
        String relative = "icons/" + iconName + "." + extension;
        File target = IconPackZip.inside(dir, relative);
        target.getParentFile().mkdirs();
        Files.copy(source.toPath(), target.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        if (old != null && !old.equals(relative)) IconPackZip.inside(dir, old).delete();
        icons.put(iconName, relative);
        json.put("icons", icons);
        writeMeta(id, dir, json);
    }

    public static void removeIcon(String id, String iconName) throws Exception {
        File dir = packDir(id);
        JSONObject json = readMeta(dir);
        JSONObject icons = json.optJSONObject("icons");
        if (icons == null || !icons.has(iconName)) return;
        IconPackZip.inside(dir, icons.getString(iconName)).delete();
        icons.remove(iconName);
        writeMeta(id, dir, json);
    }

    /** Zips the pack to a shareable .icons file in the cache directory. */
    public static File export(String id) throws Exception {
        File dir = packDir(id);
        Pack pack = read(dir);
        if (pack == null) throw new IOException("Broken pack");
        File out = new File(ApplicationLoader.applicationContext.getCacheDir(), pack.name.replaceAll("[\\\\/:*?\"<>|\\s]+", "_") + ".icons");
        try (java.util.zip.ZipOutputStream zip = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(out))) {
            zipFile(zip, new File(dir, "metadata.json"), "metadata.json");
            for (File file : pack.icons.values()) {
                if (file.isFile()) {
                    zipFile(zip, file, dir.getCanonicalFile().toPath().relativize(file.toPath()).toString().replace(File.separatorChar, '/'));
                }
            }
        }
        return out;
    }

    private static void zipFile(java.util.zip.ZipOutputStream zip, File file, String entry) throws IOException {
        zip.putNextEntry(new java.util.zip.ZipEntry(entry));
        Files.copy(file.toPath(), zip);
        zip.closeEntry();
    }
}
