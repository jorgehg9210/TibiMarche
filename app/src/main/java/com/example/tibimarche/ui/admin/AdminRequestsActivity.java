package com.example.tibimarche.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tibimarche.R;
import com.example.tibimarche.Services.RequestedItemRow;
import com.example.tibimarche.Services.RequestRepository;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.ValueEventListener;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Admin Requests (W31, 2026-12-17): the requested items (item + server + level) with how many OPEN buyer requests
 * wait for each, most requested first. Same data as the website's Requests page. There is no Fulfil button: a
 * request is fulfilled automatically when a matching item is listed and the buyer is emailed by the web server.
 */
public class AdminRequestsActivity extends AppCompatActivity implements BottomNavHost {

    private final RequestRepository requestRepository = new RequestRepository();
    private ValueEventListener requestsListener;

    private RequestsAdapter adapter;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AdminGate.check(this)) {
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_requests);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.adminRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tvEmpty = findViewById(R.id.tvRequestsEmpty);
        adapter = new RequestsAdapter();
        RecyclerView rvRequests = findViewById(R.id.rvRequests);
        rvRequests.setAdapter(adapter);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (adapter == null) {
            return;
        }
        requestsListener = requestRepository.listenRows(new RequestRepository.RowsListener() {
            @Override
            public void onRows(@NonNull List<RequestedItemRow> rows) {
                adapter.submit(rows);
                tvEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(@NonNull String message) {
                show(message);
            }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        requestRepository.stopListening(requestsListener);
        requestsListener = null;
    }

    private void show(@NonNull String message) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        Snackbar.make(findViewById(R.id.adminRoot), message, Snackbar.LENGTH_LONG)
                .setAnchorView(R.id.adminBottomNav)
                .show();
    }

    /** Opened from the admin Menu, so no bottom-bar icon is highlighted. */
    @Override
    public int getSelectedNavItemId() {
        return NO_SELECTION;
    }

    private class RequestsAdapter extends RecyclerView.Adapter<RequestsAdapter.Holder> {

        private final List<RequestedItemRow> rows = new ArrayList<>();
        private final DateFormat dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);

        void submit(@NonNull List<RequestedItemRow> newRows) {
            rows.clear();
            rows.addAll(newRows);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_admin_request, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            RequestedItemRow row = rows.get(position);
            h.item.setText(row.itemName);
            // Level 0 = "any level" (new requests); older requests still show their level.
            if (row.level == RequestRepository.ANY_LEVEL) {
                h.server.setText(getString(R.string.admin_requests_any_level, row.serverName));
            } else {
                h.server.setText(getString(R.string.admin_requests_level, row.serverName, row.level));
            }
            h.count.setText(row.count == 1
                    ? getString(R.string.admin_requests_count_one)
                    : getString(R.string.admin_requests_count, row.count));
            h.date.setText(getString(R.string.admin_requests_date,
                    row.latest > 0 ? dateFormat.format(new Date(row.latest)) : "?"));
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView item, server, count, date;

            Holder(@NonNull View v) {
                super(v);
                item = v.findViewById(R.id.tvRequestItem);
                server = v.findViewById(R.id.tvRequestServer);
                count = v.findViewById(R.id.tvRequestCount);
                date = v.findViewById(R.id.tvRequestDate);
            }
        }
    }
}
