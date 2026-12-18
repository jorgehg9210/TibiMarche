package com.example.tibimarche.ui.market;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.tibimarche.R;
import com.example.tibimarche.Services.AdminItem;
import com.example.tibimarche.Services.CurrencyService;
import com.example.tibimarche.models.Currency;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Cards for the buyer Market list (BuyerHomeActivity). One card (res/layout/item_market_card.xml) per item.
 * Same style as AdminItemsAdapter: the screen gives it a list with {@link #submit}, and it draws the cards.
 */
public class MarketItemsAdapter extends RecyclerView.Adapter<MarketItemsAdapter.Holder> {

    /** Where Android serves the files in app/src/main/assets/. */
    private static final String ASSETS = "file:///android_asset/";

    private final List<AdminItem> items = new ArrayList<>();
    private final CurrencyService currencyService;

    /** The buyer's currency. Prices are stored in CAD and converted for display. */
    @NonNull private Currency currency = Currency.CAD;

    public MarketItemsAdapter(@NonNull CurrencyService currencyService) {
        this.currencyService = currencyService;
    }

    /** Replaces the cards with this list. */
    public void submit(@NonNull List<AdminItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    /** Redraws every price in this currency (also call it when new exchange rates arrive). */
    public void setCurrency(@NonNull Currency currency) {
        this.currency = currency;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_market_card, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        AdminItem item = items.get(position);

        h.name.setText(item.name);
        // e.g. "10.00 CAD" or "7.30 USD": the CAD price converted to the buyer's currency.
        h.price.setText(currencyService.formatConverted(item.price, currency));
        h.server.setText(item.server);
        loadImage(h.image, item.img);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /**
     * Shows the item picture with Glide (Glide also plays animated GIFs).
     *  - "http..." : a link (older items in Firebase) -> loaded as it is
     *  - otherwise : a picture inside the app, e.g. "items/axe.gif" -> loaded from the assets folder
     *  - empty     : a grey placeholder icon
     */
    private static void loadImage(@NonNull ImageView view, @NonNull String img) {
        if (img.isEmpty()) {
            Glide.with(view).clear(view);   // stop any old picture from a recycled card
            view.setImageResource(android.R.drawable.ic_menu_gallery);
        } else if (img.toLowerCase(Locale.ROOT).startsWith("http")) {
            Glide.with(view).load(img).into(view);
        } else {
            Glide.with(view).load(ASSETS + img).into(view);
        }
    }

    /** Holds the views of one card so they are only looked up once. */
    static class Holder extends RecyclerView.ViewHolder {
        final TextView name, price, server;
        final ImageView image;

        Holder(@NonNull View v) {
            super(v);
            name = v.findViewById(R.id.tvItemName);
            price = v.findViewById(R.id.tvPrice);
            server = v.findViewById(R.id.tvWorld);
            image = v.findViewById(R.id.ivItem);
        }
    }
}
