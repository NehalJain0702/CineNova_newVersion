package com.Nehal.BookMyShow.controllers;

import com.Nehal.BookMyShow.models.*;
import com.Nehal.BookMyShow.repositories.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.*;

@RestController
public class SeatController {
    private final ShowRepository shows;
    private final ShowSeatRepository seats;

    public SeatController(ShowRepository shows, ShowSeatRepository seats) {
        this.shows = shows;
        this.seats = seats;
    }

    @GetMapping("/api/shows/{showId}/seats")
    public List<Map<String, Object>> getSeats(@PathVariable Long showId) {
        Shows show = shows.findById(showId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Show not found"));
        return seats.findByShow_Id(show.getId()).stream().map(ss -> {
            String number = ss.getSeat().getSeatNumber();
            String row = number.replaceAll("[0-9]+$", "");
            String digits = number.substring(row.length());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ss.getId());
            m.put("row", row);
            m.put("seatNumber", digits.isEmpty() ? number : Integer.parseInt(digits));
            boolean expired = ss.getStatus() == ShowSeatStatus.BLOCKED && ss.getBlockedAt() != null && ss.getBlockedAt().toInstant().plusSeconds(300).isBefore(Instant.now());
            m.put("status", expired ? "AVAILABLE" : ss.getStatus().name());
            m.put("seatType", ss.getSeat().getSeatType().name());
            m.put("price", ss.getPrice());
            return m;
        }).toList();
    }
}
