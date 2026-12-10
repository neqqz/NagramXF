package tw.nekomimi.nekogram.helpers;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;

import com.exteragram.messenger.pillstack.custom.CustomPillImport;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

import tw.nekomimi.nekogram.ui.icons.IconPackStore;

/** Picks a .pill or .icons file from the system picker and hands it to the matching install dialog. */
public class PackImport {
    public static final int REQUEST_PICK_PACK = 9002;

    public static void pick(BaseFragment fragment) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            fragment.startActivityForResult(intent, REQUEST_PICK_PACK);
        } catch (Exception e) {
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.error, LocaleController.getString(R.string.ErrorOccurred)).show();
        }
    }

    /** Call from onActivityResultFragment; ignores other request codes. */
    public static void onResult(BaseFragment fragment, int requestCode, int resultCode, Intent data) {
        onResult(fragment, requestCode, resultCode, data, null);
    }

    /** onPillAdded runs after a .pill was saved, so the calling screen can refresh its list. */
    public static void onResult(BaseFragment fragment, int requestCode, int resultCode, Intent data, Runnable onPillAdded) {
        if (requestCode != REQUEST_PICK_PACK || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        Activity activity = fragment.getParentActivity();
        try {
            String name = String.valueOf(MediaController.getFileName(uri)).toLowerCase(Locale.ROOT);
            boolean pill = name.endsWith(".pill");
            if (!pill && !name.endsWith(".icons")) {
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.error, LocaleController.getString(R.string.PackImportWrongType)).show();
                return;
            }
            File dir = new File(activity.getCacheDir(), "pack_imports");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IllegalStateException("cannot create " + dir);
            }
            File file = File.createTempFile("pack_", pill ? ".pill" : ".icons", dir);
            try (InputStream in = activity.getContentResolver().openInputStream(uri);
                 OutputStream out = new FileOutputStream(file)) {
                if (in == null) {
                    throw new IllegalStateException("inputStream == null");
                }
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
            }
            if (pill) {
                CustomPillImport.show(activity, file, onPillAdded);
            } else {
                IconPackStore.showInstallDialog(activity, file);
            }
        } catch (Throwable e) {
            FileLog.e("Failed to import pack " + uri, e);
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.error, LocaleController.getString(R.string.ErrorOccurred)).show();
        }
    }
}
