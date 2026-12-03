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
import com.example.tibimarche.Services.RequestRecord;
import com.example.tibimarche.Services.RequestRepository;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.ValueEventListener;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Admin Requests (replaces the S4 placeholder, B 2026-12-02).
 * Decided 2026-12-02: Android lists every open request on its own (no grouping), each with
 * Fulfil (status FULFILLED) and Dismiss (status CLOSED). The website table groups the same data
 * by item + server and counts OPEN requests only, so a request handled here drops out of it.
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
        requestsListener = requestRepository.listenOpen(new RequestRepository.RequestsListener() {
            @Override
            public void onRequests(@NonNull List<RequestRecord> requests) {
                adapter.submit(requests);
                tvEmpty.setVisibility(requests.isEmpty() ? View.VISIBLE : View.GONE);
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

        private final List<RequestRecord> requests = new ArrayList<>();
        private final DateFormat dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);

        void submit(@NonNull List<RequestRecord> newRequests) {
            requests.clear();
            requests.addAll(newRequests);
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
            RequestRecord request = requests.get(position);
            h.item.setText(request.itemName);
            h.server.setText(request.serverName);
            h.date.setText(getString(R.string.admin_requests_date,
                    request.createdAt > 0 ? dateFormat.format(new Date(request.createdAt)) : "?"));
            boolean hasEmail = request.notifyEmail != null && !request.notifyEmail.isEmpty();
            h.notify.setVisibility(hasEmail ? View.VISIBLE : View.GONE);
            h.notify.setText(getString(R.string.admin_requests_notify, hasEmail ? request.notifyEmail : ""));

            // Fulfil and Dismiss: the card disappears when the list updates (only OPEN requests are shown).
            h.fulfil.setOnClickListener(v -> {
                setButtonsEnabled(h, false);
                requestRepository.markFulfilled(request.key, (ok, message) -> {
                    setButtonsEnabled(h, true);
                    show(message);
                });
            });
            h.dismiss.setOnClickListener(v -> {
                setButtonsEnabled(h, false);
                requestRepository.dismiss(request.key, (ok, message) -> {
                    setButtonsEnabled(h, true);
                    show(message);
                });
            });
            setButtonsEnabled(h, true);
        }

        private void setButtonsEnabled(@NonNull Holder h, boolean enabled) {
            h.fulfil.setEnabled(enabled);
            h.dismiss.setEnabled(enabled);
        }

        @Override
        public int getItemCount() {
            return requests.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView item, server, date, notify;
            final MaterialButton fulfil, dismiss;

            Holder(@NonNull View v) {
                super(v);
                item = v.findViewById(R.id.tvRequestItem);
                server = v.findViewById(R.id.tvRequestServer);
                date = v.findViewById(R.id.tvRequestDate);
                notify = v.findViewById(R.id.tvRequestNotify);
                fulfil = v.findViewById(R.id.btnRequestFulfil);
                dismiss = v.findViewById(R.id.btnRequestDismiss);
            }
        }
    }
}
