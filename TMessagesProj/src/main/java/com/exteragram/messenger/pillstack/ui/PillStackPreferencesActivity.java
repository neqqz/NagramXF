package com.exteragram.messenger.pillstack.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.exteragram.messenger.pillstack.core.PillRegistry;
import com.exteragram.messenger.pillstack.core.PillStackConfig;

import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.messenger.LocaleController;
import com.exteragram.messenger.pillstack.custom.CustomPillIO;
import com.exteragram.messenger.pillstack.custom.CustomPillSpec;
import com.exteragram.messenger.pillstack.custom.CustomPillStore;
import com.exteragram.messenger.pillstack.custom.CustomPillTemplates;
import com.exteragram.messenger.pillstack.custom.ui.CustomPillEditorActivity;
import com.exteragram.messenger.pillstack.custom.ui.PillImportSheet;
import com.exteragram.messenger.pillstack.custom.ui.PillTemplatesSheet;
import org.telegram.messenger.AndroidUtilities;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import androidx.recyclerview.widget.DiffUtil;

import tw.nekomimi.nekogram.settings.BaseReorderManagerActivity;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;

public class PillStackPreferencesActivity extends BaseReorderManagerActivity {

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    private static final int MENU_RESET = 1;

    private int settingsHeaderRow;
    private int infiniteScrollingRow;

    private int settingsShadowRow;

    private int activeHeaderRow;
    private int activeRowStart;
    private int activeRowEnd;

    private int createRow;
    private int installRow;
    private int activeShadowRow;

    private int hiddenHeaderRow;
    private int hiddenRowStart;
    private int hiddenRowEnd;

    private final HashMap<Integer, ItemInfo> itemDetails = new HashMap<>();

    private ActionBarMenuItem resetItem;

    private static final class ItemInfo {
        final CharSequence name;
        final int iconRes;
        final int iconColorTop;
        final int iconColorBottom;

        ItemInfo(CharSequence name, int iconRes, int iconColorTop, int iconColorBottom) {
            this.name = name;
            this.iconRes = iconRes;
            this.iconColorTop = iconColorTop;
            this.iconColorBottom = iconColorBottom;
        }
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.PillStackPills);
    }

    @Override
    protected String getKey() {
        return "pillstack";
    }

    @Override
    public boolean onFragmentCreate() {
        for (PillRegistry.PillInfo info : PillRegistry.getRegisteredPills()) {
            itemDetails.put(info.id(), new ItemInfo(info.name(), info.iconRes(), info.iconColorTop(), info.iconColorBottom()));
        }
        return super.onFragmentCreate();
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, android.content.Intent data) {
        tw.nekomimi.nekogram.helpers.PackImport.onResult(this, requestCode, resultCode, data, this::refreshPills);
        super.onActivityResultFragment(requestCode, resultCode, data);
    }

    private void refreshPills() {
        itemDetails.clear();
        for (PillRegistry.PillInfo info : PillRegistry.getRegisteredPills()) {
            itemDetails.put(info.id(), new ItemInfo(info.name(), info.iconRes(), info.iconColorTop(), info.iconColorBottom()));
        }
        updateRows();
    }

    @Override
    public void onResume() {
        super.onResume();
        // the editor may have created or renamed a pill while this screen was in the back stack
        if (fragmentView != null) {
            refreshPills();
        }
    }

    @Override
    public View createView(Context context) {
        View view = super.createView(context);

        resetItem = addResetMenuItem(MENU_RESET);
        resetItem.setOnClickListener(v -> resetToDefault());
        updateResetButtonVisibility();

        attachReorder(new ReorderDelegate() {
            @Override
            public boolean isDraggable(int position) {
                return isInActiveSection(position) || isInHiddenSection(position);
            }

            @Override
            public boolean isSameSection(int from, int to) {
                return (isInActiveSection(from) && isInActiveSection(to))
                        || (isInHiddenSection(from) && isInHiddenSection(to));
            }

            @Override
            public void onMove(int from, int to) {
                if (isInActiveSection(from) && isInActiveSection(to)) {
                    int a = from - activeRowStart;
                    int b = to - activeRowStart;
                    if (a >= 0 && a < PillStackConfig.activePills.size()
                            && b >= 0 && b < PillStackConfig.activePills.size()) {
                        Integer moved = PillStackConfig.activePills.remove(a);
                        PillStackConfig.activePills.add(b, moved);
                        listAdapter.notifyItemMoved(from, to);
                    }
                } else if (isInHiddenSection(from) && isInHiddenSection(to)) {
                    int a = from - hiddenRowStart;
                    int b = to - hiddenRowStart;
                    if (a >= 0 && a < PillStackConfig.hiddenPills.size()
                            && b >= 0 && b < PillStackConfig.hiddenPills.size()) {
                        Integer moved = PillStackConfig.hiddenPills.remove(a);
                        PillStackConfig.hiddenPills.add(b, moved);
                        listAdapter.notifyItemMoved(from, to);
                    }
                }
            }

            @Override
            public void onReorderFinished() {
                PillStackConfig.savePillsLayout();
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.pillStackLayoutChanged);
                updateResetButtonVisibility();
                listAdapter.notifyDataSetChanged();
            }
        });

        return view;
    }

    private boolean isInActiveSection(int position) {
        return activeRowStart != -1 && position >= activeRowStart && position <= activeRowEnd;
    }

    private boolean isInHiddenSection(int position) {
        return hiddenRowStart != -1 && position >= hiddenRowStart && position <= hiddenRowEnd;
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    @Override
    protected void updateRows() {
        rebuildRows();
        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
    }

    private void rebuildRows() {
        super.updateRows();
        deduplicatePills();

        settingsHeaderRow = addRow();
        infiniteScrollingRow = addRow("pillStackInfiniteScrolling");

        boolean hasActive = !PillStackConfig.activePills.isEmpty();
        boolean hasHidden = !PillStackConfig.hiddenPills.isEmpty();
        settingsShadowRow = addRow();

        activeHeaderRow = addRow();
        activeRowStart = -1;
        activeRowEnd = -1;
        if (hasActive) {
            activeRowStart = rowCount;
            for (int i = 0; i < PillStackConfig.activePills.size(); i++) {
                addRow();
            }
            activeRowEnd = rowCount - 1;
        }
        createRow = addRow();
        installRow = addRow();
        activeShadowRow = addRow();

        hiddenHeaderRow = -1;
        hiddenRowStart = -1;
        hiddenRowEnd = -1;
        if (hasHidden) {
            hiddenHeaderRow = addRow();
            hiddenRowStart = rowCount;
            for (int i = 0; i < PillStackConfig.hiddenPills.size(); i++) {
                addRow();
            }
            hiddenRowEnd = rowCount - 1;
        }
    }

    private void deduplicatePills() {
        HashSet<Integer> seen = new HashSet<>();
        boolean changed = deduplicate(PillStackConfig.hiddenPills, seen) | deduplicate(PillStackConfig.activePills, seen);
        if (changed) {
            PillStackConfig.savePillsLayout();
        }
    }

    private boolean deduplicate(ArrayList<Integer> list, HashSet<Integer> seen) {
        ArrayList<Integer> filtered = new ArrayList<>(list.size());
        boolean removed = false;
        for (Integer id : list) {
            if (seen.add(id)) {
                filtered.add(id);
            } else {
                removed = true;
            }
        }
        if (removed) {
            list.clear();
            list.addAll(filtered);
        }
        return removed;
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position == infiniteScrollingRow) {
            PillStackConfig.infiniteScrolling = !PillStackConfig.infiniteScrolling;
            PillStackConfig.editor.putBoolean("infiniteScrolling", PillStackConfig.infiniteScrolling).apply();
            ((TextCheckCell) view).setChecked(PillStackConfig.infiniteScrolling);
            return;
        }
        if (position == createRow) {
            createPill();
            return;
        }
        if (position == installRow) {
            tw.nekomimi.nekogram.helpers.PackImport.pick(this);
            return;
        }
        Integer pillId = getPillIdAtRow(position);
        if (pillId == null) return;
        showPillOptions(pillId, view);
    }

    @Override
    protected boolean onItemLongClick(View view, int position, float x, float y) {
        Integer pillId = getPillIdAtRow(position);
        if (pillId == null) return super.onItemLongClick(view, position, x, y);
        showPillOptions(pillId, view);
        return true;
    }

    private void showPillOptions(int pillId, View anchor) {
        boolean active = PillStackConfig.activePills.contains(pillId);
        boolean hidden = PillStackConfig.hiddenPills.contains(pillId);
        ItemOptions options = ItemOptions.makeOptions(this, anchor);
        if (active) {
            options.add(R.drawable.menu_hide_gift, getString(R.string.Hide), () -> toggleLater(pillId));
        } else if (hidden) {
            options.add(R.drawable.msg_view_file, getString(R.string.Show), () -> toggleLater(pillId));
        }
        if (pillId == PillStackConfig.PillType.WEATHER.id) {
            options.add(R.drawable.msg_settings, getString(R.string.Settings),
                    () -> presentFragment(new com.exteragram.messenger.pillstack.ui.pills.weather.WeatherSettingsActivity()));
        }
        CustomPillSpec spec = CustomPillStore.get(pillId);
        if (spec != null) {
            options.add(R.drawable.msg_edit, getString(R.string.Edit), () -> presentFragment(new CustomPillEditorActivity(pillId)))
                    .add(R.drawable.msg_link, getString(R.string.CustomPillDuplicate), () -> duplicatePill(spec))
                    .add(R.drawable.msg_share, getString(R.string.ShareFile), () -> CustomPillIO.share(this, spec))
                    .add(R.drawable.msg_copy, getString(R.string.Copy), () -> CustomPillIO.copy(this, spec))
                    .add(R.drawable.msg_delete, getString(R.string.Delete), true, () -> confirmDeletePill(spec));
        }
        if (org.telegram.messenger.LocaleController.isRTL) {
            options.setGravity(android.view.Gravity.LEFT);
        }
        options.show();
    }

    private void toggleLater(int pillId) {
        AndroidUtilities.runOnUIThread(() -> {
            if (fragmentView != null) togglePill(pillId);
        }, 200);
    }

    private void createPill() {
        if (!CustomPillStore.canCreate()) {
            BulletinFactory.of(this).createErrorBulletin(LocaleController.formatString(R.string.CustomPillLimitReached, CustomPillStore.MAX_PILLS)).show();
            return;
        }
        showDialog(new PillTemplatesSheet(this,
                template -> presentFragment(new CustomPillEditorActivity(CustomPillTemplates.create(template.id()))),
                spec -> CustomPillIO.showImport(this, spec)));
    }

    private void duplicatePill(CustomPillSpec spec) {
        int id = CustomPillStore.allocateId();
        if (id == 0) {
            BulletinFactory.of(this).createErrorBulletin(LocaleController.formatString(R.string.CustomPillLimitReached, CustomPillStore.MAX_PILLS)).show();
            return;
        }
        CustomPillSpec copy = spec.copy();
        copy.id = id;
        String suffix = " " + getString(R.string.CustomPillCopySuffix);
        if (copy.name.length() + suffix.length() <= CustomPillSpec.MAX_NAME) {
            copy.name += suffix;
        }
        CustomPillStore.save(copy, false, CustomPillStore.getSecrets(spec.id), CustomPillStore.getResponse(spec.id));
        refreshPills();
    }

    private void confirmDeletePill(CustomPillSpec spec) {
        new AlertDialog.Builder(getParentActivity(), getResourceProvider())
                .setTitle(getString(R.string.CustomPillDeleteTitle))
                .setMessage(AndroidUtilities.replaceTags(LocaleController.formatString(R.string.CustomPillDeleteText, spec.name)))
                .setPositiveButton(getString(R.string.Delete), (d, w) -> {
                    CustomPillStore.delete(spec.id);
                    PillStackConfig.activePills.remove(Integer.valueOf(spec.id));
                    PillStackConfig.hiddenPills.remove(Integer.valueOf(spec.id));
                    itemDetails.remove(spec.id);
                    saveAndRefresh();
                })
                .setNegativeButton(getString(R.string.Cancel), null)
                .show();
    }

    private void togglePill(int pillId) {
        List<String> oldItems = buildItemIdentifiers();

        if (PillStackConfig.activePills.contains(pillId)) {
            PillStackConfig.activePills.remove(Integer.valueOf(pillId));
            if (!PillStackConfig.hiddenPills.contains(pillId)) {
                PillStackConfig.hiddenPills.add(0, pillId);
            }
        } else if (PillStackConfig.hiddenPills.contains(pillId)) {
            PillStackConfig.hiddenPills.remove(Integer.valueOf(pillId));
            PillStackConfig.activePills.add(pillId);
        }

        PillStackConfig.savePillsLayout();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.pillStackLayoutChanged);

        rebuildRows();

        List<String> newItems = buildItemIdentifiers();
        if (listAdapter != null) {
            DiffUtil.DiffResult result = DiffUtil.calculateDiff(new DiffUtil.Callback() {
                @Override public int getOldListSize() { return oldItems.size(); }
                @Override public int getNewListSize() { return newItems.size(); }
                @Override public boolean areItemsTheSame(int o, int n) { return oldItems.get(o).equals(newItems.get(n)); }
                @Override public boolean areContentsTheSame(int o, int n) { return false; }
            }, true);
            result.dispatchUpdatesTo(listAdapter);
        }
        updateResetButtonVisibility();
    }

    private Integer getPillIdAtRow(int position) {
        if (activeRowStart != -1 && position >= activeRowStart && position <= activeRowEnd) {
            int idx = position - activeRowStart;
            if (idx >= 0 && idx < PillStackConfig.activePills.size()) {
                return PillStackConfig.activePills.get(idx);
            }
        }
        if (hiddenRowStart != -1 && position >= hiddenRowStart && position <= hiddenRowEnd) {
            int idx = position - hiddenRowStart;
            if (idx >= 0 && idx < PillStackConfig.hiddenPills.size()) {
                return PillStackConfig.hiddenPills.get(idx);
            }
        }
        return null;
    }

    private void saveAndRefresh() {
        PillStackConfig.savePillsLayout();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.pillStackLayoutChanged);
        updateRows();
        updateResetButtonVisibility();
    }

    private List<String> buildItemIdentifiers() {
        List<String> items = new ArrayList<>(rowCount);
        for (int i = 0; i < rowCount; i++) {
            if (i == settingsHeaderRow) items.add("h_settings");
            else if (i == infiniteScrollingRow) items.add("c_infinite");
            else if (i == activeHeaderRow) items.add("h_active");
            else if (i == hiddenHeaderRow) items.add("h_hidden");
            else {
                Integer id = getPillIdAtRow(i);
                items.add(id != null ? "p_" + id : "x_" + i);
            }
        }
        return items;
    }

    private void updateResetButtonVisibility() {
        boolean isDefault = PillStackConfig.activePills.equals(PillStackConfig.getDefaultActivePills());
        updateResetButtonVisibility(resetItem, isDefault);
    }

    private void resetToDefault() {
        PillStackConfig.activePills.clear();
        PillStackConfig.activePills.addAll(PillStackConfig.getDefaultActivePills());
        PillStackConfig.hiddenPills.clear();
        for (PillRegistry.PillInfo info : PillRegistry.getRegisteredPills()) {
            if (!PillStackConfig.activePills.contains(info.id())) {
                PillStackConfig.hiddenPills.add(info.id());
            }
        }
        saveAndRefresh();
    }

    private class ListAdapter extends BaseListAdapter {
        ListAdapter(Context context) {
            super(context);
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            RecyclerView.ViewHolder holder = super.onCreateViewHolder(parent, viewType);
            clearRowBackgroundForRoundedSection(holder, viewType);
            return holder;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == settingsHeaderRow || position == activeHeaderRow || position == hiddenHeaderRow) {
                return TYPE_HEADER;
            }
            if (position == infiniteScrollingRow) {
                return TYPE_CHECK;
            }
            if (position == activeShadowRow) {
                return TYPE_INFO_PRIVACY;
            }
            if (position == settingsShadowRow) {
                return TYPE_SHADOW;
            }
            return TYPE_TEXT;
        }

        @SuppressLint("NotifyDataSetChanged")
        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, boolean partial) {
            int viewType = holder.getItemViewType();
            switch (viewType) {
                case TYPE_HEADER: {
                    HeaderCell headerCell = (HeaderCell) holder.itemView;
                    headerCell.applySeparatedHeadersStyle();
                    if (position == settingsHeaderRow) {
                        headerCell.setText(getString(R.string.Settings));
                    } else if (position == activeHeaderRow) {
                        headerCell.setText(getString(R.string.PillStackActivePills));
                    } else if (position == hiddenHeaderRow) {
                        headerCell.setText(getString(R.string.PillStackHiddenPills));
                    }
                    break;
                }
                case TYPE_CHECK: {
                    TextCheckCell cell = (TextCheckCell) holder.itemView;
                    cell.setTextAndCheck(getString(R.string.PillStackInfiniteScrolling),
                            PillStackConfig.infiniteScrolling, false);
                    break;
                }
                case TYPE_INFO_PRIVACY: {
                    ((TextInfoPrivacyCell) holder.itemView).setText(getString(R.string.PillStackPillsSettingsInfo));
                    break;
                }
                case TYPE_TEXT: {
                    TextCell cell = (TextCell) holder.itemView;
                    cell.setSubtitle(null);
                    if (position == createRow || position == installRow) {
                        cell.setColors(Theme.key_windowBackgroundWhiteBlueText4, Theme.key_windowBackgroundWhiteBlueText4);
                        cell.setTextAndIcon(position == createRow ? getString(R.string.CustomPillCreate) : getString(R.string.PillFromFile),
                                position == createRow ? R.drawable.msg_add : R.drawable.msg_download, false);
                        break;
                    }
                    cell.setColors(Theme.key_windowBackgroundWhiteGrayIcon, Theme.key_windowBackgroundWhiteBlackText);
                    Integer pillId = getPillIdAtRow(position);
                    ItemInfo info = pillId != null ? itemDetails.get(pillId) : null;
                    if (info != null) {
                        cell.setText(info.name, shouldDrawDivider(position));
                        cell.setColorfulIcon(info.iconColorTop, info.iconColorBottom, info.iconRes);
                        CustomPillSpec spec = CustomPillStore.get(pillId);
                        if (spec != null) {
                            String host = PillImportSheet.getHost(spec);
                            cell.setSubtitle(host == null ? getString(R.string.CustomPillSourceNone)
                                    : host + " · " + CustomPillEditorActivity.getRefreshName(spec.refresh));
                        }
                        applyReorderHandle(cell);
                    } else {
                        cell.setText("", shouldDrawDivider(position));
                    }
                    break;
                }
            }
        }

        private boolean shouldDrawDivider(int position) {
            if (position == activeRowEnd) return false;
            if (position == hiddenRowEnd) return false;
            return true;
        }
    }
}
