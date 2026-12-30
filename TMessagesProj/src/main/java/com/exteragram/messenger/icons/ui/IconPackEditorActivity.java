/*
 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.
*/

package com.exteragram.messenger.icons.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;
import tw.nekomimi.nekogram.ui.icons.IconPackStore;

/** Editor for a custom icon pack: name, author and the list of replaced icons. The pack format is exteraGram's. */
public class IconPackEditorActivity extends BaseNekoSettingsActivity {

    private static final int REQUEST_PICK_IMAGE = 9101;

    private final String packId;
    private String pendingIcon;

    private int infoHeaderRow;
    private int nameRow;
    private int authorRow;
    private int infoShadowRow;
    private int iconsHeaderRow;
    private int addRow;
    private int iconsStartRow;
    private int exportRow;
    private int hintRow;

    private IconPackStore.PackInfo pack;
    private List<String> icons = new ArrayList<>();

    public IconPackEditorActivity(String packId) {
        this.packId = packId;
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.IconPackEdit);
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    @Override
    protected void updateRows() {
        super.updateRows();
        pack = IconPackStore.getPack(packId);
        icons = IconPackStore.getPackIcons(packId);

        infoHeaderRow = addRow();
        nameRow = addRow();
        authorRow = addRow();
        infoShadowRow = addRow();
        iconsHeaderRow = addRow();
        addRow = addRow();
        iconsStartRow = rowCount;
        rowCount += icons.size();
        exportRow = icons.isEmpty() ? -1 : addRow();
        hintRow = addRow();

        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
    }

    private void applyChange() {
        updateRows();
        BulletinFactory.of(this).createSimpleBulletin(R.raw.info, getString(R.string.RestartAppToTakeEffect)).show();
    }

    private void showError(Throwable e) {
        FileLog.e(e);
        BulletinFactory.of(this).createSimpleBulletin(R.raw.error, String.valueOf(e.getMessage())).show();
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (pack == null) {
            return;
        }
        if (position == nameRow || position == authorRow) {
            boolean isName = position == nameRow;
            askText(getString(isName ? R.string.IconPackName : R.string.IconPackAuthor), isName ? pack.name : pack.author, text -> {
                try {
                    IconPackStore.updatePackInfo(packId, isName ? text : pack.name, isName ? pack.author : text);
                    updateRows();
                } catch (Exception e) {
                    showError(e);
                }
            });
        } else if (position == addRow) {
            showIconPicker();
        } else if (position == exportRow) {
            sharePack(this, packId);
        } else if (position >= iconsStartRow && position < iconsStartRow + icons.size()) {
            pickImage(icons.get(position - iconsStartRow));
        }
    }

    @Override
    protected boolean onItemLongClick(View view, int position, float x, float y) {
        if (position < iconsStartRow || position >= iconsStartRow + icons.size()) {
            return super.onItemLongClick(view, position, x, y);
        }
        String name = icons.get(position - iconsStartRow);
        ItemOptions options = ItemOptions.makeOptions(this, view);
        options.add(R.drawable.msg_delete, getString(R.string.Delete), true, () -> {
            try {
                IconPackStore.removeIcon(packId, name);
                applyChange();
            } catch (Exception e) {
                showError(e);
            }
        });
        options.show();
        return true;
    }

    private interface TextCallback {
        void onText(String text);
    }

    private void askText(String title, String value, TextCallback callback) {
        Context context = getParentActivity();
        if (context == null) {
            return;
        }
        EditText edit = new EditText(context);
        edit.setSingleLine(true);
        edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        edit.setText(value);
        edit.setSelection(edit.length());
        edit.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        FrameLayout frame = new FrameLayout(context);
        frame.setPadding(AndroidUtilities.dp(24), 0, AndroidUtilities.dp(24), 0);
        frame.addView(edit, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(frame)
                .setPositiveButton(getString(R.string.Save), (d, w) -> {
                    String text = edit.getText().toString().trim();
                    if (!text.isEmpty()) {
                        callback.onText(text);
                    }
                })
                .setNegativeButton(getString(R.string.Cancel), null)
                .show();
    }

    private void pickImage(String iconName) {
        pendingIcon = iconName;
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/png", "image/webp", "image/jpeg", "image/svg+xml"});
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(intent, REQUEST_PICK_IMAGE);
        } catch (Exception e) {
            showError(e);
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        Activity activity = getParentActivity();
        if (requestCode != REQUEST_PICK_IMAGE || resultCode != Activity.RESULT_OK || data == null || data.getData() == null || pendingIcon == null || activity == null) {
            return;
        }
        Uri uri = data.getData();
        String name = String.valueOf(MediaController.getFileName(uri)).toLowerCase(Locale.ROOT);
        String extension = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1) : "png";
        try {
            File temp = File.createTempFile("icon_", "." + extension, activity.getCacheDir());
            try (InputStream in = activity.getContentResolver().openInputStream(uri); OutputStream out = new FileOutputStream(temp)) {
                if (in == null) {
                    throw new IllegalStateException("inputStream == null");
                }
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
            }
            try {
                IconPackStore.setIcon(packId, pendingIcon, temp, extension);
            } finally {
                temp.delete();
            }
            applyChange();
        } catch (Exception e) {
            showError(e);
        }
    }

    static void sharePack(BaseFragment fragment, String packId) {
        Utilities.globalQueue.postRunnable(() -> {
            try {
                File file = IconPackStore.export(packId);
                Uri uri = FileProvider.getUriForFile(ApplicationLoader.applicationContext,
                        ApplicationLoader.getApplicationId() + ".provider", file);
                AndroidUtilities.runOnUIThread(() -> {
                    Activity activity = fragment.getParentActivity();
                    if (activity == null || fragment.isPaused()) return;
                    Intent intent = new Intent(Intent.ACTION_SEND);
                    intent.setType("application/zip");
                    intent.putExtra(Intent.EXTRA_STREAM, uri);
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    try {
                        activity.startActivity(Intent.createChooser(intent, getString(R.string.ShareFile)));
                    } catch (Exception e) {
                        showShareError(fragment, e);
                    }
                });
            } catch (Exception e) {
                AndroidUtilities.runOnUIThread(() -> showShareError(fragment, e));
            }
        });
    }

    private static void showShareError(BaseFragment fragment, Exception e) {
        FileLog.e(e);
        if (fragment.getParentActivity() != null && !fragment.isPaused()) {
            BulletinFactory.of(fragment).createErrorBulletin(getString(R.string.UnknownError)).show();
        }
    }

    /** Every app drawable that a pack can replace: the msg_* icons. */
    private static List<String> allIconNames() {
        List<String> names = new ArrayList<>();
        for (Field field : R.drawable.class.getFields()) {
            if (field.getName().startsWith("msg_")) {
                names.add(field.getName());
            }
        }
        java.util.Collections.sort(names);
        return names;
    }

    private void showIconPicker() {
        Context context = getParentActivity();
        if (context == null) {
            return;
        }
        List<String> all = allIconNames();
        List<String> shown = new ArrayList<>(all);
        AlertDialog[] dialog = new AlertDialog[1];

        RecyclerListView list = new RecyclerListView(context);
        list.setLayoutManager(new LinearLayoutManager(context));
        list.setAdapter(new RecyclerListView.SelectionAdapter() {
            @Override
            public boolean isEnabled(RecyclerView.ViewHolder holder) {
                return true;
            }

            @Override
            public int getItemCount() {
                return shown.size();
            }

            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                LinearLayout row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(AndroidUtilities.dp(20), 0, AndroidUtilities.dp(20), 0);
                row.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(48)));
                ImageView image = new ImageView(context);
                image.setColorFilter(Theme.getColor(Theme.key_dialogTextBlack), android.graphics.PorterDuff.Mode.MULTIPLY);
                row.addView(image, LayoutHelper.createLinear(24, 24, 0, 0, 16, 0));
                TextView text = new TextView(context);
                text.setTextSize(16);
                text.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
                text.setSingleLine(true);
                row.addView(text, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
                return new RecyclerListView.Holder(row);
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                LinearLayout row = (LinearLayout) holder.itemView;
                String name = shown.get(position);
                ((TextView) row.getChildAt(1)).setText(name);
                ImageView image = (ImageView) row.getChildAt(0);
                try {
                    Drawable drawable = context.getResources().getDrawable(context.getResources().getIdentifier(name, "drawable", context.getPackageName()), null);
                    image.setImageDrawable(drawable);
                } catch (Exception e) {
                    image.setImageDrawable(null);
                }
            }
        });
        list.setOnItemClickListener((view, position) -> {
            String name = shown.get(position);
            if (dialog[0] != null) {
                dialog[0].dismiss();
            }
            pickImage(name);
        });

        EditText search = new EditText(context);
        search.setSingleLine(true);
        search.setHint(getString(R.string.Search));
        search.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                String query = s.toString().trim().toLowerCase(Locale.ROOT);
                shown.clear();
                for (String name : all) {
                    if (name.contains(query)) {
                        shown.add(name);
                    }
                }
                list.getAdapter().notifyDataSetChanged();
            }
        });

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.addView(search, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 24, 0, 24, 0));
        content.addView(list, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 360));
        dialog[0] = new AlertDialog.Builder(context)
                .setTitle(getString(R.string.IconPackAddIcon))
                .setView(content)
                .setNegativeButton(getString(R.string.Cancel), null)
                .show();
    }

    private class ListAdapter extends BaseListAdapter {
        ListAdapter(Context context) {
            super(context);
        }

        @Override
        public int getItemViewType(int position) {
            if (position == infoHeaderRow || position == iconsHeaderRow) return TYPE_HEADER;
            if (position == infoShadowRow || position == hintRow) return TYPE_INFO_PRIVACY;
            if (position == addRow || position == exportRow) return TYPE_TEXT;
            return TYPE_SETTINGS;
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, boolean partial) {
            switch (holder.getItemViewType()) {
                case TYPE_HEADER: {
                    HeaderCell cell = (HeaderCell) holder.itemView;
                    cell.setText(getString(position == infoHeaderRow ? R.string.IconPackInfoHeader : R.string.IconPackIcons));
                    break;
                }
                case TYPE_INFO_PRIVACY: {
                    TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                    cell.setText(getString(position == hintRow ? R.string.IconPackEditorHint : R.string.IconPackEmptyHint));
                    break;
                }
                case TYPE_TEXT: {
                    TextCell cell = (TextCell) holder.itemView;
                    if (position == addRow) {
                        cell.setColors(Theme.key_windowBackgroundWhiteBlueText4, Theme.key_windowBackgroundWhiteBlueText4);
                        cell.setTextAndIcon(getString(R.string.IconPackAddIcon), R.drawable.msg_add, true);
                    } else {
                        cell.setColors(Theme.key_windowBackgroundWhiteBlueText4, Theme.key_windowBackgroundWhiteBlueText4);
                        cell.setTextAndIcon(getString(R.string.IconPackExport), R.drawable.msg_shareout, false);
                    }
                    break;
                }
                case TYPE_SETTINGS: {
                    TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                    if (pack == null) {
                        break;
                    }
                    if (position == nameRow) {
                        cell.setTextAndValue(getString(R.string.IconPackName), pack.name, true);
                    } else if (position == authorRow) {
                        cell.setTextAndValue(getString(R.string.IconPackAuthor), pack.author, false);
                    } else {
                        cell.setText(icons.get(position - iconsStartRow), position != iconsStartRow + icons.size() - 1 || exportRow != -1);
                    }
                    break;
                }
            }
        }
    }
}
