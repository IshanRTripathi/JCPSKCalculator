package com.ishanrtripathi.jcpskcalculator;

import java.util.List;
import java.util.Locale;

public class OrderCalculator {

    public static final double MT_DIVISOR = 80.6;

    public static final double[] AVAILABLE_SIZES = new double[]{
            3.60, 3.00, 2.75, 2.50, 2.25, 2.00, 1.75, 1.50, 1.25, 1.00
    };

    public static class OrderItem {
        public double size;
        public int units;
        public double pricePerRm;
        public boolean hasPrice;
        public boolean isCustom;
        public String customSizeLabel;
        public double customRm;

        public OrderItem(double size, int units, double pricePerRm, boolean hasPrice) {
            this.size = size;
            this.units = units;
            this.pricePerRm = pricePerRm;
            this.hasPrice = hasPrice;
            this.isCustom = false;
            this.customSizeLabel = "";
            this.customRm = 0.0;
        }

        public OrderItem(String customSizeLabel, int units, double customRm, double pricePerRm, boolean hasPrice) {
            this.size = 0.0;
            this.units = units;
            this.pricePerRm = pricePerRm;
            this.hasPrice = hasPrice;
            this.isCustom = true;
            this.customSizeLabel = customSizeLabel != null ? customSizeLabel.trim() : "";
            this.customRm = Math.max(0.0, customRm);
        }

        public String getSizeDisplay() {
            if (isCustom) {
                return customSizeLabel != null ? customSizeLabel.trim() : "";
            }
            return formatSize(size);
        }

        public double getRm() {
            if (isCustom) {
                return customRm > 0 ? customRm : 0.0;
            }
            return calculateRm(size, units);
        }

        public double getAmount() {
            if (!hasPrice || pricePerRm <= 0) {
                return 0.0;
            }
            return calculateRowAmount(getRm(), pricePerRm);
        }
    }

    public static class OrderSummary {
        public final int totalUnits;
        public final double totalRm;
        public final double totalMt;
        public final double totalBill;

        public OrderSummary(int totalUnits, double totalRm, double totalMt, double totalBill) {
            this.totalUnits = totalUnits;
            this.totalRm = totalRm;
            this.totalMt = totalMt;
            this.totalBill = totalBill;
        }
    }

    public static double calculateRm(double size, int units) {
        if (units <= 0 || size <= 0) {
            return 0.0;
        }
        return size * units;
    }

    public static double calculateMt(double totalRm) {
        if (totalRm <= 0) {
            return 0.0;
        }
        return totalRm / MT_DIVISOR;
    }

    public static double calculateRowAmount(double rm, double pricePerRm) {
        if (rm <= 0 || pricePerRm <= 0) {
            return 0.0;
        }
        return rm * pricePerRm;
    }

    public static OrderSummary summarize(List<OrderItem> items) {
        int totalUnits = 0;
        double totalRm = 0.0;
        double totalBill = 0.0;
        if (items != null) {
            for (OrderItem item : items) {
                if (item.units > 0 || (item.isCustom && item.getRm() > 0)) {
                    double rm = item.getRm();
                    totalUnits += item.units;
                    totalRm += rm;
                    totalBill += item.getAmount();
                }
            }
        }
        double totalMt = calculateMt(totalRm);
        return new OrderSummary(totalUnits, totalRm, totalMt, totalBill);
    }

    public static String formatSize(double size) {
        return String.format(Locale.US, "%.2f", size);
    }

    public static String formatRm(double rm) {
        return String.format(Locale.US, "%.2f", rm);
    }

    public static String formatMt(double mt) {
        return String.format(Locale.US, "%.3f", mt);
    }

    public static String formatCurrency(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }

    public static class PartyDetails {
        public String billToParty;
        public String shipToParty;
        public String deliveryAddress;
        public String gstn;
        public String brand;

        public PartyDetails(String billToParty, String shipToParty, String deliveryAddress, String gstn) {
            this(billToParty, shipToParty, deliveryAddress, gstn, "");
        }

        public PartyDetails(String billToParty, String shipToParty, String deliveryAddress, String gstn, String brand) {
            this.billToParty = billToParty != null ? billToParty.trim() : "";
            this.shipToParty = shipToParty != null ? shipToParty.trim() : "";
            this.deliveryAddress = deliveryAddress != null ? deliveryAddress.trim() : "";
            this.gstn = gstn != null ? gstn.trim() : "";
            this.brand = brand != null ? brand.trim() : "";
        }
    }

    public static String formatWhatsAppOrder(List<OrderItem> items, boolean includePrice) {
        return formatWhatsAppOrder(items, includePrice, null);
    }

    public static String formatWhatsAppOrder(List<OrderItem> items, boolean includePrice, PartyDetails party) {
        OrderSummary summary = summarize(items);
        StringBuilder sb = new StringBuilder();
        sb.append("*** ORDER ***\n\n");

        if (party != null) {
            String billTo = party.billToParty.isEmpty() ? "" : "*" + party.billToParty + "*";
            sb.append("Bill to party: ").append(billTo).append("\n");
            sb.append("Ship to party: ").append(party.shipToParty).append("\n");
            sb.append("Delivery address: ").append(party.deliveryAddress).append("\n");
            if (!party.gstn.isEmpty()) {
                sb.append("GSTN: ").append(party.gstn).append("\n");
            }
            if (!party.brand.isEmpty()) {
                sb.append("Brand: ").append(party.brand).append("\n");
            }
            sb.append("\n");
        }

        if (includePrice) {
            sb.append("*Size*\t\t*Units*\t\t*RM*\t\t*Price*\n");
        } else {
            sb.append("*Size*\t\t\t\t*Units*\t\t\t\t*RM*\n");
        }
        sb.append("__________________________________\n");

        if (items != null) {
            for (OrderItem item : items) {
                if (item.units > 0 || (item.isCustom && item.getRm() > 0)) {
                    if (includePrice) {
                        sb.append(item.getSizeDisplay())
                                .append("\t\t")
                                .append(item.units)
                                .append("\t\t")
                                .append(formatRm(item.getRm()))
                                .append("\t\t")
                                .append(formatCurrency(item.pricePerRm))
                                .append("\n");
                    } else {
                        sb.append(item.getSizeDisplay())
                                .append("\t\t\t\t\t")
                                .append(item.units)
                                .append("\t\t\t\t\t")
                                .append(formatRm(item.getRm()))
                                .append("\n");
                    }
                    sb.append("__________________________________\n");
                }
            }
        }

        sb.append("*Total Units* : ").append(summary.totalUnits)
                .append("\n*Total Running Metres* : ").append(formatRm(summary.totalRm))
                .append("\n*MT* : ").append(formatMt(summary.totalMt));

        if (includePrice) {
            sb.append("\n*Total Bill* : ₹").append(formatCurrency(summary.totalBill));
        }

        return sb.toString();
    }
}
