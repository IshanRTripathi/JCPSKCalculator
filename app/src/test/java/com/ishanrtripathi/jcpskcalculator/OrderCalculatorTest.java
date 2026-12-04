package com.ishanrtripathi.jcpskcalculator;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OrderCalculatorTest {

    @Test
    public void calculateRmAndMtUses80Point6Divisor() {
        double rm = OrderCalculator.calculateRm(3.60, 10);
        assertEquals(36.00, rm, 0.0001);

        double mt = OrderCalculator.calculateMt(80.6);
        assertEquals(1.000, mt, 0.0001);

        double mt2 = OrderCalculator.calculateMt(36.0);
        assertEquals(36.0 / 80.6, mt2, 0.0001);
        assertEquals("0.447", OrderCalculator.formatMt(mt2));
    }

    @Test
    public void summarizeComputesTotalUnitsRmMtAndBillPerRm() {
        List<OrderCalculator.OrderItem> items = new ArrayList<OrderCalculator.OrderItem>();
        items.add(new OrderCalculator.OrderItem(3.60, 10, 100.0, true)); // RM 36.00, Bill 3600.00
        items.add(new OrderCalculator.OrderItem(2.50, 4, 120.5, true));  // RM 10.00, Bill 1205.00

        OrderCalculator.OrderSummary summary = OrderCalculator.summarize(items);
        assertEquals(14, summary.totalUnits);
        assertEquals(46.00, summary.totalRm, 0.0001);
        assertEquals(46.00 / 80.6, summary.totalMt, 0.0001);
        assertEquals(4805.00, summary.totalBill, 0.0001);
    }

    @Test
    public void formatWhatsAppOrderWithoutPriceMatchesExactFormat() {
        List<OrderCalculator.OrderItem> items = new ArrayList<OrderCalculator.OrderItem>();
        items.add(new OrderCalculator.OrderItem(3.60, 10, 100.0, true));

        String msg = OrderCalculator.formatWhatsAppOrder(items, false);
        assertTrue(msg.startsWith("*** ORDER ***\n\n"));
        assertTrue(msg.contains("*Size*\t\t\t\t*Units*\t\t\t\t*RM*\n"));
        assertTrue(msg.contains("*Total Units* : 10"));
        assertTrue(msg.contains("*Total Running Metres* : 36.00"));
        assertTrue(msg.contains("*MT* : 0.447"));
        assertFalse(msg.contains("*Total Bill*"));
        assertFalse(msg.contains("Running Metres*\n"));
    }

    @Test
    public void formatWhatsAppOrderWithPriceIncludesPriceAndTotalBill() {
        List<OrderCalculator.OrderItem> items = new ArrayList<OrderCalculator.OrderItem>();
        items.add(new OrderCalculator.OrderItem(3.60, 10, 100.0, true));

        String msg = OrderCalculator.formatWhatsAppOrder(items, true);
        assertTrue(msg.startsWith("*** ORDER ***\n\n"));
        assertTrue(msg.contains("*Size*\t\t*Units*\t\t*RM*\t\t*Price*\n"));
        assertTrue(msg.contains("3.60\t\t10\t\t36.00\t\t100.00\n"));
        assertFalse(msg.contains("*Amount*"));
        assertTrue(msg.contains("*Total Units* : 10"));
        assertTrue(msg.contains("*Total Running Metres* : 36.00"));
        assertTrue(msg.contains("*MT* : 0.447"));
        assertTrue(msg.contains("*Total Bill* : ₹3600.00"));
    }

    @Test
    public void formatWhatsAppOrderIncludesBoldBillToPartyAndDeliveryFields() {
        List<OrderCalculator.OrderItem> items = new ArrayList<OrderCalculator.OrderItem>();
        items.add(new OrderCalculator.OrderItem(3.60, 10, 100.0, true));
        OrderCalculator.PartyDetails party = new OrderCalculator.PartyDetails(
                "SS ASSOCIATES",
                "ABC Traders",
                "Gorakhpur, UP",
                "09ABCDE1234F1Z5",
                "Jaypee"
        );

        String msg = OrderCalculator.formatWhatsAppOrder(items, true, party);
        assertTrue(msg.contains("Bill to party: *SS ASSOCIATES*\n"));
        assertTrue(msg.contains("Ship to party: ABC Traders\n"));
        assertTrue(msg.contains("Delivery address: Gorakhpur, UP\n"));
        assertTrue(msg.contains("GSTN: 09ABCDE1234F1Z5\n"));
        assertTrue(msg.contains("Brand: Jaypee\n"));

        OrderCalculator.PartyDetails partyNoGstn = new OrderCalculator.PartyDetails(
                "SS ASSOCIATES",
                "ABC Traders",
                "Gorakhpur, UP",
                "   ",
                ""
        );
        String msgNoGstn = OrderCalculator.formatWhatsAppOrder(items, true, partyNoGstn);
        assertFalse(msgNoGstn.contains("GSTN:"));
        assertFalse(msgNoGstn.contains("Brand:"));
    }

    @Test
    public void customTextSizeWithEditableRmCalculatesAndFormatsProperly() {
        List<OrderCalculator.OrderItem> items = new ArrayList<OrderCalculator.OrderItem>();
        items.add(new OrderCalculator.OrderItem("Ridge", 5, 12.50, 80.0, true));

        OrderCalculator.OrderSummary summary = OrderCalculator.summarize(items);
        assertEquals(5, summary.totalUnits);
        assertEquals(12.50, summary.totalRm, 0.0001);
        assertEquals(1000.00, summary.totalBill, 0.0001);

        String msg = OrderCalculator.formatWhatsAppOrder(items, true);
        assertTrue(msg.contains("Ridge\t\t5\t\t12.50\t\t80.00\n"));
        assertTrue(msg.contains("*Total Bill* : ₹1000.00"));
    }
}
