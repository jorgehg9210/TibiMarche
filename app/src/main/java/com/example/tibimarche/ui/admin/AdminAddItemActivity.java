package com.example.tibimarche.ui.admin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.tibimarche.R;
import com.example.tibimarche.Services.GoldCalculator;
import com.example.tibimarche.Services.ItemNameList;
import com.example.tibimarche.Services.ItemRepository;
import com.example.tibimarche.Services.ServerList;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.Services.SettingsRepository;
import com.example.tibimarche.Services.WebApiClient;
import com.example.tibimarche.data.ItemCatalog;
import com.example.tibimarche.models.Item;
import com.example.tibimarche.models.Vocation;
import com.example.tibimarche.ui.ItemImages;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Admin Add Item (A12): the wireframe's New Item screen. Item and Server come from lists, then Level,
 * vocations, optional image and description, Gold paid with the break-even / profit helper, and Set price.
 * Picking an item from the catalog (assets/items.json) fills in its image, description, level and vocations.
 * Unlike Edit Item, Gold paid can be typed here (it is fixed once the item exists).
 * Saved by {@link ItemRepository#add}, with the same field names as the website.
 */
public class AdminAddItemActivity extends AppCompatActivity implements BottomNavHost {

    private static final int MAX_LEVEL = 5000;

    private final ItemRepository itemRepository = new ItemRepository();
    private final SettingsRepository settingsRepository = new SettingsRepository();
    private final Map<Vocation, MaterialCheckBox> vocationBoxes = new EnumMap<>(Vocation.class);
    private ValueEventListener goldRateListener;
    @Nullable private Double goldRate;

    private TextInputLayout tilItem, tilServer, tilLevel, tilGold, tilPrice, tilImage;
    private AutoCompleteTextView acItem, acServer;
    private EditText etLevel, etGold, etPrice, etProfit, etImage, etDescription;
    private TextView tvBreakEven, tvProfitPrice, tvNoRate;
    private ImageView ivPreview;
    private MaterialButton btnSave, btnUseProfit;
    private String shownImageUrl = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AdminGate.check(this)) {
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_add_item);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.adminRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        ((MaterialToolbar) findViewById(R.id.tbAdmin)).setTitle(R.string.add_item_title);

        tilItem = findViewById(R.id.tilAddItem);
        tilServer = findViewById(R.id.tilAddServer);
        tilLevel = findViewById(R.id.tilAddLevel);
        tilGold = findViewById(R.id.tilAddGold);
        tilPrice = findViewById(R.id.tilAddPrice);
        tilImage = findViewById(R.id.tilAddImage);
        acItem = findViewById(R.id.acAddItem);
        acServer = findViewById(R.id.acAddServer);
        etLevel = findViewById(R.id.etAddLevel);
        etGold = findViewById(R.id.etAddGold);
        etPrice = findViewById(R.id.etAddPrice);
        etProfit = findViewById(R.id.etAddProfit);
        etImage = findViewById(R.id.etAddImage);
        etDescription = findViewById(R.id.etAddDescription);
        tvBreakEven = findViewById(R.id.tvAddBreakEven);
        tvProfitPrice = findViewById(R.id.tvAddProfitPrice);
        tvNoRate = findViewById(R.id.tvAddNoRate);
        ivPreview = findViewById(R.id.ivAddPreview);
        btnSave = findViewById(R.id.btnAddSave);
        btnUseProfit = findViewById(R.id.btnAddUseProfit);

        // Item dropdown: every item name in the catalog (assets/items.json).
        acItem.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, ItemNameList.all()));
        acServer.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, ServerList.ALL));
        buildVocationBoxes();

        // Picking an item fills in what the catalog knows about it. The admin can still change it.
        acItem.setOnItemClickListener((parent, view, position, id) ->
                fillFromCatalog((String) parent.getItemAtPosition(position)));

        TextWatcher recalc = new SimpleWatcher(this::updateCalculator);
        etGold.addTextChangedListener(recalc);
        etProfit.addTextChangedListener(recalc);
        etImage.addTextChangedListener(new SimpleWatcher(this::updatePreview));

        btnUseProfit.setOnClickListener(v -> {
            Double withProfit = profitPrice();
            if (withProfit == null) {
                show(getString(R.string.add_item_no_rate));
                return;
            }
            etPrice.setText(String.format(Locale.US, "%.2f", withProfit));
        });
        btnSave.setOnClickListener(v -> save());
        updateCalculator();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (btnSave == null) {
            return;
        }
        goldRateListener = settingsRepository.listenGoldRate(new SettingsRepository.GoldRateListener() {
            @Override
            public void onGoldRate(@Nullable Double rate) {
                goldRate = rate;
                updateCalculator();
            }

            @Override
            public void onError(@NonNull String message) {
                goldRate = null;
                updateCalculator();
            }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        settingsRepository.stopListening(goldRateListener);
        goldRateListener = null;
    }

    /** One checkbox per vocation. Any clears the others; choosing another clears Any. */
    private void buildVocationBoxes() {
        android.widget.LinearLayout group = findViewById(R.id.groupAddVocations);
        for (Vocation vocation : Vocation.values()) {
            MaterialCheckBox box = new MaterialCheckBox(this);
            box.setText(vocation.toString());
            box.setTextColor(getColor(R.color.tm_text));
            box.setOnCheckedChangeListener((button, checked) -> {
                if (!checked) {
                    return;
                }
                for (Map.Entry<Vocation, MaterialCheckBox> entry : vocationBoxes.entrySet()) {
                    boolean clash = vocation == Vocation.ANY
                            ? entry.getKey() != Vocation.ANY
                            : entry.getKey() == Vocation.ANY;
                    if (clash && entry.getValue().isChecked()) {
                        entry.getValue().setChecked(false);
                    }
                }
            });
            vocationBoxes.put(vocation, box);
            group.addView(box);
        }
        vocationBoxes.get(Vocation.ANY).setChecked(true);
    }

    /**
     * Fills image, description, level and vocations from the catalog item with this name.
     * Server, gold paid and price are left for the admin to type.
     */
    private void fillFromCatalog(@NonNull String name) {
        Item item = ItemCatalog.findByName(name);
        if (item == null) {
            return;
        }
        etImage.setText(item.getImg());          // updatePreview() runs and shows the picture
        etDescription.setText(item.getDescription());

        // Level 0 in the catalog means "no level needed". Every character is at least level 1,
        // and the form (like the website) only accepts 1 to 5000, so 0 becomes 1.
        etLevel.setText(String.valueOf(Math.max(item.getLevel(), 1)));

        // Vocations: first uncheck every box, then check the item's ones.
        // (Unchecking does nothing in the box listener; checking clears ANY or the others as needed.)
        for (MaterialCheckBox box : vocationBoxes.values()) {
            box.setChecked(false);
        }
        for (Vocation vocation : item.getVocations()) {
            MaterialCheckBox box = vocationBoxes.get(vocation);
            if (box != null) {
                box.setChecked(true);
            }
        }
    }

    /** Shows the picture typed or filled in the image box (local "items/..." path or http link). */
    private void updatePreview() {
        String img = text(etImage);
        if (img.equals(shownImageUrl)) {
            return;
        }
        shownImageUrl = img;
        boolean shown = ItemImages.load(ivPreview, img);
        ivPreview.setVisibility(shown ? View.VISIBLE : View.GONE);
    }

    private void updateCalculator() {
        if (tvBreakEven == null) {
            return;
        }
        Double breakEven = breakEven();
        Double withProfit = profitPrice();
        String na = getString(R.string.not_available);
        tvBreakEven.setText(breakEven == null ? na : String.format(Locale.CANADA, "$%.2f CAD", breakEven));
        tvProfitPrice.setText(withProfit == null ? na : String.format(Locale.CANADA, "$%.2f CAD", withProfit));
        tvNoRate.setVisibility(goldRate == null ? View.VISIBLE : View.GONE);
    }

    @Nullable
    private Double breakEven() {
        long gold;
        try {
            gold = Long.parseLong(text(etGold));
        } catch (NumberFormatException e) {
            return null;
        }
        return gold < 0 ? null : GoldCalculator.breakEven(gold, goldRate);
    }

    @Nullable
    private Double profitPrice() {
        Double breakEven = breakEven();
        if (breakEven == null) {
            return null;
        }
        double percent;
        try {
            percent = Double.parseDouble(text(etProfit));
        } catch (NumberFormatException e) {
            return null;
        }
        return percent >= 0 ? GoldCalculator.withProfit(breakEven, percent) : null;
    }

    private void save() {
        clearErrors();
        String name = ItemNameList.find(acItem.getText() == null ? "" : acItem.getText().toString());
        String server = acServer.getText() == null ? "" : acServer.getText().toString().trim();
        if (name == null) {
            tilItem.setError(getString(R.string.add_item_item_required));
            return;
        }
        if (!ServerList.exists(server)) {
            tilServer.setError(getString(R.string.add_item_server_required));
            return;
        }
        int level;
        try {
            level = Integer.parseInt(text(etLevel));
        } catch (NumberFormatException e) {
            level = -1;
        }
        if (level < 1 || level > MAX_LEVEL) {
            tilLevel.setError(getString(R.string.add_item_level_invalid));
            return;
        }
        List<Vocation> vocations = new ArrayList<>();
        for (Map.Entry<Vocation, MaterialCheckBox> entry : vocationBoxes.entrySet()) {
            if (entry.getValue().isChecked()) {
                vocations.add(entry.getKey());
            }
        }
        if (vocations.isEmpty()) {
            show(getString(R.string.add_item_vocation_required));
            return;
        }
        // Image is optional. If given, it must be a catalog picture ("items/...") or an http(s) link.
        String image = text(etImage);
        if (!image.isEmpty() && !ItemImages.isValid(image)) {
            tilImage.setError(getString(R.string.add_item_image_invalid));
            return;
        }
        long gold;
        try {
            gold = Long.parseLong(text(etGold));
        } catch (NumberFormatException e) {
            gold = -1;
        }
        if (gold < 0 || gold > Integer.MAX_VALUE) {   // the website stores gold paid as a 32-bit whole number
            tilGold.setError(getString(R.string.add_item_gold_invalid));
            return;
        }
        double price;
        try {
            price = Double.parseDouble(text(etPrice).replace(',', '.'));
        } catch (NumberFormatException e) {
            price = -1;
        }
        if (!(price > 0) || price > 1_000_000) {
            tilPrice.setError(getString(R.string.add_item_price_invalid));
            return;
        }
        String uid = ServiceLocator.auth().getCurrentUid();
        if (uid == null) {
            show("Please sign in again.");
            return;
        }

        btnSave.setEnabled(false);
        ItemRepository.NewItem newItem = new ItemRepository.NewItem(name, server, level, gold, price, image,
                text(etDescription), vocations, uid);
        itemRepository.add(newItem, (ok, message, itemId) -> {
            if (ok) {
                if (itemId != null) {
                    // W16: the web server emails the buyers whose request matches this item (best effort).
                    WebApiClient.notifyRequests(itemId);
                }
                Toast.makeText(this, R.string.add_item_saved, Toast.LENGTH_SHORT).show();
                resetForm();
            } else {
                show(message);
            }
            btnSave.setEnabled(true);
        });
    }

    private void clearErrors() {
        tilItem.setError(null);
        tilServer.setError(null);
        tilLevel.setError(null);
        tilGold.setError(null);
        tilPrice.setError(null);
        tilImage.setError(null);
    }

    /** After a save: empty form, ready for the next item. */
    private void resetForm() {
        acItem.setText("", false);
        acServer.setText("", false);
        etLevel.setText("");
        etGold.setText("");
        etPrice.setText("");
        etImage.setText("");
        etDescription.setText("");
        etProfit.setText("10");
        vocationBoxes.get(Vocation.ANY).setChecked(true);
    }

    @NonNull
    private static String text(@NonNull EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private void show(@NonNull String message) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        Snackbar.make(findViewById(R.id.adminRoot), message, Snackbar.LENGTH_LONG)
                .setAnchorView(R.id.adminBottomNav)
                .show();
    }

    @Override
    public int getSelectedNavItemId() {
        return R.id.nav_admin_add_item;
    }

    /** TextWatcher that only cares that the text changed. */
    private static final class SimpleWatcher implements TextWatcher {
        private final Runnable onChange;

        SimpleWatcher(@NonNull Runnable onChange) {
            this.onChange = onChange;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            onChange.run();
        }

        @Override
        public void afterTextChanged(Editable s) {
        }
    }
}
