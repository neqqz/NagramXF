package com.exteragram.messenger.pillstack.custom;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;

import com.exteragram.messenger.pillstack.core.PillStackConfig;
import com.exteragram.messenger.pillstack.ui.PillStackPreferencesActivity;
import com.exteragram.messenger.pillstack.ui.pills.BasePill;
import com.exteragram.messenger.pillstack.ui.pills.crypto.utils.ColoredBackground;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedTextView;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Stories.recorder.Weather;

/** A pill described by a .pill file. Behaviour follows exteraGram's, without the editor. */
public class CustomPill extends BasePill implements NotificationCenter.NotificationCenterDelegate {

    private final int pillId;
    private final LinearLayout layout;
    private final ImageView iconView;
    private final AnimatedTextView textView;
    private CustomPillResult result;
    private boolean requestInFlight;

    public CustomPill(Context context, Theme.ResourcesProvider resourcesProvider, int pillId) {
        super(context, resourcesProvider);
        this.pillId = pillId;

        layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER);
        layout.setMinimumWidth(dp(48));
        layout.setPadding(dp(8), 0, dp(8), 0);
        addView(layout, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 28,
                Gravity.CENTER_VERTICAL | (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT)));

        iconView = new ImageView(context);
        iconView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        layout.addView(iconView, LayoutHelper.createLinear(16, 16, Gravity.CENTER_VERTICAL, 0, 0, 4, 0));

        textView = new AnimatedTextView(context, true, true, true);
        textView.setTextSize(dp(13));
        textView.setIncludeFontPadding(false);
        textView.setTypeface(AndroidUtilities.bold());
        textView.adaptWidth = true;
        textView.setMaxWidth(dp(150));
        layout.addView(textView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

        setLoadingTargetView(layout);
        ScaleStateListAnimator.apply(layout);
        CustomPillResult cached = CustomPillStore.getResult(pillId);
        if (cached != null) {
            setResult(cached, false);
        } else {
            updateColors();
        }
    }

    @Override
    public int getPillId() {
        return pillId;
    }

    @Override
    public long getRefreshInterval() {
        CustomPillSpec spec = CustomPillStore.get(pillId);
        if (spec == null) return 0;
        if (spec.http) return spec.refresh * 1000L;
        return CustomPillResult.usesClock(spec) ? 60_000L : 0;
    }

    @Override
    public void onUpdateData(boolean force) {
        CustomPillSpec spec = CustomPillStore.get(pillId);
        if (spec == null) return;
        if (!spec.http) {
            CustomPillResult built = CustomPillResult.build(spec, null);
            CustomPillStore.putResult(pillId, built);
            markDataUpdated();
            setResult(built, false);
            return;
        }
        CustomPillResult cached = CustomPillStore.getResult(pillId);
        if (!force && cached != null && !(spec.refresh > 0 && isRefreshDue())) {
            setResult(cached, false);
            return;
        }
        if (requestInFlight) return;
        requestInFlight = true;
        startLoading();
        CustomPillFetcher.fetch(spec, CustomPillStore.getSecrets(pillId), response -> {
            requestInFlight = false;
            CustomPillSpec current = CustomPillStore.get(pillId);
            if (current == null) {
                stopLoading();
                return;
            }
            CustomPillResult built = CustomPillResult.build(current, response);
            if (built.state == CustomPillResult.STATE_DATA) {
                CustomPillStore.putResponse(pillId, response);
                CustomPillStore.putResult(pillId, built);
                markDataUpdated();
            }
            setResult(built, true);
        });
    }

    private void setResult(CustomPillResult value, boolean animate) {
        result = value;
        stopLoading();
        if (animate) animateSizeChange();
        String text;
        int iconRes = 0;
        if (value.state == CustomPillResult.STATE_LOCATION) {
            iconRes = R.drawable.filled_location;
            text = getString(R.string.WeatherLocationPermissionGrant);
        } else if (value.state == CustomPillResult.STATE_ERROR) {
            iconRes = R.drawable.msg_retry;
            text = value.status > 0 ? "HTTP " + value.status : getString(R.string.Retry);
        } else {
            text = value.text;
            // shortcut: custom (premium) emoji icons are not drawn, add when the editor is ported.
            if (value.icon != null && value.icon.isEmoji()) {
                text = value.icon.value + " " + text;
            } else if (value.icon != null && value.icon.isRes()) {
                iconRes = CustomPillStore.resolveIconRes(value.icon.value);
            }
        }
        iconView.setVisibility(iconRes != 0 ? VISIBLE : GONE);
        if (iconRes != 0) iconView.setImageResource(iconRes);
        textView.setText(Emoji.replaceEmoji(text, textView.getPaint().getFontMetricsInt(), false), animate);
        updateColors();
    }

    @Override
    public void updateColors() {
        String color = result != null ? result.color : CustomPillSpec.COLOR_NEUTRAL;
        int foreground;
        if (CustomPillSpec.COLOR_NEUTRAL.equals(color)) {
            foreground = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
            Drawable background = Theme.createRoundRectDrawable(dp(14), getThemedColor(Theme.key_windowBackgroundWhiteBlackText, 0.08f));
            layout.setBackground(background);
        } else {
            PillColors colors = PillColors.get(color);
            foreground = colors.foreground();
            layout.setBackground(new ColoredBackground(colors.top(), colors.bottom()));
        }
        textView.setTextColor(foreground);
        iconView.setColorFilter(foreground);
        updateLoadingColors();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.pillStackSettingsChanged);
        if (PillStackConfig.checkAndClearPendingUpdate(pillId) || CustomPillStore.getResult(pillId) == null) {
            onUpdateData(true);
        } else {
            onUpdateData(false);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.pillStackSettingsChanged);
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.pillStackSettingsChanged && PillStackConfig.shouldUpdatePill(args, pillId)) {
            PillStackConfig.checkAndClearPendingUpdate(pillId);
            onUpdateData(true);
        }
    }

    @Override
    public void onPillClicked() {
        CustomPillSpec spec = CustomPillStore.get(pillId);
        if (spec == null || requestInFlight) return;
        if (result != null && result.state == CustomPillResult.STATE_LOCATION) {
            Weather.getUserLocation(true, location -> {
                if (location != null) onUpdateData(true);
            });
        } else if (result == null || result.state == CustomPillResult.STATE_ERROR || CustomPillSpec.TAP_REFRESH.equals(spec.tap)) {
            onUpdateData(true);
        } else if (CustomPillSpec.TAP_LINK.equals(spec.tap)) {
            if (CustomPillSpec.isValidLink(result.link)) Browser.openUrl(getContext(), result.link);
        } else if (CustomPillSpec.TAP_COPY.equals(spec.tap)) {
            AndroidUtilities.addToClipboard(result.text);
        } else if (CustomPillSpec.TAP_DETAILS.equals(spec.tap)) {
            onPillLongClicked();
        }
    }

    @Override
    public boolean onPillLongClicked() {
        BaseFragment fragment = LaunchActivity.getSafeLastFragment();
        if (fragment == null) return false;
        ItemOptions options = ItemOptions.makeOptions(fragment, this);
        if (result != null) {
            for (String[] detail : result.details) {
                String line = TextUtils.join(": ", detail);
                options.add(R.drawable.msg_info, line, () -> AndroidUtilities.addToClipboard(line));
            }
        }
        options.add(R.drawable.msg_retry, getString(R.string.Refresh), () -> onUpdateData(true));
        options.add(R.drawable.msg_settings, getString(R.string.Settings), () -> fragment.presentFragment(new PillStackPreferencesActivity()));
        options.add(R.drawable.msg_delete, getString(R.string.Delete), () -> CustomPillStore.delete(pillId));
        options.setDrawScrim(false)
                .setGravity(LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT)
                .setDimAlpha(0)
                .show();
        return true;
    }
}
