package com.example.tibimarche;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tibimarche.Services.AdminItem;
import com.example.tibimarche.Services.AuthService;
import com.example.tibimarche.Services.CurrencyService;
import com.example.tibimarche.Services.ItemRepository;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.Services.TextNormaliser;
import com.example.tibimarche.models.Currency;
import com.example.tibimarche.models.Status;
import com.example.tibimarche.ui.cart.CartManager;
import com.example.tibimarche.ui.market.MarketItemsAdapter;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.example.tibimarche.ui.nav.BuyerBottomNavFragment;
import com.example.tibimarche.ui.request.RequestItemActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Buyer home = the Market screen (opened after a buyer logs in or registers): a live list of the items for sale (status Available) from Firebase,
 * one card each, with a search bar that filters by item name as the buyer types.
 */
public class BuyerHomeActivity extends AppCompatActivity implements BottomNavHost {

    private final AuthService auth = ServiceLocator.auth();
    private final CurrencyService currencyService = ServiceLocator.currency();
    private final ItemRepository itemRepository = new ItemRepository();

    /** Every Available item from Firebase (before the search filter). */
    private final List<AdminItem> availableItems = new ArrayList<>();

    /** Every item from Firebase, any status (to check if the cart items were sold). */
    private final List<AdminItem> allItems = new ArrayList<>();

    /** The cart check needs both the saved cart and the items, so we wait for both. */
    private boolean cartLoaded = false;
    private boolean itemsLoaded = false;

    private MarketItemsAdapter adapter;
    private TextView tvEmpty;
    private EditText etSearch;
    private ValueEventListener itemsListener;

    /** Redraws the prices when new exchange rates arrive. */
    private final Runnable ratesListener = this::refreshCurrency;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_buyer_home);

        // Edge-to-edge: keep the new toolbar out of the status bar.
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, windowInsets) -> {
                    androidx.core.graphics.Insets bars = windowInsets.getInsets(
                            androidx.core.view.WindowInsetsCompat.Type.systemBars());
                    v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                    return windowInsets;
                });

        // S4: navigation moved from the S3 toolbar menu to the buyer bottom bar
        // (BuyerBottomNavFragment in activity_buyer_home.xml).

        // 2026-12-02: toolbar button that opens the buyer Request an Item screen.
        MaterialToolbar toolbar = findViewById(R.id.tbMarket);
        toolbar.inflateMenu(R.menu.menu_market);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_request_item) {
                startActivity(new Intent(this, RequestItemActivity.class));
                return true;
            }
            return false;
        });

        // The list of item cards. The lambda runs when the buyer taps "Add to cart" on a card.
        adapter = new MarketItemsAdapter(currencyService, item -> addToCart(item));
        RecyclerView rvMarket = findViewById(R.id.rvMarket);
        rvMarket.setAdapter(adapter);
        tvEmpty = findViewById(R.id.tvMarketEmpty);

        // Search: filters the list by item name each time the text changes.
        etSearch = findViewById(R.id.etSearch);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applySearch();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Load the buyer's saved currency so the Account sheet shows it right away.
        String uid = auth.getCurrentUid();
        if (uid != null) {
            ServiceLocator.users().preload(uid);
            // A4: start reading exchangeRates/latest now (after login, as the database rules need),
            // so the rates are loaded before the Account sheet opens.
            ServiceLocator.currency();
            // A7: after a confirmed email change, copy the new address to users/{uid}/email.
            auth.reloadUser(() -> ServiceLocator.users().syncEmail(uid, auth.getCurrentEmail()));

            // Bring back the cart saved in Firebase (it stays there after logging out).
            CartManager.load(uid, new CartManager.OnCartLoaded() {
                @Override
                public void onLoaded() {
                    cartLoaded = true;
                    checkCart();
                }

                @Override
                public void onError(String message) {
                    Toast.makeText(BuyerHomeActivity.this,
                            "Couldn't load your cart: " + message, Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    /** Start listening to the items when the screen shows (same as AdminItemsActivity). */
    @Override
    protected void onStart() {
        super.onStart();
        currencyService.addRatesListener(ratesListener);
        itemsListener = itemRepository.listenAll(new ItemRepository.ItemsListener() {
            @Override
            public void onItems(@NonNull List<AdminItem> items) {
                allItems.clear();
                allItems.addAll(items);
                itemsLoaded = true;

                // Keep only the items buyers can buy right now.
                availableItems.clear();
                for (AdminItem item : items) {
                    if (item.status == Status.Available) {
                        availableItems.add(item);
                    }
                }
                Collections.sort(availableItems, (a, b) -> a.name.compareToIgnoreCase(b.name));
                applySearch();

                // An item in the cart may have been sold or deleted.
                checkCart();
            }

            @Override
            public void onError(@NonNull String message) {
                Toast.makeText(BuyerHomeActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * Stop listening when the screen is hidden, so Firebase doesn't keep sending updates for a screen
     * nobody sees (same as AdminItemsActivity). onStart starts it again when the buyer comes back.
     */
    @Override
    protected void onStop() {
        super.onStop();
        itemRepository.stopListening(itemsListener);
        itemsListener = null;
        currencyService.removeRatesListener(ratesListener);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Email can change on the Account screen, so refresh the welcome text.
        TextView tvWelcome = findViewById(R.id.tvWelcomeUser);
        String email = auth.getCurrentEmail();
        tvWelcome.setText(email == null ? "Welcome!" : "Welcome, " + email + "!");

        // The buyer may have picked another currency: redraw the prices.
        refreshCurrency();
    }

    /** Gives the adapter the buyer's saved currency (CAD if unknown), which redraws the prices. */
    private void refreshCurrency() {
        String uid = auth.getCurrentUid();
        Currency currency = uid == null ? Currency.CAD : ServiceLocator.users().getCurrency(uid);
        adapter.setCurrency(currency);
    }

    /** Shows the Available items whose name contains the search text (not case-sensitive). */
    private void applySearch() {
        String query = TextNormaliser.normalise(etSearch.getText() == null ? "" : etSearch.getText().toString());
        List<AdminItem> shown = new ArrayList<>();
        for (AdminItem item : availableItems) {
            if (query.isEmpty() || TextNormaliser.normalise(item.name).contains(query)) {
                shown.add(item);
            }
        }
        adapter.submit(shown);

        // Empty list: say why (nothing for sale, or nothing matches the search).
        if (shown.isEmpty()) {
            tvEmpty.setText(availableItems.isEmpty() ? R.string.market_empty : R.string.market_no_match);
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            tvEmpty.setVisibility(View.GONE);
        }
    }

    /**
     * Removes from the cart every item that is not Available anymore (sold, on hold or deleted),
     * and tells the buyer with a message. Runs after the cart loads and each time the items change.
     */
    private void checkCart() {
        String uid = auth.getCurrentUid();
        if (uid == null || !cartLoaded || !itemsLoaded) {
            return;
        }

        for (String key : CartManager.getKeys()) {
            // Look for this cart item in the items from Firebase.
            AdminItem found = null;
            for (AdminItem item : allItems) {
                if (item.key.equals(key)) {
                    found = item;
                    break;
                }
            }

            if (found == null || found.status != Status.Available) {
                CartManager.removeItem(uid, key);
                String message = found == null
                        ? getString(R.string.cart_item_gone_unknown)
                        : getString(R.string.cart_item_gone, found.name);
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            }
        }

        // Redraw the card buttons and the number on the Cart icon.
        adapter.notifyDataSetChanged();
        updateCartBadge();
    }

    /** Puts the item in the cart, then updates the card button and the number on the Cart icon. */
    private void addToCart(AdminItem item) {
        String uid = auth.getCurrentUid();
        if (uid == null) {
            return;
        }
        if (CartManager.addItem(this, uid, item)) {
            Toast.makeText(this, getString(R.string.added_to_cart, item.name), Toast.LENGTH_SHORT).show();
        }
        // Redraw the cards so this one now says "In cart".
        adapter.notifyDataSetChanged();
        updateCartBadge();
    }

    /** Updates the number on the bottom bar's Cart icon. */
    private void updateCartBadge() {
        BuyerBottomNavFragment bottomNav =
                (BuyerBottomNavFragment) getSupportFragmentManager().findFragmentById(R.id.buyerBottomNav);
        if (bottomNav != null) {
            bottomNav.updateCartBadge();
        }
    }

    /** S4: the buyer bar highlights Market on this screen. */
    @Override
    public int getSelectedNavItemId() {
        return R.id.nav_buyer_market;
    }
}
