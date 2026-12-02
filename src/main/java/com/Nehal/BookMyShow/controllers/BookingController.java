package com.Nehal.BookMyShow.controllers;

import com.Nehal.BookMyShow.Services.*;
import com.Nehal.BookMyShow.models.*;
import com.Nehal.BookMyShow.repositories.*;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService service;
    private final BookingRepository bookings;

    public BookingController(BookingService service, BookingRepository bookings) {
        this.service = service;
        this.bookings = bookings;
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody Map<String, Object> request) {
        try {
            Long showId = Long.valueOf(request.get("showId").toString());
            Integer userId = Integer.valueOf(request.get("userId").toString());
            List<?> raw = (List<?>) request.get("seats");
            if (raw == null) throw new IllegalArgumentException("Seats required");
            List<Long> ids = raw.stream().map(v -> Long.valueOf(v.toString())).toList();
            Booking b = service.baseTickets(ids, showId, userId);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", b.getId(), "status", "PENDING", "amount", b.getAmount()));
        } catch (SeatUnavailableException e) {
            return ResponseEntity.status(409).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @Transactional(readOnly = true)
    @GetMapping("/{bookingId}")
    public ResponseEntity<?> get(@PathVariable Long bookingId) {
        Optional<Booking> found = bookings.findById(bookingId);
        if (found.isEmpty()) return ResponseEntity.notFound().build();
        Booking b = found.get();
        Shows show = b.getShow();
        Screen screen = show.getScreen();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("status", b.getBookingStatus().name());
        m.put("movie", Map.of("title", show.getMovie().getTitle()));
        m.put("theatre", Map.of("name", screen.getTheatre().getName()));
        m.put("show", Map.of("showTime", show.getStartTime().format(DateTimeFormatter.ofPattern("hh:mm a")), "showDate", show.getStartTime().toLocalDate().toString()));
        m.put("seats", b.getShowSeats().stream().map(ss -> {
            String number = ss.getSeat().getSeatNumber();
            String row = number.replaceAll("[0-9]+$", "");
            String digits = number.substring(row.length());
            return Map.of("row", row, "seatNumber", digits.isEmpty() ? number : digits);
        }).toList());
        m.put("totalAmount", b.getAmount());
        m.put("convenienceFee", 0);
        return ResponseEntity.ok(m);
    }

    // Never expose an unauthenticated confirm endpoint: payment verification confirms server-side.
    @PutMapping("/{bookingId}/confirm")
    public ResponseEntity<?> confirm(@PathVariable Long bookingId) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Confirmation occurs after verified Razorpay payment"));
    }
}
