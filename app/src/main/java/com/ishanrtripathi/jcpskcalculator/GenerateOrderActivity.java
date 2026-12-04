package com.ishanrtripathi.jcpskcalculator;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

/**
 * Full-screen "Generate Order" form. Party details auto-save as the user types,
 * the order preview updates live, and the order is shared directly to WhatsApp.
 */
public class GenerateOrderActivity extends AppCompatActivity {

    private OrderStorage storage;
    private List<OrderCalculator.OrderItem> items;
    private EditText etBillTo;
    private EditText etShipTo;
    private EditText etDeliveryAddress;
    private EditText etGstn;
    private EditText etBrand;
    private SwitchCompat switchIncludePrice;
    private TextView tvOrderPreview;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        storage = new OrderStorage(this);
        AppCompatDelegate.setDefaultNightMode(
                storage.getThemeMode(OrderStorage.DEFAULT_THEME_MODE));
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generate_order);

        // The main screen saves the validated items before launching this screen.
        items = storage.loadOrderItems();
        if (items.isEmpty()) {
            Toast.makeText(this, "Add at least one item before generating order.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        constrainFormWidth();

        final View generateBottomBar = findViewById(R.id.generateBottomBar);
        final View contentRoot = findViewById(android.R.id.content);
        if (generateBottomBar != null && contentRoot != null) {
            contentRoot.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout() {
                    WindowInsetsCompat rootInsets = ViewCompat.getRootWindowInsets(contentRoot);
                    boolean imeVisible;
                    if (rootInsets != null) {
                        imeVisible = rootInsets.isVisible(WindowInsetsCompat.Type.ime());
                    } else {
                        Rect visible = new Rect();
                        contentRoot.getWindowVisibleDisplayFrame(visible);
                        int screenHeight = contentRoot.getRootView().getHeight();
                        imeVisible = (screenHeight - visible.bottom)
                                > (int) (150 * getResources().getDisplayMetrics().density);
                    }
                    int desired = imeVisible ? View.GONE : View.VISIBLE;
                    if (generateBottomBar.getVisibility() != desired) {
                        generateBottomBar.setVisibility(desired);
                    }
                }
            });
        }

        etBillTo = findViewById(R.id.etBillToParty);
        etShipTo = findViewById(R.id.etShipToParty);
        etDeliveryAddress = findViewById(R.id.etDeliveryAddress);
        etGstn = findViewById(R.id.etGstn);
        etBrand = findViewById(R.id.etBrand);
        switchIncludePrice = findViewById(R.id.switchIncludePrice);
        tvOrderPreview = findViewById(R.id.tvOrderPreview);
        TextView btnBack = findViewById(R.id.btnGenerateBack);
        Button btnShare = findViewById(R.id.btnShareOrderWhatsApp);

        etBillTo.setText(storage.getBillToParty());
        etShipTo.setText(storage.getShipToParty());
        etDeliveryAddress.setText(storage.getDeliveryAddress());
        etGstn.setText(storage.getGstn());
        etBrand.setText(storage.getBrand());
        switchIncludePrice.setChecked(storage.getIncludePriceInShare());

        refreshPreview();

        switchIncludePrice.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                storage.setIncludePriceInShare(isChecked);
                refreshPreview();
            }
        });

        etBillTo.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                storage.setBillToParty(s.toString());
                refreshPreview();
            }
        });
        etShipTo.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                storage.setShipToParty(s.toString());
                refreshPreview();
            }
        });
        etDeliveryAddress.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                storage.setDeliveryAddress(s.toString());
                refreshPreview();
            }
        });
        etGstn.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                storage.setGstn(s.toString());
                refreshPreview();
            }
        });
        etBrand.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                storage.setBrand(s.toString());
                refreshPreview();
            }
        });

        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        btnShare.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareViaWhatsApp();
            }
        });
    }

    /**
     * On tablets the form would stretch edge to edge, so cap it at the dialog max width
     * and center it. On phones it simply fills the available width.
     */
    private void constrainFormWidth() {
        View formContainer = findViewById(R.id.formContainer);
        int maxWidth = getResources().getDimensionPixelSize(R.dimen.ob_dialog_max_width);
        int horizontalPadding = getResources().getDimensionPixelSize(R.dimen.ob_horizontal_padding);
        int available = getResources().getDisplayMetrics().widthPixels - 2 * horizontalPadding;
        int targetWidth = Math.min(available, maxWidth);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                targetWidth, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL);
        formContainer.setLayoutParams(lp);
    }

    private OrderCalculator.PartyDetails currentParty() {
        return new OrderCalculator.PartyDetails(
                etBillTo.getText().toString(),
                etShipTo.getText().toString(),
                etDeliveryAddress.getText().toString(),
                etGstn.getText().toString(),
                etBrand.getText().toString()
        );
    }

    private void refreshPreview() {
        tvOrderPreview.setText(OrderCalculator.formatWhatsAppOrder(
                items, switchIncludePrice.isChecked(), currentParty()));
    }

    private void shareViaWhatsApp() {
        String message = OrderCalculator.formatWhatsAppOrder(
                items, switchIncludePrice.isChecked(), currentParty());
        if (!trySendViaWhatsApp(message, "com.whatsapp")) {
            if (!trySendViaWhatsApp(message, "com.whatsapp.w4b")) {
                Toast.makeText(this, "WhatsApp is not installed on this device.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private boolean trySendViaWhatsApp(String message, String packageName) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.setPackage(packageName);
        intent.putExtra(Intent.EXTRA_TEXT, message);
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }

    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void afterTextChanged(Editable s) {
        }
    }
}
