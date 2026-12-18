package com.example.tibimarche.ui.request;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tibimarche.MainActivity;
import com.example.tibimarche.R;
import com.example.tibimarche.Services.AuthService;
import com.example.tibimarche.Services.MyRequest;
import com.example.tibimarche.Services.RequestRepository;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Buyer "My requests" (W31, 2026-12-17). Lists the buyer's OPEN requests. A request is Fulfilled while a matching
 * item (same name, server and level) is in the store and not Sold or Delivered; its collapsible list shows the
 * ones that can be bought now (Available) with the price. Cancel sets the request to CLOSED. Prices are CAD.
 * The same page exists on the website (/Request/Mine).
 */
public class MyRequestsActivity extends AppCompatActivity implements BottomNavHost {

    private final AuthService auth = ServiceLocator.auth();
    private final RequestRepository requestRepository = new RequestRepository();

    private MyRequestsAdapter adapter;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!auth.isLoggedIn()) {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_my_requests);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.myRequestsRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        ((com.google.android.material.appbar.MaterialToolbar) findViewById(R.id.tbMyRequests))
                .setNavigationOnClickListener(v -> finish());

        tvEmpty = findViewById(R.id.tvMyRequestsEmpty);
        adapter = new MyRequestsAdapter();
        ((RecyclerView) findViewById(R.id.rvMyRequests)).setAdapter(adapter);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (adapter != null) {
            load();   // reload every time the screen comes back, so a new listing shows up
        }
    }

    private void load() {
        String uid = auth.getCurrentUid();
        if (uid == null) {
            return;
        }
        requestRepository.loadMine(uid, new RequestRepository.MineCallback() {
            @Override
            public void onLoaded(@NonNull List<MyRequest> requests) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                adapter.submit(requests);
                tvEmpty.setVisibility(requests.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(@NonNull String message) {
                show(message);
            }
        });
    }

    private void show(@NonNull String message) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        Snackbar.make(findViewById(R.id.myRequestsRoot), message, Snackbar.LENGTH_LONG)
                .setAnchorView(R.id.buyerBottomNav)
                .show();
    }

    /** Opened from the Market toolbar menu, so Market stays highlighted. */
    @Override
    public int getSelectedNavItemId() {
        return R.id.nav_buyer_market;
    }

    private class MyRequestsAdapter extends RecyclerView.Adapter<MyRequestsAdapter.Holder> {

        private final List<MyRequest> requests = new ArrayList<>();
        private final Set<String> expanded = new HashSet<>();   // request keys whose list is open (default closed)
        private final DateFormat dateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM);

        void submit(@NonNull List<MyRequest> newRequests) {
            requests.clear();
            requests.addAll(newRequests);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_my_request, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            MyRequest request = requests.get(position);
            h.item.setText(request.itemName);
            // Level 0 = "any level" (new requests); older requests still show their level.
            String date = request.createdAt > 0 ? dateFormat.format(new Date(request.createdAt)) : "?";
            if (request.level == RequestRepository.ANY_LEVEL) {
                h.detail.setText(getString(R.string.my_requests_detail_any, request.serverName, date));
            } else {
                h.detail.setText(getString(R.string.my_requests_detail, request.serverName, request.level, date));
            }
            h.status.setText(request.fulfilled ? R.string.my_requests_fulfilled : R.string.my_requests_open);

            if (request.fulfilled) {
                h.listingsHeader.setVisibility(View.VISIBLE);
                h.tvHeader.setText(request.available.isEmpty()
                        ? getString(R.string.my_requests_listed_unavailable)
                        : getString(R.string.my_requests_available, request.available.size()));
                RequestListingViews.fill(h.listings, request.available);
                applyExpanded(h, expanded.contains(request.key) && !request.available.isEmpty());
                h.listingsHeader.setOnClickListener(v -> {
                    if (request.available.isEmpty()) {
                        return;
                    }
                    if (!expanded.remove(request.key)) {
                        expanded.add(request.key);
                    }
                    applyExpanded(h, expanded.contains(request.key));
                });
            } else {
                h.listingsHeader.setVisibility(View.GONE);
                h.listings.setVisibility(View.GONE);
            }

            h.cancel.setEnabled(true);
            h.cancel.setOnClickListener(v -> {
                h.cancel.setEnabled(false);
                requestRepository.cancel(request.key, (ok, message) -> {
                    show(message);
                    if (ok) {
                        load();
                    } else {
                        h.cancel.setEnabled(true);
                    }
                });
            });
        }

        private void applyExpanded(@NonNull Holder h, boolean open) {
            h.listings.setVisibility(open ? View.VISIBLE : View.GONE);
            h.chevron.setRotation(open ? 180f : 0f);
        }

        @Override
        public int getItemCount() {
            return requests.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView item, detail, status, tvHeader;
            final View listingsHeader;
            final LinearLayout listings;
            final ImageView chevron;
            final MaterialButton cancel;

            Holder(@NonNull View v) {
                super(v);
                item = v.findViewById(R.id.tvMyRequestItem);
                detail = v.findViewById(R.id.tvMyRequestDetail);
                status = v.findViewById(R.id.tvMyRequestStatus);
                listingsHeader = v.findViewById(R.id.rowMyRequestListings);
                tvHeader = v.findViewById(R.id.tvMyRequestListingsHeader);
                chevron = v.findViewById(R.id.ivMyRequestChevron);
                listings = v.findViewById(R.id.llMyRequestListings);
                cancel = v.findViewById(R.id.btnMyRequestCancel);
            }
        }
    }
}
