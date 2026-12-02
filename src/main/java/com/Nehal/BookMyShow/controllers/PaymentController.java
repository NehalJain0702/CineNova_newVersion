package com.Nehal.BookMyShow.controllers;

import com.Nehal.BookMyShow.Services.BookingService;
import com.Nehal.BookMyShow.models.*;
import com.Nehal.BookMyShow.repositories.*;
import com.razorpay.*;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import java.util.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final BookingRepository bookings;
    private final BookingService service;
    @Value("${razorpay.key.id}")
    private String keyId;
    @Value("${razorpay.key.secret}")
    private String secret;

    public PaymentController(BookingRepository bookings, BookingService service) {
        this.bookings = bookings;
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<?> initiate(@RequestBody Map<String, Object> req) throws Exception {
        if (req.get("bookingId") == null)
            return ResponseEntity.badRequest().body(Map.of("message", "bookingId required"));
        Long id = Long.valueOf(req.get("bookingId").toString());
        Booking b = bookings.findById(id).orElse(null);
        if (b == null) return ResponseEntity.notFound().build();
        if (b.getBookingStatus() != BookingStatus.PENDING)
            return ResponseEntity.badRequest().body(Map.of("message", "Booking is not pending"));
        int paise = (int) Math.round(b.getAmount() * 100);
        if (paise <= 0) return ResponseEntity.badRequest().body(Map.of("message", "Invalid booking amount"));
        JSONObject options = new JSONObject();
        options.put("amount", paise);
        options.put("currency", "INR");
        options.put("receipt", "booking_" + id);
        Order order = new RazorpayClient(keyId, secret).orders.create(options);
        String orderId = order.get("id");
        b.setRazorpayOrderId(orderId);
        bookings.save(b);
        return ResponseEntity.ok(Map.of("orderId", orderId, "amount", paise, "keyId", keyId, "status", "INITIATED"));
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verify(@RequestBody Map<String, Object> req) throws Exception {
        if (!req.containsKey("bookingId") || !req.containsKey("razorpay_payment_id") || !req.containsKey("razorpay_order_id") || !req.containsKey("razorpay_signature"))
            return ResponseEntity.badRequest().body(Map.of("message", "Missing verification fields"));
        Long id = Long.valueOf(req.get("bookingId").toString());
        String payment = req.get("razorpay_payment_id").toString(), order = req.get("razorpay_order_id").toString(), signature = req.get("razorpay_signature").toString();
        Booking b = bookings.findById(id).orElse(null);
        if (b == null) return ResponseEntity.notFound().build();
        if (!order.equals(b.getRazorpayOrderId()))
            return ResponseEntity.status(400).body(Map.of("message", "Order does not belong to booking"));
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] expected = mac.doFinal((order + "|" + payment).getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte x : expected) hex.append(String.format("%02x", x & 0xff));
        if (!MessageDigest.isEqual(hex.toString().getBytes(StandardCharsets.US_ASCII), signature.getBytes(StandardCharsets.US_ASCII)))
            return ResponseEntity.status(400).body(Map.of("message", "Invalid Razorpay signature"));
        // Confirm captured payment details with Razorpay before updating booking.
        com.razorpay.Payment remote = new RazorpayClient(keyId, secret).payments.fetch(payment);
        if (!order.equals(remote.get("order_id")) || !"captured".equals(remote.get("status")) || ((Number) remote.get("amount")).intValue() != (int) Math.round(b.getAmount() * 100))
            return ResponseEntity.status(400).body(Map.of("message", "Payment not captured or amount mismatch"));
        if (b.getBookingStatus() == BookingStatus.CONFIRMED && payment.equals(b.getVerifiedPaymentId()))
            return ResponseEntity.ok(Map.of("status", "SUCCESS", "paymentStatus", "COMPLETED"));
        if (b.getBookingStatus() != BookingStatus.PENDING)
            return ResponseEntity.status(409).body(Map.of("message", "Booking is no longer pending; contact support for refund"));
        b.setVerifiedPaymentId(payment);
        bookings.save(b);
        try {
            service.confirmBooking(id);
        } catch (RuntimeException e) {
            return ResponseEntity.status(409).body(Map.of("message", "Payment captured but seat hold expired. Contact support for refund."));
        }
        return ResponseEntity.ok(Map.of("status", "SUCCESS", "paymentStatus", "COMPLETED"));
    }

    @GetMapping("/status/{bookingId}")
    public ResponseEntity<?> status(@PathVariable Long bookingId) {
        return bookings.findById(bookingId).map(b -> ResponseEntity.ok(Map.of("bookingId", b.getId(), "status", b.getBookingStatus().name()))).orElseGet(() -> ResponseEntity.notFound().build());
    }
}
