package com.example.tibimarche.ui.market;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.example.tibimarche.R;
import com.example.tibimarche.Services.ServerList;
import com.example.tibimarche.models.Currency;
import com.example.tibimarche.models.ServerType;
import com.example.tibimarche.models.Vocation;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.slider.RangeSlider;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Market filter dialog (res/layout/dialog_market_filter.xml), opened by the filter button.
 * It shows the buyer's current choices from a MarketFilter, and when the buyer taps Apply it writes
 * the new choices back into that same MarketFilter and calls onApplied (the Market then redraws the list).
 * "Clear" removes every filter.
 */
public final class MarketFilterDialog {

    /** Called after Apply or Clear, so the Market can redraw its list. */
    public interface OnApplied {
        void onApplied();
    }

    /** Highest level a character can type in the Level box (same limit as the rest of the app). */
    private static final int MAX_LEVEL = 5000;

    private MarketFilterDialog() {
        // only the static show() method
    }

    /**
     * Opens the dialog.
     * @param highestPrice the most expensive item in the Market, already in the buyer's currency
     *                     (the price bar goes from 0 to this)
     */
    public static void show(@NonNull Activity activity, @NonNull MarketFilter filter, double highestPrice,
                            @NonNull Currency currency, @NonNull OnApplied onApplied) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_market_filter, null);

        MaterialAutoCompleteTextView acServer = view.findViewById(R.id.acFilterServer);
        MaterialAutoCompleteTextView acServerType = view.findViewById(R.id.acFilterServerType);
        MaterialAutoCompleteTextView acVocation = view.findViewById(R.id.acFilterVocation);
        TextInputLayout tilLevel = view.findViewById(R.id.tilFilterLevel);
        TextView etLevel = view.findViewById(R.id.etFilterLevel);
        TextView tvPrice = view.findViewById(R.id.tvFilterPrice);
        RangeSlider slider = view.findViewById(R.id.sliderFilterPrice);

        String any = activity.getString(R.string.filter_any);

        // ----- Server: pick from the list ("Any" + every server), same as Server type and Vocation -----
        List<String> servers = new ArrayList<>();
        servers.add(any);
        servers.addAll(ServerList.ALL);
        acServer.setSimpleItems(servers.toArray(new String[0]));
        acServer.setText(filter.server == null ? any : filter.server, false);

        // ----- Server type: "Any" + every type -----
        List<String> types = new ArrayList<>();
        types.add(any);
        for (ServerType type : ServerType.values()) {
            types.add(type.toString());
        }
        acServerType.setSimpleItems(types.toArray(new String[0]));
        acServerType.setText(filter.serverType == null ? any : filter.serverType.toString(), false);

        // ----- Vocation: "Any" + each vocation (Vocation.ANY itself is not a choice: it means "for everyone") -----
        List<String> vocations = new ArrayList<>();
        vocations.add(any);
        for (Vocation vocation : Vocation.values()) {
            if (vocation != Vocation.ANY) {
                vocations.add(vocation.toString());
            }
        }
        acVocation.setSimpleItems(vocations.toArray(new String[0]));
        acVocation.setText(filter.vocation == null ? any : filter.vocation.toString(), false);

        // ----- Level -----
        if (filter.maxLevel > 0) {
            etLevel.setText(String.valueOf(filter.maxLevel));
        }

        // ----- Price bar: from 0 to the highest price (rounded up), steps of 1 -----
        float top = (float) Math.max(1, Math.ceil(highestPrice));
        slider.setValueFrom(0f);
        slider.setValueTo(top);
        slider.setStepSize(1f);
        float from = 0f;
        float to = top;
        // Keep the old range only if it was chosen in the same currency (else start with the whole bar).
        if (filter.minPrice != null && filter.maxPrice != null && filter.priceCurrency == currency) {
            from = (float) Math.max(0, Math.min(Math.floor(filter.minPrice), top));
            to = (float) Math.max(from, Math.min(Math.ceil(filter.maxPrice), top));
        }
        slider.setValues(from, to);
        showPriceText(activity, tvPrice, slider, currency);
        slider.addOnChangeListener((s, value, fromUser) -> showPriceText(activity, tvPrice, slider, currency));

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.filter_title)
                .setView(view)
                .setNegativeButton(R.string.filter_cancel, null)
                .setNeutralButton(R.string.filter_clear, (d, which) -> {
                    filter.clear();
                    onApplied.onApplied();
                })
                .setPositiveButton(R.string.filter_apply, null)   // set below, so a wrong value keeps it open
                .create();
        dialog.show();

        // Apply: check the server and level first. If one is wrong, show the error and stay open.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            tilLevel.setError(null);
            // "Any" = no server filter. The list only has real servers, so no check is needed.
            String serverText = textOf(acServer);
            String server = serverText.equals(any) ? null : ServerList.find(serverText);

            int level = 0;
            String levelText = textOf(etLevel);
            if (!levelText.isEmpty()) {
                try {
                    level = Integer.parseInt(levelText);
                } catch (NumberFormatException e) {
                    level = -1;
                }
                if (level < 1 || level > MAX_LEVEL) {
                    tilLevel.setError(activity.getString(R.string.filter_level_invalid));
                    return;
                }
            }

            // Everything is fine: save the choices in the filter.
            filter.server = server;
            filter.serverType = findType(textOf(acServerType));
            filter.vocation = findVocation(textOf(acVocation));
            filter.maxLevel = level;

            List<Float> values = slider.getValues();
            float low = values.get(0);
            float high = values.get(1);
            if (low <= 0f && high >= top) {
                filter.clearPrice();   // the whole bar = no price filter
            } else {
                filter.minPrice = (double) low;
                filter.maxPrice = (double) high;
                filter.priceCurrency = currency;
            }

            dialog.dismiss();
            onApplied.onApplied();
        });
    }

    /** "From 10.00 CAD to 80.00 CAD" under the price bar. */
    private static void showPriceText(@NonNull Activity activity, @NonNull TextView tvPrice,
                                      @NonNull RangeSlider slider, @NonNull Currency currency) {
        List<Float> values = slider.getValues();
        tvPrice.setText(activity.getString(R.string.filter_price_range,
                money(values.get(0), currency), money(values.get(1), currency)));
    }

    @NonNull
    private static String money(float amount, @NonNull Currency currency) {
        return String.format(Locale.CANADA, "%.2f %s", amount, currency.name());
    }

    /** "Open PvP" -> ServerType.OPEN_PVP; "Any" (or unknown) -> null. */
    private static ServerType findType(@NonNull String text) {
        for (ServerType type : ServerType.values()) {
            if (type.toString().equals(text)) {
                return type;
            }
        }
        return null;
    }

    /** "Knight" -> Vocation.KNIGHT; "Any" (or unknown) -> null. */
    private static Vocation findVocation(@NonNull String text) {
        for (Vocation vocation : Vocation.values()) {
            if (vocation != Vocation.ANY && vocation.toString().equals(text)) {
                return vocation;
            }
        }
        return null;
    }

    @NonNull
    private static String textOf(@NonNull TextView box) {
        return box.getText() == null ? "" : box.getText().toString().trim();
    }
}
