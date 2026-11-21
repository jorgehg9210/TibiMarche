package com.example.tibimarche.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.tibimarche.MainActivity;
import com.example.tibimarche.R;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.google.android.material.appbar.MaterialToolbar;

/**
 * S4: base for admin screens that are not built yet. Shows the title, a
 * "Coming in sprint N" label, a short description and the admin bottom bar,
 * so every admin icon and menu button works before its real screen exists.
 *
 * When a card builds the real screen: make it a normal admin activity that
 * includes the AdminBottomNavFragment and implements BottomNavHost, point the
 * bar or menu at it, and delete the placeholder subclass.
 */
public abstract class AdminComingSoonActivity extends AppCompatActivity implements BottomNavHost {

    @StringRes
    protected abstract int titleRes();

    @StringRes
    protected abstract int descriptionRes();

    /** e.g. R.string.sprint_7 -> "Coming in sprint 7". */
    @StringRes
    protected abstract int sprintRes();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!ServiceLocator.auth().isAdmin()) {
            // Admin screens are for admins only.
            // TODO(J - S2): send to the real Login screen once it exists.
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_coming_soon);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.adminRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.tbAdmin);
        toolbar.setTitle(titleRes());

        TextView tvSprint = findViewById(R.id.tvComingSoonSprint);
        tvSprint.setText(getString(R.string.admin_coming_in, getString(sprintRes())));

        TextView tvDescription = findViewById(R.id.tvComingSoonDescription);
        tvDescription.setText(descriptionRes());
    }
}
