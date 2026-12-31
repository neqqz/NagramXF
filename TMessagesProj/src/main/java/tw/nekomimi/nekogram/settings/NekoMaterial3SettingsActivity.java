package tw.nekomimi.nekogram.settings;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.R;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.SeekBarView;
import org.telegram.ui.Components.Switch;

import tw.nekomimi.nekogram.config.CellGroup;
import tw.nekomimi.nekogram.config.cell.AbstractConfigCell;
import tw.nekomimi.nekogram.config.cell.ConfigCellHeader;
import tw.nekomimi.nekogram.config.cell.ConfigCellSelectBox;
import tw.nekomimi.nekogram.config.cell.ConfigCellTextCheck;
import xyz.nextalone.nagram.NaConfig;

@SuppressWarnings({"unused", "FieldCanBeLocal"})
public class NekoMaterial3SettingsActivity extends BaseNekoXSettingsActivity {

    public static final int TOTAL_STYLES = 9;

    private ListAdapter listAdapter;
    private final CellGroup cellGroup = new CellGroup(this);

    private final AbstractConfigCell headerMd3 = cellGroup.appendCell(new ConfigCellHeader(getString(R.string.MaterialDesign3)));
    private final AbstractConfigCell newLoadingStyleRow = cellGroup.appendCell(
            new ConfigCellTextCheck(NaConfig.INSTANCE.getNewLoadingStyle(), null, getString(R.string.NewLoadingStyle)));
    private final AbstractConfigCell sliderStyleRow = cellGroup.appendCell(
            new ConfigCellSelectBox("SliderStyle", NaConfig.INSTANCE.getSliderStyle(), new String[]{
                    getString(R.string.Default),
                    getString(R.string.StyleModern),
                    getString(R.string.StyleMaterialDesign3)
            }, null));
    private final AbstractConfigCell switchStyleRow = cellGroup.appendCell(
            new ConfigCellSelectBox("SwitchStyle", NaConfig.INSTANCE.getSwitchStyle(), new String[]{
                    getString(R.string.Default),
                    getString(R.string.StyleMaterialDesign3),
                    getString(R.string.StyleOneUI)
            }, null));
    private final AbstractConfigCell enterAnimationRow = cellGroup.appendCell(
            new ConfigCellTextCheck(NaConfig.INSTANCE.getMaterial3EnterAnimation(), null, getString(R.string.Material3EnterAnimation)));
    private final AbstractConfigCell newChatHeaderStyleRow = cellGroup.appendCell(
            new ConfigCellTextCheck(NaConfig.INSTANCE.getNewChatHeaderStyle(), null, getString(R.string.NewChatHeaderStyle)));
    private final AbstractConfigCell newNavigationBarStyleRow = cellGroup.appendCell(
            new ConfigCellTextCheck(NaConfig.INSTANCE.getNewNavigationBarStyle(), null, getString(R.string.BottomNavigationBarMode)));
    private final AbstractConfigCell newFabStyleRow = cellGroup.appendCell(
            new ConfigCellTextCheck(NaConfig.INSTANCE.getNewFabStyle(), null, getString(R.string.NewFabStyle)));
    private final AbstractConfigCell newProfileActionsStyleRow = cellGroup.appendCell(
            new ConfigCellTextCheck(NaConfig.INSTANCE.getNewProfileActionsStyle(), null, getString(R.string.NewProfileActionsStyle)));
    private final AbstractConfigCell newPlayerStyleRow = cellGroup.appendCell(
            new ConfigCellTextCheck(NaConfig.INSTANCE.getNewPlayerStyle(), null, getString(R.string.NewPlayerStyle)));

    public static int getEnabledCount() {
        int count = 0;
        if (NaConfig.INSTANCE.getMaterial3EnterAnimation().Bool()) count++;
        if (NaConfig.INSTANCE.getNewLoadingStyle().Bool()) count++;
        if (NaConfig.INSTANCE.getSliderStyle().Int() == SeekBarView.SLIDER_STYLE_MD3) count++;
        if (NaConfig.INSTANCE.getSwitchStyle().Int() == Switch.SWITCH_STYLE_MD3) count++;
        if (NaConfig.INSTANCE.getNewChatHeaderStyle().Bool()) count++;
        if (NaConfig.INSTANCE.getNewNavigationBarStyle().Bool()) count++;
        if (NaConfig.INSTANCE.getNewFabStyle().Bool()) count++;
        if (NaConfig.INSTANCE.getNewProfileActionsStyle().Bool()) count++;
        if (NaConfig.INSTANCE.getNewPlayerStyle().Bool()) count++;
        return count;
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        View view = super.createView(context);
        listAdapter = new ListAdapter(context);
        listView.setAdapter(listAdapter);
        setupDefaultListeners();
        return view;
    }

    @Override
    protected void handleCellClick(View view, int position, float x, float y) {
        super.handleCellClick(view, position, x, y);
        if (parentLayout != null) {
            parentLayout.rebuildFragments(0);
        }
    }

    @Override
    protected RecyclerListView.SelectionAdapter getListAdapter() {
        return listAdapter;
    }

    @Override
    protected CellGroup getCellGroup() {
        return cellGroup;
    }

    @Override
    protected String getSettingsPrefix() {
        return "material3";
    }

    @Override
    public String getTitle() {
        return getString(R.string.MaterialDesign3);
    }

    private class ListAdapter extends BaseListAdapter {
        public ListAdapter(Context context) {
            super(context);
        }
    }
}
