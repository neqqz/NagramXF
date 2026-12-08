package tw.nekomimi.nekogram.ui.icons;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Unpacking of untrusted .icons archives. No Android imports, so it runs in a plain JVM check. */
public final class IconPackZip {

    // Same limits as exteraGram.
    private static final int MAX_ENTRIES = 3000;
    private static final long MAX_FILE = 10L << 20;
    private static final long MAX_TOTAL = 100L << 20;

    public static boolean isValidId(String id) {
        return id != null && id.matches("[^/\\\\\\x00]{1,128}") && !id.equals(".") && !id.equals("..");
    }

    /** Returns the file only if it stays inside root. */
    public static File inside(File root, String path) throws IOException {
        File file = new File(root, path).getCanonicalFile();
        if (!file.getPath().startsWith(root.getCanonicalPath() + File.separator)) {
            throw new IOException("Path escapes the pack: " + path);
        }
        return file;
    }

    public static void extract(File archive, File target) throws IOException {
        try (ZipFile zip = new ZipFile(archive)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            byte[] buffer = new byte[8192];
            long total = 0;
            int count = 0;
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (++count > MAX_ENTRIES) throw new IOException("Too many files");
                File out = inside(target, entry.getName());
                if (entry.isDirectory()) continue;
                File parent = out.getParentFile();
                if (!parent.isDirectory() && !parent.mkdirs()) throw new IOException("Cannot create " + parent);
                long size = 0;
                try (InputStream in = zip.getInputStream(entry); OutputStream os = new FileOutputStream(out)) {
                    int read;
                    while ((read = in.read(buffer)) > 0) {
                        // Count real bytes: sizes declared in the header can lie.
                        size += read;
                        total += read;
                        if (size > MAX_FILE || total > MAX_TOTAL) throw new IOException("Archive is too large");
                        os.write(buffer, 0, read);
                    }
                }
            }
        }
    }
}
