package com.example.tibimarche.ui.admin;

import android.content.Context;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tibimarche.R;
import com.example.tibimarche.Services.AdminItem;
import com.example.tibimarche.Services.GoldCalculator;
import com.example.tibimarche.Services.ItemRules;
import com.example.tibimarche.models.Status;
import com.example.tibimarche.ui.ItemImages;
import com.google.android.material.button.MaterialButton;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Cards for the admin All Items list. Click listeners call back into AdminItemsActivity. */
class AdminItemsAdapter extends RecyclerView.Adapter<AdminItemsAdapter.Holder> {

    interface Actions {
        void onSavePrice(@NonNull AdminItem item, @NonNull String typedPrice);
        void onEdit(@NonNull AdminItem item);
        void onHoldOrRelease(@NonNull AdminItem item);
        void onDelete(@NonNull AdminItem item);
    }

    private final Actions actions;
    private final List<AdminItem> items = new ArrayList<>();
    private final Set<String> openCards = new HashSet<>();
    private final Set<String> openPriceRows = new HashSet<>();
    @Nullable private Double goldRate;

    AdminItemsAdapter(@NonNull Actions actions) {
        this.actions = actions;
    }

    void submit(@NonNull List<AdminItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    void setGoldRate(@Nullable Double rate) {
        goldRate = rate;
        notifyDataSetChanged();
    }

    /** Closes the New Price row after a successful save. */
    void closePriceRow(@NonNull String key) {
        openPriceRows.remove(key);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_item, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        AdminItem item = items.get(position);
        Context context = h.itemView.getContext();
        boolean locked = ItemRules.isLocked(item.status);
        boolean open = openCards.contains(item.key);
        boolean priceOpen = open && openPriceRows.contains(item.key);

        // Picture: "items/xxx.gif" from the app (assets/items/), or an http link for older items.
        ItemImages.loadOrPlaceholder(h.picture, item.img);
        h.name.setText(item.name);
        h.status.setText(item.statusText);
        h.status.setTextColor(ContextCompat.getColor(context, statusColor(item.status)));
        h.price.setText(context.getString(R.string.admin_items_price, String.format(Locale.CANADA, "%.2f", item.price)));
        h.server.setText(context.getString(R.string.admin_items_server, item.server));

        // Arrow: opens and closes the action rows (rotated when open, like the website's arrow).
        h.more.setRotation(open ? 180f : 0f);
        h.more.setContentDescription(context.getString(R.string.admin_items_more, item.name));
        h.more.setOnClickListener(v -> {
            if (!openCards.remove(item.key)) {
                openCards.add(item.key);
            } else {
                openPriceRows.remove(item.key);
            }
            notifyPosition(h.getAdapterPosition());
        });

        h.actions.setVisibility(open ? View.VISIBLE : View.GONE);
        Double breakEven = GoldCalculator.breakEven(item.goldPaid, goldRate);
        h.gold.setText(context.getString(R.string.admin_items_gold, NumberFormat.getIntegerInstance(Locale.CANADA).format(item.goldPaid))
                + "  ·  " + context.getString(R.string.admin_items_break_even,
                breakEven == null ? context.getString(R.string.not_available)
                        : String.format(Locale.CANADA, "$%.2f CAD", breakEven)));

        h.locked.setVisibility(locked ? View.VISIBLE : View.GONE);
        h.locked.setText(ItemRules.lockReason(item.status));

        // Change Price: shows the New Price row. Locked items (e.g. In Cart) cannot change price.
        h.changePrice.setEnabled(!locked);
        h.changePrice.setOnClickListener(v -> {
            if (!openPriceRows.remove(item.key)) {
                openPriceRows.add(item.key);
            }
            notifyPosition(h.getAdapterPosition());
        });
        h.priceRow.setVisibility(priceOpen && !locked ? View.VISIBLE : View.GONE);
        h.savePrice.setOnClickListener(v -> actions.onSavePrice(item, text(h.newPrice)));
        h.newPrice.setOnEditorActionListener((TextView v, int actionId, KeyEvent event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                actions.onSavePrice(item, text(h.newPrice));
                return true;
            }
            return false;
        });

        // Edit
        h.edit.setEnabled(!locked);
        h.edit.setOnClickListener(v -> actions.onEdit(item));

        // Hold / Release (decided 2026-12-02: included on Android). Hold only from Available.
        boolean onHold = item.status == Status.On_Hold;
        h.hold.setText(onHold ? R.string.admin_items_release : R.string.admin_items_hold);
        h.hold.setEnabled(onHold || item.status == Status.Available);
        h.hold.setOnClickListener(v -> actions.onHoldOrRelease(item));

        // Delete: the activity asks first.
        h.delete.setEnabled(!locked);
        h.delete.setOnClickListener(v -> actions.onDelete(item));
    }

    private void notifyPosition(int position) {
        if (position != RecyclerView.NO_POSITION) {
            notifyItemChanged(position);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @ColorRes
    private static int statusColor(@Nullable Status status) {
        if (status == Status.Available) {
            return R.color.tm_success;
        }
        if (status == Status.In_Cart) {
            return R.color.tm_secondary;
        }
        if (status == Status.On_Hold || status == Status.Maintenance) {
            return R.color.tm_gold;
        }
        return R.color.tm_text_muted;
    }

    @NonNull
    private static String text(@NonNull EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView name, status, price, server, gold, locked;
        final ImageView picture;
        final ImageButton more;
        final View actions, priceRow;
        final MaterialButton changePrice, edit, hold, delete, savePrice;
        final EditText newPrice;

        Holder(@NonNull View v) {
            super(v);
            picture = v.findViewById(R.id.ivItemPicture);
            name = v.findViewById(R.id.tvItemName);
            status = v.findViewById(R.id.tvItemStatus);
            price = v.findViewById(R.id.tvItemPrice);
            server = v.findViewById(R.id.tvItemServer);
            gold = v.findViewById(R.id.tvItemGold);
            locked = v.findViewById(R.id.tvItemLocked);
            more = v.findViewById(R.id.btnItemMore);
            actions = v.findViewById(R.id.llItemActions);
            priceRow = v.findViewById(R.id.llItemNewPrice);
            changePrice = v.findViewById(R.id.btnItemChangePrice);
            edit = v.findViewById(R.id.btnItemEdit);
            hold = v.findViewById(R.id.btnItemHold);
            delete = v.findViewById(R.id.btnItemDelete);
            savePrice = v.findViewById(R.id.btnItemSavePrice);
            newPrice = v.findViewById(R.id.etItemNewPrice);
        }
    }
}
