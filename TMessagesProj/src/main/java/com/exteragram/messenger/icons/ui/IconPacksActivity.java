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

import android.content.Context;
import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextRadioCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ItemOptions;

import java.util.List;

import tw.nekomimi.nekogram.helpers.PackImport;
import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;
import tw.nekomimi.nekogram.ui.icons.IconPackStore;
import xyz.nextalone.nagram.NaConfig;

/** Icon packs screen laid out like exteraGram's: base packs, then installed packs, install as an accent row. */
public class IconPacksActivity extends BaseNekoSettingsActivity {

    private int baseHeaderRow;
    private int baseStartRow;
    private int baseShadowRow;
    private int customHeaderRow;
    private int customStartRow;
    private int createRow;
    private int installRow;
    private int hintRow;

    private List<IconPackStore.PackInfo> packs;

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.IconPacks);
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    @Override
    protected void updateRows() {
        super.updateRows();
        packs = IconPackStore.getInstalledPacks();

        baseHeaderRow = addRow();
        baseStartRow = rowCount;
        rowCount += 3; // Standard, Solar, Remix
        baseShadowRow = addRow();

        customHeaderRow = packs.isEmpty() ? -1 : addRow();
        customStartRow = rowCount;
        rowCount += packs.size();
        createRow = addRow();
        installRow = addRow();
        hintRow = addRow();

        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        PackImport.onResult(this, requestCode, resultCode, data, this::updateRows);
        super.onActivityResultFragment(requestCode, resultCode, data);
    }

    private void createPack() {
        if (getParentActivity() == null) {
            return;
        }
        android.widget.EditText edit = new android.widget.EditText(getParentActivity());
        edit.setSingleLine(true);
        edit.setHint(getString(R.string.IconPackNewName));
        edit.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        android.widget.FrameLayout frame = new android.widget.FrameLayout(getParentActivity());
        frame.setPadding(AndroidUtilities.dp(24), 0, AndroidUtilities.dp(24), 0);
        frame.addView(edit);
        new org.telegram.ui.ActionBar.AlertDialog.Builder(getParentActivity())
                .setTitle(getString(R.string.IconPackCreate))
                .setView(frame)
                .setPositiveButton(getString(R.string.Create), (d, w) -> {
                    String name = edit.getText().toString().trim();
                    if (name.isEmpty()) {
                        return;
                    }
                    try {
                        presentFragment(new IconPackEditorActivity(IconPackStore.createPack(name, "")));
                    } catch (Exception e) {
                        BulletinFactory.of(this).createSimpleBulletin(R.raw.error, String.valueOf(e.getMessage())).show();
                    }
                })
                .setNegativeButton(getString(R.string.Cancel), null)
                .show();
    }

    @Override
    public void onResume() {
        super.onResume();
        updateRows();
    }

    private void applyChange() {
        updateRows();
        if (getParentLayout() != null) {
            getParentLayout().rebuildAllFragmentViews(false, false);
        }
        BulletinFactory.of(this).createSimpleBulletin(R.raw.info, getString(R.string.RestartAppToTakeEffect)).show();
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position >= baseStartRow && position < baseStartRow + 3) {
            IconPackStore.activatePack(null);
            NaConfig.INSTANCE.getIconReplacements().setConfigInt(position - baseStartRow);
            applyChange();
        } else if (position == createRow) {
            createPack();
        } else if (position == installRow) {
            PackImport.pick(this);
        } else if (position >= customStartRow && position < customStartRow + packs.size()) {
            IconPackStore.PackInfo pack = packs.get(position - customStartRow);
            // tapping the active pack turns it off, falling back to the selected base pack
            IconPackStore.activatePack(pack.id.equals(IconPackStore.getActivePackId()) ? null : pack.id);
            applyChange();
        }
    }

    @Override
    protected boolean onItemLongClick(View view, int position, float x, float y) {
        if (position < customStartRow || position >= customStartRow + packs.size()) {
            return super.onItemLongClick(view, position, x, y);
        }
        IconPackStore.PackInfo pack = packs.get(position - customStartRow);
        ItemOptions options = ItemOptions.makeOptions(this, view);
        options.add(R.drawable.msg_edit, getString(R.string.Edit), () -> presentFragment(new IconPackEditorActivity(pack.id)));
        options.add(R.drawable.msg_share, getString(R.string.ShareFile), () -> IconPackEditorActivity.sharePack(this, pack.id));
        options.add(R.drawable.msg_delete, getString(R.string.Delete), true, () -> {
            if (getParentActivity() == null) return;
            showDialog(new AlertDialog.Builder(getParentActivity())
                    .setTitle(getString(R.string.Delete))
                    .setMessage(LocaleController.formatString(R.string.IconPackDeleteConfirm, pack.name))
                    .setPositiveButton(getString(R.string.Delete), (dialog, which) -> {
                        IconPackStore.deletePack(pack.id);
                        applyChange();
                    })
                    .setNegativeButton(getString(R.string.Cancel), null)
                    .create());
        });
        if (LocaleController.isRTL) {
            options.setGravity(Gravity.LEFT);
        }
        options.show();
        return true;
    }

    private class ListAdapter extends BaseListAdapter {
        ListAdapter(Context context) {
            super(context);
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return super.onCreateViewHolder(parent, viewType);
        }

        @Override
        public int getItemViewType(int position) {
            if (position == baseHeaderRow || position == customHeaderRow) return TYPE_HEADER;
            if (position == baseShadowRow || position == hintRow) return TYPE_INFO_PRIVACY;
            if (position == installRow || position == createRow) return TYPE_TEXT;
            return TYPE_RADIO;
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, boolean partial) {
            switch (holder.getItemViewType()) {
                case TYPE_HEADER: {
                    HeaderCell cell = (HeaderCell) holder.itemView;
                    cell.setText(getString(position == baseHeaderRow ? R.string.BasePacks : R.string.IconPacks));
                    break;
                }
                case TYPE_INFO_PRIVACY: {
                    TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                    cell.setText(getString(position == baseShadowRow ? R.string.BaseIconPackInfo : R.string.IconPacksHint));
                    break;
                }
                case TYPE_TEXT: {
                    TextCell cell = (TextCell) holder.itemView;
                    cell.setColors(Theme.key_windowBackgroundWhiteBlueText4, Theme.key_windowBackgroundWhiteBlueText4);
                    if (position == createRow) {
                        cell.setTextAndIcon(getString(R.string.IconPackCreate), R.drawable.msg_edit, true);
                    } else {
                        cell.setTextAndIcon(getString(R.string.IconPackFromFile), R.drawable.msg_add, false);
                    }
                    break;
                }
                case TYPE_RADIO: {
                    TextRadioCell cell = (TextRadioCell) holder.itemView;
                    String activeId = IconPackStore.getActivePackId();
                    if (position >= baseStartRow && position < baseStartRow + 3) {
                        int index = position - baseStartRow;
                        String[] names = {getString(R.string.Default), getString(R.string.IconReplacementSolar), getString(R.string.IconReplacementRemix)};
                        cell.setTextAndCheck(names[index], activeId == null && NaConfig.INSTANCE.getIconReplacements().Int() == index, index < 2);
                    } else {
                        IconPackStore.PackInfo pack = packs.get(position - customStartRow);
                        boolean checked = pack.id.equals(activeId);
                        boolean divider = position != customStartRow + packs.size() - 1;
                        if (android.text.TextUtils.isEmpty(pack.author)) {
                            cell.setTextAndCheck(pack.name, checked, divider);
                        } else {
                            cell.setTextAndValueAndCheck(pack.name, pack.author, checked, false, divider);
                        }
                    }
                    break;
                }
            }
        }
    }
}
