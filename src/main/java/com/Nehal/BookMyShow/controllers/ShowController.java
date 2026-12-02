package com.Nehal.BookMyShow.controllers;

import com.Nehal.BookMyShow.models.*;
import com.Nehal.BookMyShow.repositories.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/shows")
public class ShowController {
    private final ShowRepository shows;
    private final ShowSeatRepository seats;

    public ShowController(ShowRepository shows, ShowSeatRepository seats) {
        this.shows = shows;
        this.seats = seats;
    }

    private Map<String, Object> dto(Shows s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("showTime", s.getStartTime().format(DateTimeFormatter.ofPattern("hh:mm a")));
        m.put("showDate", s.getStartTime().toLocalDate().toString());
        m.put("format", "2D");
        m.put("price", seats.findByShow_Id(s.getId()).stream().mapToDouble(ShowSeat::getPrice).min().orElse(0));
        return m;
    }

    @GetMapping
    public List<Map<String, Object>> getShows(@RequestParam Long movieId, @RequestParam Long theatreId) {
        return shows.findForMovieAndTheatre(movieId, theatreId).stream().map(this::dto).toList();
    }

    @GetMapping("/{showId}")
    public Map<String, Object> getShowById(@PathVariable Long showId) {
        return dto(shows.findById(showId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Show not found")));
    }
}
