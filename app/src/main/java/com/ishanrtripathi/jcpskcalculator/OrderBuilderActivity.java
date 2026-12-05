package com.ishanrtripathi.jcpskcalculator;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import androidx.core.content.ContextCompat;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.DecelerateInterpolator;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class OrderBuilderActivity extends AppCompatActivity {

    private static final long SPLASH_DURATION_MS = 2000L;
    private static boolean splashShownThisProcess = false;

    private OrderStorage storage;
    private PlayUpdateManager playUpdateManager;
    private final List<RowHolder> rowHolders = new ArrayList<RowHolder>();
    private String[] sizeLabels;

    private View orderBuilderRoot;
    private View bottomActionBar;
    private ViewGroup summaryCardContainer;
    private View summaryExpanded;
    private View summaryCollapsed;
    private TextView tvTotalBill;
    private TextView tvSummaryUnits;
    private TextView tvSummaryRm;
    private TextView tvSummaryMt;
    private TextView tvCompactBill;
    private TextView tvCompactMetrics;
    private TextView tvItemCount;
    private View emptyStateCard;
    private LinearLayout itemsContainer;
    private ScrollView orderScrollView;
    private boolean isSummaryCollapsed = false;
    private boolean isAnimatingSummary = false;
    private boolean isKeyboardVisible = false;
    private ValueAnimator summaryAnimator;
    private int expandedSummaryHeight = 0;
    private int collapsedSummaryHeight = 0;

    private static class RowHolder {
        final View rootView;
        final Spinner spinnerSize;
        final View customSizeInlineContainer;
        final EditText etCustomSize;
        final TextView btnSwitchToPreset;
        final EditText etUnits;
        final TextView tvRmLabel;
        final EditText etRm;
        final EditText etPrice;
        final TextView tvRowStatus;
        final TextView tvRowTotal;
        final OrderCalculator.OrderItem item;
        boolean suppressPriceWatcher = false;
        boolean suppressSizeSelection = false;
        boolean suppressCustomSizeWatcher = false;
        boolean suppressRmWatcher = false;

        RowHolder(View rootView, OrderCalculator.OrderItem item) {
            this.rootView = rootView;
            this.item = item;
            this.spinnerSize = rootView.findViewById(R.id.spinnerSize);
            this.customSizeInlineContainer = rootView.findViewById(R.id.customSizeInlineContainer);
            this.etCustomSize = rootView.findViewById(R.id.etCustomSize);
            this.btnSwitchToPreset = rootView.findViewById(R.id.btnSwitchToPreset);
            this.etUnits = rootView.findViewById(R.id.etUnits);
            this.tvRmLabel = rootView.findViewById(R.id.tvRmLabel);
            this.etRm = rootView.findViewById(R.id.etRm);
            this.etPrice = rootView.findViewById(R.id.etPrice);
            this.tvRowStatus = rootView.findViewById(R.id.tvRowStatus);
            this.tvRowTotal = rootView.findViewById(R.id.tvRowTotal);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);
        if (!splashShownThisProcess && savedInstanceState == null) {
            splashShownThisProcess = true;
            final long splashEndTime = SystemClock.uptimeMillis() + SPLASH_DURATION_MS;
            splashScreen.setKeepOnScreenCondition(new SplashScreen.KeepOnScreenCondition() {
                @Override
                public boolean shouldKeepOnScreen() {
                    return SystemClock.uptimeMillis() < splashEndTime;
                }
            });
        }

        storage = new OrderStorage(this);
        int savedThemeMode = storage.getThemeMode(OrderStorage.DEFAULT_THEME_MODE);
        AppCompatDelegate.setDefaultNightMode(savedThemeMode);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_builder);

        buildSizeLabels();

        orderBuilderRoot = findViewById(R.id.orderBuilderRoot);
        bottomActionBar = findViewById(R.id.bottomActionBar);
        summaryCardContainer = findViewById(R.id.summaryCardContainer);
        summaryExpanded = findViewById(R.id.summaryExpanded);
        summaryCollapsed = findViewById(R.id.summaryCollapsed);
        tvTotalBill = findViewById(R.id.tvTotalBill);
        tvSummaryUnits = findViewById(R.id.tvSummaryUnits);
        tvSummaryRm = findViewById(R.id.tvSummaryRm);
        tvSummaryMt = findViewById(R.id.tvSummaryMt);
        tvCompactBill = findViewById(R.id.tvCompactBill);
        tvCompactMetrics = findViewById(R.id.tvCompactMetrics);
        tvItemCount = findViewById(R.id.tvItemCount);
        emptyStateCard = findViewById(R.id.emptyStateCard);
        itemsContainer = findViewById(R.id.itemsContainer);
        orderScrollView = findViewById(R.id.orderScrollView);
        orderScrollView.getViewTreeObserver().addOnScrollChangedListener(new ViewTreeObserver.OnScrollChangedListener() {
            @Override
            public void onScrollChanged() {
                if (isAnimatingSummary
                        || getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE) {
                    return;
                }
                int scrollY = orderScrollView.getScrollY();
                if (isKeyboardVisible) {
                    // Keyboard open: never expand the summary in portrait.
                    if (!isSummaryCollapsed) {
                        setSummaryCollapsed(true, false);
                    }
                    return;
                }
                if (!isSummaryCollapsed && scrollY > 120) {
                    setSummaryCollapsed(true, true);
                } else if (isSummaryCollapsed && scrollY <= 10) {
                    setSummaryCollapsed(false, true);
                }
            }
        });
        orderScrollView.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                if (bottom < oldBottom) {
                    scrollFocusedCardIntoView();
                }
            }
        });

        orderBuilderRoot.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                boolean imeVisible = isSoftKeyboardVisible();
                boolean isPortrait = getResources().getConfiguration().orientation
                        != Configuration.ORIENTATION_LANDSCAPE;

                if (imeVisible != isKeyboardVisible) {
                    isKeyboardVisible = imeVisible;
                    if (bottomActionBar != null) {
                        bottomActionBar.setVisibility(imeVisible ? View.GONE : View.VISIBLE);
                    }
                    if (isPortrait) {
                        if (imeVisible) {
                            // Snap immediately so the order card has room above the keyboard.
                            setSummaryCollapsed(true, false);
                        } else if (isSummaryCollapsed && orderScrollView.getScrollY() <= 10) {
                            setSummaryCollapsed(false, true);
                        }
                    }
                    if (imeVisible) {
                        scrollFocusedCardIntoView();
                    }
                } else if (imeVisible && isPortrait && !isSummaryCollapsed) {
                    // Some devices report the keyboard late or re-expand during resize;
                    // keep forcing the compact summary while the keyboard is open.
                    setSummaryCollapsed(true, false);
                    scrollFocusedCardIntoView();
                }
            }
        });

        ImageButton btnThemeToggle = findViewById(R.id.btnThemeToggle);
        boolean isCurrentlyDark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        btnThemeToggle.setImageResource(isCurrentlyDark ? R.drawable.ic_ob_theme_light : R.drawable.ic_ob_theme_dark);
        btnThemeToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean darkNow = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                        == Configuration.UI_MODE_NIGHT_YES;
                int nextMode = darkNow ? AppCompatDelegate.MODE_NIGHT_NO : AppCompatDelegate.MODE_NIGHT_YES;
                storage.setThemeMode(nextMode);
                AppCompatDelegate.setDefaultNightMode(nextMode);
                recreate();
            }
        });

        ImageButton btnShareApp = findViewById(R.id.btnShareApp);
        btnShareApp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(
                        Intent.EXTRA_TEXT,
                        "Download Sheet Calculator: https://play.google.com/store/apps/details?id=com.ishanrtripathi.jcpskcalculator"
                );
                startActivity(Intent.createChooser(shareIntent, "Share Sheet Calculator"));
            }
        });

        ImageButton btnCredits = findViewById(R.id.btnCredits);
        btnCredits.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(OrderBuilderActivity.this, Credits.class));
            }
        });

        Button btnResetOrder = findViewById(R.id.btnResetOrder);
        btnResetOrder.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetOrder();
            }
        });

        Button btnAddItem = findViewById(R.id.btnAddItem);
        btnAddItem.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addNewItemCard();
            }
        });

        Button btnGenerateOrder = findViewById(R.id.btnShareWhatsApp);
        btnGenerateOrder.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openGenerateOrderDialog();
            }
        });

        restoreSavedItems();

        playUpdateManager = new PlayUpdateManager(this, orderBuilderRoot);
        playUpdateManager.checkForUpdate();

        // Self-hosted channel for APKs not installed from Play (skipped automatically for Play installs).
        new SelfUpdateManager(this).check();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (playUpdateManager != null) {
            playUpdateManager.onResume();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (playUpdateManager != null) {
            playUpdateManager.onActivityResult(requestCode, resultCode, data);
        }
    }

    @Override
    protected void onDestroy() {
        if (playUpdateManager != null) {
            playUpdateManager.onDestroy();
        }
        super.onDestroy();
    }

    private void buildSizeLabels() {
        int presetCount = OrderCalculator.AVAILABLE_SIZES.length;
        sizeLabels = new String[presetCount + 1];
        for (int i = 0; i < presetCount; i++) {
            sizeLabels[i] = OrderCalculator.formatSize(OrderCalculator.AVAILABLE_SIZES[i]) + " m";
        }
        sizeLabels[presetCount] = "Custom...";
    }

    private void restoreSavedItems() {
        List<OrderCalculator.OrderItem> saved = storage.loadOrderItems();
        if (saved != null && !saved.isEmpty()) {
            for (OrderCalculator.OrderItem item : saved) {
                if (!item.hasPrice) {
                    Double savedPrice = storage.getSavedPriceForSize(item.size);
                    if (savedPrice != null) {
                        item.pricePerRm = savedPrice;
                        item.hasPrice = true;
                    }
                }
                inflateAndAttachRow(item, false);
            }
        }
        refreshSummary(false);
    }

    private double pickNextAvailableSize() {
        Set<String> usedSizes = new HashSet<String>();
        for (RowHolder holder : rowHolders) {
            usedSizes.add(OrderCalculator.formatSize(holder.item.size));
        }
        for (double size : OrderCalculator.AVAILABLE_SIZES) {
            if (!usedSizes.contains(OrderCalculator.formatSize(size))) {
                return size;
            }
        }
        return OrderCalculator.AVAILABLE_SIZES[0];
    }

    private int indexOfSize(double size) {
        String target = OrderCalculator.formatSize(size);
        for (int i = 0; i < OrderCalculator.AVAILABLE_SIZES.length; i++) {
            if (OrderCalculator.formatSize(OrderCalculator.AVAILABLE_SIZES[i]).equals(target)) {
                return i;
            }
        }
        return OrderCalculator.AVAILABLE_SIZES.length; // Custom...
    }

    private void addNewItemCard() {
        double size = pickNextAvailableSize();
        Double savedPrice = storage.getSavedPriceForSize(size);
        double price = savedPrice != null ? savedPrice : 0.0;
        boolean hasPrice = savedPrice != null && savedPrice > 0;
        OrderCalculator.OrderItem item = new OrderCalculator.OrderItem(size, 0, price, hasPrice);
        final RowHolder holder = inflateAndAttachRow(item, true);
        refreshSummary(true);

        orderScrollView.post(new Runnable() {
            @Override
            public void run() {
                holder.etUnits.requestFocus();
                scrollCardIntoView(holder.rootView);
            }
        });
    }

    private RowHolder inflateAndAttachRow(OrderCalculator.OrderItem item, boolean isNew) {
        LayoutInflater inflater = LayoutInflater.from(this);
        View cardView = inflater.inflate(R.layout.item_order_card, itemsContainer, false);
        final RowHolder holder = new RowHolder(cardView, item);

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                R.layout.item_spinner_selected,
                sizeLabels
        );
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        holder.spinnerSize.setAdapter(adapter);

        int initialIndex = item.isCustom ? OrderCalculator.AVAILABLE_SIZES.length : indexOfSize(item.size);
        holder.suppressSizeSelection = true;
        holder.spinnerSize.setSelection(initialIndex, false);
        holder.suppressSizeSelection = false;

        applyCustomModeUi(holder, item.isCustom);
        if (item.isCustom) {
            holder.suppressCustomSizeWatcher = true;
            holder.etCustomSize.setText(item.customSizeLabel);
            holder.suppressCustomSizeWatcher = false;
            if (item.customRm > 0) {
                holder.suppressRmWatcher = true;
                holder.etRm.setText(OrderCalculator.formatRm(item.customRm));
                holder.suppressRmWatcher = false;
            } else {
                holder.suppressRmWatcher = true;
                holder.etRm.setText("");
                holder.suppressRmWatcher = false;
            }
        }

        if (item.units > 0) {
            holder.etUnits.setText(String.valueOf(item.units));
        }
        if (item.hasPrice && item.pricePerRm > 0) {
            holder.suppressPriceWatcher = true;
            holder.etPrice.setText(OrderCalculator.formatCurrency(item.pricePerRm));
            holder.suppressPriceWatcher = false;
        }

        View.OnFocusChangeListener cardFocusListener = new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (hasFocus) {
                    scrollCardIntoView(holder.rootView);
                }
            }
        };
        View.OnClickListener cardClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                scrollCardIntoView(holder.rootView);
            }
        };
        holder.etCustomSize.setOnFocusChangeListener(cardFocusListener);
        holder.etUnits.setOnFocusChangeListener(cardFocusListener);
        holder.etRm.setOnFocusChangeListener(cardFocusListener);
        holder.etPrice.setOnFocusChangeListener(cardFocusListener);
        holder.etCustomSize.setOnClickListener(cardClickListener);
        holder.etUnits.setOnClickListener(cardClickListener);
        holder.etRm.setOnClickListener(cardClickListener);
        holder.etPrice.setOnClickListener(cardClickListener);

        holder.btnSwitchToPreset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                holder.item.isCustom = false;
                holder.item.customSizeLabel = "";
                holder.item.customRm = 0.0;
                double presetSize = OrderCalculator.AVAILABLE_SIZES[0];
                holder.item.size = presetSize;
                holder.suppressSizeSelection = true;
                holder.spinnerSize.setSelection(0, false);
                holder.suppressSizeSelection = false;
                applyCustomModeUi(holder, false);

                Double savedPrice = storage.getSavedPriceForSize(presetSize);
                holder.suppressPriceWatcher = true;
                if (savedPrice != null && savedPrice > 0) {
                    holder.item.pricePerRm = savedPrice;
                    holder.item.hasPrice = true;
                    holder.etPrice.setText(OrderCalculator.formatCurrency(savedPrice));
                } else {
                    holder.item.pricePerRm = 0.0;
                    holder.item.hasPrice = false;
                    holder.etPrice.setText("");
                }
                holder.suppressPriceWatcher = false;

                updateRowDisplay(holder);
                refreshSummary(true);
            }
        });

        holder.spinnerSize.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (holder.suppressSizeSelection) {
                    return;
                }
                if (position == OrderCalculator.AVAILABLE_SIZES.length) {
                    holder.item.isCustom = true;
                    holder.item.size = 0.0;
                    holder.item.customSizeLabel = holder.etCustomSize.getText().toString().trim();
                    applyCustomModeUi(holder, true);
                    holder.suppressRmWatcher = true;
                    holder.etRm.setText(holder.item.customRm > 0 ? OrderCalculator.formatRm(holder.item.customRm) : "");
                    holder.suppressRmWatcher = false;
                    holder.etCustomSize.requestFocus();
                    updateRowDisplay(holder);
                    refreshSummary(true);
                    return;
                }

                holder.item.isCustom = false;
                applyCustomModeUi(holder, false);
                double newSize = OrderCalculator.AVAILABLE_SIZES[position];
                if (OrderCalculator.formatSize(newSize).equals(OrderCalculator.formatSize(holder.item.size))) {
                    return;
                }
                holder.item.size = newSize;

                Double savedPrice = storage.getSavedPriceForSize(newSize);
                holder.suppressPriceWatcher = true;
                if (savedPrice != null && savedPrice > 0) {
                    holder.item.pricePerRm = savedPrice;
                    holder.item.hasPrice = true;
                    holder.etPrice.setText(OrderCalculator.formatCurrency(savedPrice));
                } else {
                    holder.item.pricePerRm = 0.0;
                    holder.item.hasPrice = false;
                    holder.etPrice.setText("");
                }
                holder.suppressPriceWatcher = false;

                updateRowDisplay(holder);
                refreshSummary(true);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        holder.etCustomSize.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (holder.suppressCustomSizeWatcher || !holder.item.isCustom) {
                    return;
                }
                holder.item.customSizeLabel = s.toString().trim();
                if (!holder.item.customSizeLabel.isEmpty() && !holder.item.hasPrice) {
                    Double savedPrice = storage.getSavedPriceForKey(holder.item.customSizeLabel);
                    if (savedPrice != null && savedPrice > 0) {
                        holder.suppressPriceWatcher = true;
                        holder.item.pricePerRm = savedPrice;
                        holder.item.hasPrice = true;
                        holder.etPrice.setText(OrderCalculator.formatCurrency(savedPrice));
                        holder.suppressPriceWatcher = false;
                    }
                }
                updateRowDisplay(holder);
                refreshSummary(true);
            }
        });

        holder.etRm.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (holder.suppressRmWatcher || !holder.item.isCustom) {
                    return;
                }
                String text = s.toString().trim();
                if (text.isEmpty()) {
                    holder.item.customRm = 0.0;
                } else {
                    try {
                        double parsed = Double.parseDouble(text);
                        holder.item.customRm = parsed > 0 ? parsed : 0.0;
                    } catch (NumberFormatException e) {
                        holder.item.customRm = 0.0;
                    }
                }
                updateRowDisplay(holder);
                refreshSummary(true);
            }
        });

        holder.etUnits.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String text = s.toString().trim();
                if (text.isEmpty()) {
                    holder.item.units = 0;
                } else {
                    try {
                        holder.item.units = Integer.parseInt(text);
                    } catch (NumberFormatException e) {
                        holder.item.units = 0;
                    }
                }
                updateRowDisplay(holder);
                refreshSummary(true);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        holder.etPrice.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (holder.suppressPriceWatcher) {
                    return;
                }
                String text = s.toString().trim();
                if (text.isEmpty()) {
                    holder.item.pricePerRm = 0.0;
                    holder.item.hasPrice = false;
                } else {
                    try {
                        double parsed = Double.parseDouble(text);
                        if (parsed > 0) {
                            holder.item.pricePerRm = parsed;
                            holder.item.hasPrice = true;
                            storage.savePriceForKey(holder.item.getSizeDisplay(), parsed);
                        } else {
                            holder.item.pricePerRm = 0.0;
                            holder.item.hasPrice = false;
                        }
                    } catch (NumberFormatException e) {
                        holder.item.pricePerRm = 0.0;
                        holder.item.hasPrice = false;
                    }
                }
                updateRowDisplay(holder);
                refreshSummary(true);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        TextView btnRemove = cardView.findViewById(R.id.btnRemoveItem);
        btnRemove.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                itemsContainer.removeView(holder.rootView);
                rowHolders.remove(holder);
                refreshSummary(true);
            }
        });

        rowHolders.add(holder);
        itemsContainer.addView(cardView);
        updateRowDisplay(holder);
        return holder;
    }

    private void applyCustomModeUi(RowHolder holder, boolean isCustom) {
        holder.spinnerSize.setVisibility(isCustom ? View.GONE : View.VISIBLE);
        holder.customSizeInlineContainer.setVisibility(isCustom ? View.VISIBLE : View.GONE);

        holder.etRm.setEnabled(isCustom);
        holder.etRm.setFocusable(isCustom);
        holder.etRm.setFocusableInTouchMode(isCustom);
        if (isCustom) {
            holder.tvRmLabel.setText("RM");
            holder.etRm.setBackgroundResource(R.drawable.bg_ob_input);
            holder.etRm.setTextColor(ContextCompat.getColor(this, R.color.ob_text_primary));
        } else {
            holder.tvRmLabel.setText(R.string.ob_rm_label);
            holder.etRm.setBackgroundResource(R.drawable.bg_ob_rm_pill);
            holder.etRm.setTextColor(ContextCompat.getColor(this, R.color.ob_rm_text));
        }
    }

    private void updateRowDisplay(RowHolder holder) {
        if (!holder.item.isCustom) {
            double rm = holder.item.getRm();
            holder.suppressRmWatcher = true;
            holder.etRm.setText(OrderCalculator.formatRm(rm));
            holder.suppressRmWatcher = false;
        } else {
            holder.customSizeInlineContainer.setBackgroundResource(
                    !holder.item.getSizeDisplay().isEmpty() ? R.drawable.bg_ob_input : R.drawable.bg_ob_input_error
            );
        }
        holder.tvRowTotal.setText("₹ " + OrderCalculator.formatCurrency(holder.item.getAmount()));

        boolean priceMissing = !holder.item.hasPrice || holder.item.pricePerRm <= 0;
        if (priceMissing) {
            holder.etPrice.setBackgroundResource(R.drawable.bg_ob_input_error);
            holder.tvRowStatus.setText(R.string.ob_price_required);
            holder.tvRowStatus.setTextColor(ContextCompat.getColor(this, R.color.ob_error));
        } else {
            holder.etPrice.setBackgroundResource(R.drawable.bg_ob_input);
            holder.tvRowStatus.setText(R.string.ob_row_amount);
            holder.tvRowStatus.setTextColor(ContextCompat.getColor(this, R.color.ob_text_secondary));
        }
    }

    private List<OrderCalculator.OrderItem> collectItems() {
        List<OrderCalculator.OrderItem> items = new ArrayList<OrderCalculator.OrderItem>();
        for (RowHolder holder : rowHolders) {
            items.add(holder.item);
        }
        return items;
    }

    private void refreshSummary(boolean persist) {
        List<OrderCalculator.OrderItem> items = collectItems();
        OrderCalculator.OrderSummary summary = OrderCalculator.summarize(items);

        String billStr = "₹ " + OrderCalculator.formatCurrency(summary.totalBill);
        String rmStr = OrderCalculator.formatRm(summary.totalRm);
        String mtStr = OrderCalculator.formatMt(summary.totalMt);

        tvTotalBill.setText(billStr);
        tvSummaryUnits.setText(String.valueOf(summary.totalUnits));
        tvSummaryRm.setText(rmStr);
        tvSummaryMt.setText(mtStr);

        tvCompactBill.setText(billStr);
        tvCompactMetrics.setText(summary.totalUnits + " U  •  " + rmStr + " RM  •  " + mtStr + " MT");

        int count = rowHolders.size();
        tvItemCount.setText(count == 1 ? "1 item" : count + " items");
        emptyStateCard.setVisibility(count == 0 ? View.VISIBLE : View.GONE);

        if (persist) {
            storage.saveOrderItems(items);
        }
    }

    private void resetOrder() {
        itemsContainer.removeAllViews();
        rowHolders.clear();
        storage.clearOrderItems();
        refreshSummary(false);
    }

    private void openGenerateOrderDialog() {
        if (rowHolders.isEmpty()) {
            Toast.makeText(this, "Add at least one item before generating order.", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean hasAnyUnitsOrRm = false;
        for (RowHolder holder : rowHolders) {
            if (holder.item.isCustom && holder.item.getSizeDisplay().isEmpty()) {
                holder.customSizeInlineContainer.setBackgroundResource(R.drawable.bg_ob_input_error);
                holder.etCustomSize.requestFocus();
                Toast.makeText(this, "Please enter a custom size.", Toast.LENGTH_LONG).show();
                return;
            }
            if (!holder.item.hasPrice || holder.item.pricePerRm <= 0) {
                updateRowDisplay(holder);
                holder.etPrice.requestFocus();
                Toast.makeText(
                        this,
                        "Price / RM is mandatory for size " + holder.item.getSizeDisplay(),
                        Toast.LENGTH_LONG
                ).show();
                return;
            }
            if (holder.item.units > 0 || (holder.item.isCustom && holder.item.getRm() > 0)) {
                hasAnyUnitsOrRm = true;
            }
        }

        if (!hasAnyUnitsOrRm) {
            rowHolders.get(0).etUnits.requestFocus();
            Toast.makeText(this, "Enter units for at least one item.", Toast.LENGTH_SHORT).show();
            return;
        }

        final List<OrderCalculator.OrderItem> items = collectItems();
        storage.saveOrderItems(items);

        startActivity(new Intent(this, GenerateOrderActivity.class));
    }

    /**
     * Detects the soft keyboard using both IME insets and the visible-frame height drop.
     * Some OEM/devices leave IME insets empty after adjustResize, so the height check is required.
     */
    private boolean isSoftKeyboardVisible() {
        WindowInsetsCompat rootInsets = ViewCompat.getRootWindowInsets(orderBuilderRoot);
        if (rootInsets != null && rootInsets.isVisible(WindowInsetsCompat.Type.ime())) {
            return true;
        }
        Rect visible = new Rect();
        orderBuilderRoot.getWindowVisibleDisplayFrame(visible);
        int screenHeight = orderBuilderRoot.getRootView().getHeight();
        int covered = screenHeight - visible.bottom;
        return covered > (int) (100 * getResources().getDisplayMetrics().density);
    }

    private void setSummaryCollapsed(boolean collapsed) {
        setSummaryCollapsed(collapsed, true);
    }

    private void setSummaryCollapsed(final boolean collapsed, boolean animate) {
        if (isSummaryCollapsed == collapsed && !isAnimatingSummary) {
            // Already in the desired end state.
            if (collapsed) {
                summaryExpanded.setVisibility(View.GONE);
                summaryCollapsed.setVisibility(View.VISIBLE);
                summaryExpanded.setAlpha(0f);
                summaryCollapsed.setAlpha(1f);
            }
            return;
        }
        isSummaryCollapsed = collapsed;

        if (summaryAnimator != null && summaryAnimator.isRunning()) {
            summaryAnimator.cancel();
        }

        int widthSpec = View.MeasureSpec.makeMeasureSpec(
                Math.max(summaryCardContainer.getWidth(), 1), View.MeasureSpec.EXACTLY);
        int unspec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);

        if (expandedSummaryHeight == 0) {
            summaryExpanded.measure(widthSpec, unspec);
            expandedSummaryHeight = summaryExpanded.getMeasuredHeight()
                    + summaryCardContainer.getPaddingTop()
                    + summaryCardContainer.getPaddingBottom();
        }
        if (collapsedSummaryHeight == 0) {
            summaryCollapsed.measure(widthSpec, unspec);
            collapsedSummaryHeight = summaryCollapsed.getMeasuredHeight()
                    + summaryCardContainer.getPaddingTop()
                    + summaryCardContainer.getPaddingBottom();
        }

        if (!animate) {
            // Instant swap used when the keyboard opens so the focused card gets space now.
            isAnimatingSummary = false;
            summaryExpanded.setVisibility(collapsed ? View.GONE : View.VISIBLE);
            summaryCollapsed.setVisibility(collapsed ? View.VISIBLE : View.GONE);
            summaryExpanded.setAlpha(collapsed ? 0f : 1f);
            summaryCollapsed.setAlpha(collapsed ? 1f : 0f);
            ViewGroup.LayoutParams lp = summaryCardContainer.getLayoutParams();
            lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            summaryCardContainer.setLayoutParams(lp);
            summaryCardContainer.requestLayout();
            return;
        }

        final int startHeight = summaryCardContainer.getHeight() > 0
                ? summaryCardContainer.getHeight()
                : (collapsed ? expandedSummaryHeight : collapsedSummaryHeight);
        final int endHeight = collapsed ? collapsedSummaryHeight : expandedSummaryHeight;

        summaryExpanded.setVisibility(View.VISIBLE);
        summaryCollapsed.setVisibility(View.VISIBLE);

        isAnimatingSummary = true;
        summaryAnimator = ValueAnimator.ofFloat(0f, 1f);
        summaryAnimator.setDuration(220);
        summaryAnimator.setInterpolator(new DecelerateInterpolator());
        summaryAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float fraction = (Float) animation.getAnimatedValue();
                int currentHeight = (int) (startHeight + (endHeight - startHeight) * fraction);
                ViewGroup.LayoutParams lp = summaryCardContainer.getLayoutParams();
                lp.height = currentHeight;
                summaryCardContainer.setLayoutParams(lp);

                summaryExpanded.setAlpha(collapsed ? (1f - fraction) : fraction);
                summaryCollapsed.setAlpha(collapsed ? fraction : (1f - fraction));
            }
        });
        summaryAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                summaryExpanded.setVisibility(collapsed ? View.GONE : View.VISIBLE);
                summaryCollapsed.setVisibility(collapsed ? View.VISIBLE : View.GONE);
                summaryExpanded.setAlpha(collapsed ? 0f : 1f);
                summaryCollapsed.setAlpha(collapsed ? 1f : 0f);
                ViewGroup.LayoutParams lp = summaryCardContainer.getLayoutParams();
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                summaryCardContainer.setLayoutParams(lp);
                summaryCardContainer.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        isAnimatingSummary = false;
                    }
                }, 120);
            }
        });
        summaryAnimator.start();
    }

    private void scrollFocusedCardIntoView() {
        View focused = getCurrentFocus();
        if (focused == null) {
            return;
        }
        for (RowHolder holder : rowHolders) {
            if (isDescendantOf(focused, holder.rootView)) {
                scrollCardIntoView(holder.rootView);
                return;
            }
        }
    }

    private boolean isDescendantOf(View child, View parent) {
        View current = child;
        while (current != null) {
            if (current == parent) {
                return true;
            }
            if (current.getParent() instanceof View) {
                current = (View) current.getParent();
            } else {
                break;
            }
        }
        return false;
    }

    private void scrollCardIntoView(final View cardView) {
        if (orderScrollView == null || cardView == null) {
            return;
        }
        Runnable scrollAction = new Runnable() {
            @Override
            public void run() {
                performScrollCardIntoView(cardView);
            }
        };
        orderScrollView.post(scrollAction);
        // Retry after the keyboard resize + any summary snap have settled.
        orderScrollView.postDelayed(scrollAction, 120);
        orderScrollView.postDelayed(scrollAction, 320);
    }

    private void performScrollCardIntoView(View cardView) {
        if (orderScrollView == null || cardView == null) {
            return;
        }
        Rect rect = new Rect();
        cardView.getDrawingRect(rect);
        try {
            orderScrollView.offsetDescendantRectToMyCoords(cardView, rect);
        } catch (IllegalArgumentException e) {
            return;
        }
        int extra = (int) (16 * getResources().getDisplayMetrics().density);
        int scrollHeight = orderScrollView.getHeight();
        if (scrollHeight <= 0) {
            return;
        }
        int currentScrollY = orderScrollView.getScrollY();
        int cardHeight = rect.height();
        if (cardHeight + extra > scrollHeight) {
            View focused = getCurrentFocus();
            if (focused != null && isDescendantOf(focused, cardView)) {
                Rect focusRect = new Rect();
                focused.getDrawingRect(focusRect);
                try {
                    orderScrollView.offsetDescendantRectToMyCoords(focused, focusRect);
                    int focusBottom = focusRect.bottom + extra;
                    if (focusBottom > currentScrollY + scrollHeight) {
                        orderScrollView.smoothScrollTo(0, focusBottom - scrollHeight);
                    } else if (focusRect.top < currentScrollY) {
                        orderScrollView.smoothScrollTo(0, Math.max(0, focusRect.top - extra));
                    }
                    return;
                } catch (IllegalArgumentException ignored) {
                }
            }
            orderScrollView.smoothScrollTo(0, Math.max(0, rect.top - extra));
            return;
        }
        int targetBottom = rect.bottom + extra;
        if (targetBottom > currentScrollY + scrollHeight) {
            orderScrollView.smoothScrollTo(0, targetBottom - scrollHeight);
        } else if (rect.top < currentScrollY) {
            orderScrollView.smoothScrollTo(0, Math.max(0, rect.top - extra));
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
