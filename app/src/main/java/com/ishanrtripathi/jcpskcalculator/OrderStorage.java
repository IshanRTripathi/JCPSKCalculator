package com.ishanrtripathi.jcpskcalculator;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class OrderStorage {

    private static final String PREFS_NAME = "jcpsk_order_builder_prefs";
    private static final String KEY_PRICE_PREFIX = "price_for_size_";
    private static final String KEY_INCLUDE_PRICE = "include_price_in_share";
    private static final String KEY_ORDER_ITEMS = "saved_order_items_json";
    private static final String KEY_BILL_TO = "party_bill_to";
    private static final String KEY_SHIP_TO = "party_ship_to";
    private static final String KEY_DELIVERY_ADDRESS = "party_delivery_address";
    private static final String KEY_GSTN = "party_gstn";
    private static final String KEY_BRAND = "party_brand";
    private static final String KEY_THEME_MODE = "theme_night_mode";

    public static final String DEFAULT_BILL_TO_PARTY = "SS ASSOCIATES";

    /** App opens in light mode until the user explicitly switches the theme. */
    public static final int DEFAULT_THEME_MODE = AppCompatDelegate.MODE_NIGHT_NO;

    private final SharedPreferences prefs;

    public OrderStorage(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void savePriceForSize(double size, double pricePerRm) {
        savePriceForKey(OrderCalculator.formatSize(size), pricePerRm);
    }

    public Double getSavedPriceForSize(double size) {
        return getSavedPriceForKey(OrderCalculator.formatSize(size));
    }

    public void savePriceForKey(String key, double pricePerRm) {
        if (key != null && !key.trim().isEmpty() && pricePerRm > 0) {
            prefs.edit().putString(KEY_PRICE_PREFIX + key.trim().toLowerCase(), OrderCalculator.formatCurrency(pricePerRm)).apply();
        }
    }

    public Double getSavedPriceForKey(String key) {
        if (key == null || key.trim().isEmpty()) {
            return null;
        }
        String raw = prefs.getString(KEY_PRICE_PREFIX + key.trim().toLowerCase(), null);
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            double val = Double.parseDouble(raw);
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public boolean getIncludePriceInShare() {
        return prefs.getBoolean(KEY_INCLUDE_PRICE, true);
    }

    public void setIncludePriceInShare(boolean includePrice) {
        prefs.edit().putBoolean(KEY_INCLUDE_PRICE, includePrice).apply();
    }

    public void saveOrderItems(List<OrderCalculator.OrderItem> items) {
        JSONArray array = new JSONArray();
        if (items != null) {
            for (OrderCalculator.OrderItem item : items) {
                JSONObject obj = new JSONObject();
                try {
                    obj.put("size", item.size);
                    obj.put("units", item.units);
                    obj.put("pricePerRm", item.pricePerRm);
                    obj.put("hasPrice", item.hasPrice);
                    obj.put("isCustom", item.isCustom);
                    obj.put("customSizeLabel", item.customSizeLabel != null ? item.customSizeLabel : "");
                    obj.put("customRm", item.customRm);
                    array.put(obj);
                } catch (JSONException ignored) {
                }
            }
        }
        prefs.edit().putString(KEY_ORDER_ITEMS, array.toString()).apply();
    }

    public List<OrderCalculator.OrderItem> loadOrderItems() {
        List<OrderCalculator.OrderItem> items = new ArrayList<OrderCalculator.OrderItem>();
        String raw = prefs.getString(KEY_ORDER_ITEMS, null);
        if (raw == null || raw.trim().isEmpty()) {
            return items;
        }
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                boolean isCustom = obj.optBoolean("isCustom", false);
                int units = obj.optInt("units", 0);
                double pricePerRm = obj.optDouble("pricePerRm", 0.0);
                boolean hasPrice = obj.optBoolean("hasPrice", pricePerRm > 0);
                if (isCustom) {
                    String customLabel = obj.optString("customSizeLabel", "");
                    double customRm = obj.optDouble("customRm", 0.0);
                    items.add(new OrderCalculator.OrderItem(customLabel, units, customRm, pricePerRm, hasPrice));
                } else {
                    double size = obj.optDouble("size", OrderCalculator.AVAILABLE_SIZES[0]);
                    items.add(new OrderCalculator.OrderItem(size, units, pricePerRm, hasPrice));
                }
            }
        } catch (JSONException ignored) {
        }
        return items;
    }

    public void clearOrderItems() {
        prefs.edit().remove(KEY_ORDER_ITEMS).apply();
    }

    public String getBillToParty() {
        return prefs.getString(KEY_BILL_TO, DEFAULT_BILL_TO_PARTY);
    }

    public void setBillToParty(String value) {
        prefs.edit().putString(KEY_BILL_TO, value != null ? value : "").apply();
    }

    public String getShipToParty() {
        return prefs.getString(KEY_SHIP_TO, "");
    }

    public void setShipToParty(String value) {
        prefs.edit().putString(KEY_SHIP_TO, value != null ? value : "").apply();
    }

    public String getDeliveryAddress() {
        return prefs.getString(KEY_DELIVERY_ADDRESS, "");
    }

    public void setDeliveryAddress(String value) {
        prefs.edit().putString(KEY_DELIVERY_ADDRESS, value != null ? value : "").apply();
    }

    public String getGstn() {
        return prefs.getString(KEY_GSTN, "");
    }

    public void setGstn(String value) {
        prefs.edit().putString(KEY_GSTN, value != null ? value : "").apply();
    }

    public String getBrand() {
        return prefs.getString(KEY_BRAND, "");
    }

    public void setBrand(String value) {
        prefs.edit().putString(KEY_BRAND, value != null ? value : "").apply();
    }

    public OrderCalculator.PartyDetails loadPartyDetails() {
        return new OrderCalculator.PartyDetails(
                getBillToParty(),
                getShipToParty(),
                getDeliveryAddress(),
                getGstn(),
                getBrand()
        );
    }

    public int getThemeMode(int defaultMode) {
        return prefs.getInt(KEY_THEME_MODE, defaultMode);
    }

    public void setThemeMode(int mode) {
        prefs.edit().putInt(KEY_THEME_MODE, mode).apply();
    }
}
