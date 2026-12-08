package tw.nekomimi.nekogram.ui.icons;

import android.annotation.SuppressLint;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;

import androidx.annotation.Nullable;

import xyz.nextalone.nagram.NaConfig;

@SuppressLint("UseCompatLoadingForDrawables")
public class IconsResources extends Resources {

    public static final int ICON_REPLACE_SOLAR = 1;
    public static final int ICON_REPLACE_REMIX = 2;
    private int _iconsType = -1;

    public IconsResources(Resources resources) {
        super(resources.getAssets(), resources.getDisplayMetrics(), resources.getConfiguration());
    }

    @Override
    public Drawable getDrawable(int id) throws NotFoundException {
        return getDrawable(id, null);
    }

    @Override
    public Drawable getDrawable(int id, @Nullable Theme theme) throws NotFoundException {
        Drawable drawable;
        try {
            drawable = super.getDrawable(getConversion(id), theme);
        } catch (NotFoundException e) {
            drawable = super.getDrawable(id, theme);
        }
        return withPack(id, drawable);
    }

    @Nullable
    @Override
    public Drawable getDrawableForDensity(int id, int density, @Nullable Theme theme) {
        Drawable drawable;
        try {
            drawable = super.getDrawableForDensity(getConversion(id), density, theme);
        } catch (NotFoundException e) {
            drawable = super.getDrawableForDensity(id, density, theme);
        }
        return withPack(id, drawable);
    }

    @Nullable
    @Override
    public Drawable getDrawableForDensity(int id, int density) throws NotFoundException {
        return getDrawableForDensity(id, density, null);
    }

    /** A custom .icons pack wins over Solar/Remix; icons it lacks keep the base set. */
    private Drawable withPack(int id, Drawable base) {
        Drawable custom = IconPackStore.getDrawable(this, id, base);
        return custom != null ? custom : base;
    }

    private int getConversion(int icon) {
        return getConversion(icon, -1);
    }

    private int getConversion(int icon, int forcedIconsType) {
        if (_iconsType == -1) {
            _iconsType = NaConfig.INSTANCE.getIconReplacements().Int();
        }

        int consideredIconsType = forcedIconsType == -1 ? _iconsType : forcedIconsType;

        return BaseIconPacks.getConversion(icon, consideredIconsType);
    }
}
