package com.example.tibimarche;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TableLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class Imbuements extends AppCompatActivity {

    RadioGroup imbuRadGroup;
    RadioButton vampirismRbtn, voidRbtn, strikeRbtn;

    TableLayout imbuTableLayout;

    TextView txtItem1, txtItem2, txtItem3;
    EditText edtGoldToken, edtItem1, edtItem2, edtItem3;

    Button btnSubmit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_imbuements);

        imbuRadGroup = findViewById(R.id.imbuRadGroup);
        vampirismRbtn = findViewById(R.id.vampirismRbtn);
        voidRbtn = findViewById(R.id.voidRdbtn);
        strikeRbtn = findViewById(R.id.strikeRdbtn);

        imbuTableLayout = findViewById(R.id.imbuTableLayout);
        txtItem1 = findViewById(R.id.txtItem1);
        txtItem2 = findViewById(R.id.txtItem2);
        txtItem3 = findViewById(R.id.txtItem3);
        edtItem1 = findViewById(R.id.edtItem1);
        edtItem2 = findViewById(R.id.edtItem2);
        edtItem3 = findViewById(R.id.edtItem3);
        edtGoldToken = findViewById(R.id.edtGoldToken);

        imbuRadGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(@NonNull RadioGroup group, int checkedId) {
                if (checkedId != -1){
                    imbuTableLayout.setVisibility(View.VISIBLE);
                }
                else {
                    imbuTableLayout.setVisibility(View.GONE);
                    imbuRadGroup.clearCheck();

                }
            }
        });

    }
}