package com.example.tibimarche.ui.orders;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.tibimarche.R;
import com.example.tibimarche.Services.AdminItem;
import com.example.tibimarche.Services.AuthService;
import com.example.tibimarche.Services.CurrencyService;
import com.example.tibimarche.Services.ItemRepository;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.Services.WebApiClient;
import com.example.tibimarche.models.Currency;
import com.example.tibimarche.models.Status;
import com.example.tibimarche.ui.cart.CartManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.database.ValueEventListener;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Checkout (opened by the Checkout button of the Cart).
 * Shows the cart items grouped by server, one "Character name on {server}" box per server, and the total.
 * "Place order" sends the item keys and the names to the website (POST /api/orders/checkout). The website
 * checks everything again (items still available, prices, names on TibiaData) and creates the order.
 * On success we open OrderActivity; on error we show the website's message.
 */
public class CheckoutActivity extends AppCompatActivity {

    /**
     * Tibia character names: 2 to 29 characters, letters, spaces, apostrophes and hyphens, starting
     * with a letter. Same rule as the website (OrderService.CharacterNameRule).
     */
    private static final String NAME_RULE = "^[A-Za-z][A-Za-z '\\-]{1,28}$";

    private final AuthService auth = ServiceLocator.auth();
    private final CurrencyService currencyService = ServiceLocator.currency();
    private final ItemRepository itemRepository = new ItemRepository();
    private ValueEventListener itemsListener;

    /** The items being bought (the Available ones in the cart). */
    private final List<AdminItem> checkoutItems = new ArrayList<>();

    /** Server name -> the character name box of that server. */
    private final Map<String, TextInputLayout> characterBoxes = new LinkedHashMap<>();

    private LinearLayout groupServers;
    private TextView tvInfo, tvTotal, tvNote, tvError;
    private Button btnPlaceOrder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_checkout);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return windowInsets;
        });

        MaterialToolbar toolbar = findViewById(R.id.tbCheckout);
        toolbar.setNavigationOnClickListener(v -> finish());   // back arrow: return to the Cart

        groupServers = findViewById(R.id.groupServers);
        tvInfo = findViewById(R.id.tvCheckoutInfo);
        tvTotal = findViewById(R.id.tvCheckoutTotal);
        tvNote = findViewById(R.id.tvCheckoutNote);
        tvError = findViewById(R.id.tvCheckoutError);
        btnPlaceOrder = findViewById(R.id.btnPlaceOrder);
        btnPlaceOrder.setOnClickListener(v -> placeOrder());

        tvTotal.setVisibility(View.GONE);
        tvNote.setVisibility(View.GONE);

        // Read the items ONCE to build the screen. (If we rebuilt it on every change, the names the
        // buyer is typing would be erased. The website checks the items again anyway.)
        itemsListener = itemRepository.listenAll(new ItemRepository.ItemsListener() {
            @Override
            public void onItems(@NonNull List<AdminItem> items) {
                itemRepository.stopListening(itemsListener);
                itemsListener = null;
                buildScreen(items);
            }

            @Override
            public void onError(@NonNull String message) {
                tvInfo.setText(message);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        itemRepository.stopListening(itemsListener);
    }

    /** Groups the cart items by server and adds one block (items + name box) per server. */
    private void buildScreen(List<AdminItem> allItems) {
        String uid = auth.getCurrentUid();
        if (uid == null) {
            finish();
            return;
        }

        // Same clean-up as the Cart: take out sold or deleted items (shows a message for each).
        CartManager.removeUnavailable(this, uid, allItems);

        // TreeMap = the servers in alphabetical order. Server name -> its items.
        TreeMap<String, List<AdminItem>> byServer = new TreeMap<>();
        double totalCAD = 0;
        checkoutItems.clear();
        for (AdminItem item : allItems) {
            if (CartManager.isInCart(item) && item.status == Status.Available) {
                checkoutItems.add(item);
                totalCAD = totalCAD + item.price;
                if (!byServer.containsKey(item.server)) {
                    byServer.put(item.server, new ArrayList<>());
                }
                byServer.get(item.server).add(item);
            }
        }

        if (checkoutItems.isEmpty()) {
            tvInfo.setText(R.string.checkout_empty);
            btnPlaceOrder.setEnabled(false);
            return;
        }
        tvInfo.setVisibility(View.GONE);

        Currency currency = ServiceLocator.users().getCurrency(uid);
        LayoutInflater inflater = LayoutInflater.from(this);
        groupServers.removeAllViews();
        characterBoxes.clear();

        for (Map.Entry<String, List<AdminItem>> entry : byServer.entrySet()) {
            String server = entry.getKey();
            View block = inflater.inflate(R.layout.item_checkout_server, groupServers, false);

            ((TextView) block.findViewById(R.id.tvCheckoutServer)).setText(getString(R.string.checkout_server, server));

            // The items of this server: picture, name, price in the buyer's currency.
            LinearLayout groupItems = block.findViewById(R.id.groupCheckoutItems);
            for (AdminItem item : entry.getValue()) {
                OrderViews.addItemRow(groupItems, item.img, item.name, item.server,
                        currencyService.formatConverted(item.price, currency));
            }

            // "Character name on Antica"
            TextInputLayout box = block.findViewById(R.id.tilCharacter);
            box.setHint(getString(R.string.checkout_character_hint, server));
            characterBoxes.put(server, box);

            groupServers.addView(block);
        }

        tvTotal.setText(getString(R.string.order_total, currencyService.formatConverted(totalCAD, currency)));
        tvTotal.setVisibility(View.VISIBLE);
        tvNote.setVisibility(View.VISIBLE);
        btnPlaceOrder.setEnabled(true);
    }

    /** Checks the names, then asks the website to create the order. */
    private void placeOrder() {
        String uid = auth.getCurrentUid();
        if (uid == null) {
            return;
        }
        tvError.setVisibility(View.GONE);

        // 1. Check every name here first, so the buyer sees mistakes right away.
        Map<String, String> characters = new LinkedHashMap<>();
        boolean allOk = true;
        for (Map.Entry<String, TextInputLayout> entry : characterBoxes.entrySet()) {
            String server = entry.getKey();
            TextInputLayout box = entry.getValue();
            String name = box.getEditText() == null ? "" : box.getEditText().getText().toString();
            name = name.trim().replaceAll("\\s+", " ");   // "  Bubble   Two " -> "Bubble Two"

            if (name.isEmpty()) {
                box.setError(getString(R.string.checkout_name_empty, server));
                allOk = false;
            } else if (!name.matches(NAME_RULE)) {
                box.setError(getString(R.string.checkout_name_invalid));
                allOk = false;
            } else {
                box.setError(null);
                characters.put(server, name);
            }
        }
        if (!allOk) {
            return;
        }

        // 2. Send it. Only the keys: the website reads the prices itself.
        List<String> itemKeys = new ArrayList<>();
        for (AdminItem item : checkoutItems) {
            itemKeys.add(item.key);
        }
        String currency = ServiceLocator.users().getCurrency(uid).name();

        btnPlaceOrder.setEnabled(false);
        btnPlaceOrder.setText(R.string.checkout_placing);

        WebApiClient.checkout(itemKeys, characters, currency, new WebApiClient.ApiCallback() {
            @Override
            public void onSuccess(@NonNull JSONObject response) {
                // The answer is the new order. Open it; the buyer pays there.
                int orderId = response.optInt("orderId");
                Intent intent = new Intent(CheckoutActivity.this, OrderActivity.class);
                intent.putExtra(OrderActivity.EXTRA_ORDER_ID, orderId);
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(@NonNull String message, @Nullable JSONObject errorBody) {
                btnPlaceOrder.setEnabled(true);
                btnPlaceOrder.setText(R.string.checkout_place_order);
                showCheckoutError(uid, message, errorBody);
            }
        });
    }

    /**
     * Shows the website's error in the right place:
     *  - characterErrors { server: message } -> under that server's name box
     *  - unavailableItems [names]            -> a dialog (the website removed them from the cart)
     *  - anything else                       -> the red text above the button
     */
    private void showCheckoutError(String uid, String message, @Nullable JSONObject errorBody) {
        if (errorBody != null) {
            // Items that were sold meanwhile.
            JSONArray unavailable = errorBody.optJSONArray("unavailableItems");
            if (unavailable != null && unavailable.length() > 0) {
                StringBuilder names = new StringBuilder();
                for (int i = 0; i < unavailable.length(); i++) {
                    names.append("• ").append(unavailable.optString(i)).append("\n");
                }
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.checkout_unavailable_title)
                        .setMessage(message + "\n\n" + names.toString().trim())
                        .setCancelable(false)
                        .setPositiveButton(android.R.string.ok, (dialog, which) ->
                                // The website removed them from the cart: read the cart again, then go back to it.
                                CartManager.load(uid, new CartManager.OnCartLoaded() {
                                    @Override
                                    public void onLoaded() {
                                        finish();
                                    }

                                    @Override
                                    public void onError(String error) {
                                        finish();
                                    }
                                }))
                        .show();
                return;
            }

            // Problems with the character names (e.g. "Character Bubble was not found").
            JSONObject characterErrors = errorBody.optJSONObject("characterErrors");
            if (characterErrors != null && characterErrors.length() > 0) {
                boolean shownUnderABox = false;
                Iterator<String> servers = characterErrors.keys();
                while (servers.hasNext()) {
                    String server = servers.next();
                    TextInputLayout box = findBox(server);
                    if (box != null) {
                        box.setError(characterErrors.optString(server));
                        shownUnderABox = true;
                    }
                }
                if (shownUnderABox) {
                    return;
                }
            }
        }

        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }

    /** The name box of a server (not case-sensitive, like the website). */
    @Nullable
    private TextInputLayout findBox(String server) {
        for (Map.Entry<String, TextInputLayout> entry : characterBoxes.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(server)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
