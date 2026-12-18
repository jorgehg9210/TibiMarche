package com.example.tibimarche.ui.cart;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tibimarche.R;
import com.example.tibimarche.Services.AdminItem;
import com.example.tibimarche.Services.AuthService;
import com.example.tibimarche.Services.CurrencyService;
import com.example.tibimarche.Services.ItemRepository;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.models.Currency;
import com.example.tibimarche.models.Status;
import com.example.tibimarche.ui.orders.CheckoutActivity;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.example.tibimarche.ui.nav.BuyerBottomNavFragment;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Buyer Cart screen: the items the buyer added on the Market screen, each with a trash button
 * to remove it, the total price and a Checkout button. Opened from the Cart icon of the bottom bar.
 *
 * CartManager only keeps the item keys, so this screen listens to the items in Firebase
 * (same as BuyerHomeActivity) to get the name, picture and price of each one.
 */
public class CartActivity extends AppCompatActivity implements BottomNavHost {

    private final AuthService auth = ServiceLocator.auth();
    private final CurrencyService currencyService = ServiceLocator.currency();
    private final ItemRepository itemRepository = new ItemRepository();

    /** Every item from Firebase, any status (we pick the cart ones from here). */
    private final List<AdminItem> allItems = new ArrayList<>();

    private CartItemsAdapter adapter;
    private TextView tvEmpty;
    private TextView tvTotal;
    private Button btnCheckout;
    private ValueEventListener itemsListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_cart);

        // Edge-to-edge: keep the toolbar out of the status bar (same as BuyerHomeActivity).
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return windowInsets;
        });

        // The list of cart rows. The lambda runs when the buyer taps the trash can.
        adapter = new CartItemsAdapter(currencyService, item -> removeFromCart(item));
        RecyclerView rvCart = findViewById(R.id.rvCart);
        rvCart.setAdapter(adapter);

        tvEmpty = findViewById(R.id.tvCartEmpty);
        tvTotal = findViewById(R.id.tvCartTotal);

        // Checkout: opens the screen where the buyer types the character names and places the order.
        btnCheckout = findViewById(R.id.btnCheckout);
        btnCheckout.setOnClickListener(v -> startActivity(new Intent(this, CheckoutActivity.class)));
    }

    /**
     * Start listening to the items when the screen shows. We use onStart (not onCreate) because the
     * bottom bar reuses this screen, so onCreate only runs the first time.
     */
    @Override
    protected void onStart() {
        super.onStart();
        itemsListener = itemRepository.listenAll(new ItemRepository.ItemsListener() {
            @Override
            public void onItems(@NonNull List<AdminItem> items) {
                allItems.clear();
                allItems.addAll(items);
                showCart();
            }

            @Override
            public void onError(@NonNull String message) {
                Toast.makeText(CartActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Stop listening when the screen is hidden (same as BuyerHomeActivity). */
    @Override
    protected void onStop() {
        super.onStop();
        itemRepository.stopListening(itemsListener);
        itemsListener = null;
    }

    /** Draws the cart rows, the total and the empty message. */
    private void showCart() {
        String uid = auth.getCurrentUid();
        if (uid == null) {
            return;
        }

        // First take out anything that was sold or deleted (shows a message for each one).
        CartManager.removeUnavailable(this, uid, allItems);

        // Find the full item for each key in the cart, and add up the prices (in CAD).
        List<AdminItem> cartItems = new ArrayList<>();
        double totalCAD = 0;
        for (AdminItem item : allItems) {
            // Only Available ones: items reserved by an order waiting for payment are not listed.
            if (CartManager.isInCart(item) && item.status == Status.Available) {
                cartItems.add(item);
                totalCAD = totalCAD + item.price;
            }
        }

        // Prices in the buyer's saved currency.
        Currency currency = ServiceLocator.users().getCurrency(uid);
        adapter.setCurrency(currency);
        adapter.submit(cartItems);
        tvTotal.setText(getString(R.string.cart_total, currencyService.formatConverted(totalCAD, currency)));

        // Empty cart: show the message and turn off the Checkout button.
        if (cartItems.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            btnCheckout.setEnabled(false);
        } else {
            tvEmpty.setVisibility(View.GONE);
            btnCheckout.setEnabled(true);
        }

        updateCartBadge();
    }

    /** Trash can: takes the item out of the cart (and Firebase), then redraws the screen. */
    private void removeFromCart(AdminItem item) {
        String uid = auth.getCurrentUid();
        if (uid == null) {
            return;
        }
        CartManager.removeItem(uid, item.key);
        Toast.makeText(this, getString(R.string.removed_from_cart, item.name), Toast.LENGTH_SHORT).show();
        showCart();
    }

    /** Updates the number on the bottom bar's Cart icon. */
    private void updateCartBadge() {
        BuyerBottomNavFragment bottomNav =
                (BuyerBottomNavFragment) getSupportFragmentManager().findFragmentById(R.id.buyerBottomNav);
        if (bottomNav != null) {
            bottomNav.updateCartBadge();
        }
    }

    /** The bottom bar highlights Cart on this screen. */
    @Override
    public int getSelectedNavItemId() {
        return R.id.nav_buyer_cart;
    }
}
