package com.Nehal.BookMyShow.controllers;

import com.Nehal.BookMyShow.models.*;
import com.Nehal.BookMyShow.repositories.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final MovieRepository movies;
    private final TheatreRepository theatres;
    private final ScreenRepository screens;
    private final SeatRepository seats;
    private final ShowRepository shows;
    private final ShowSeatRepository showSeats;

    public AdminController(MovieRepository movies, TheatreRepository theatres, ScreenRepository screens, SeatRepository seats, ShowRepository shows, ShowSeatRepository showSeats) {
        this.movies = movies;
        this.theatres = theatres;
        this.screens = screens;
        this.seats = seats;
        this.shows = shows;
        this.showSeats = showSeats;
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    public record MovieInput(String title, String genre, String description, String posterURL, String status,
                             Integer duration, Double rating) {
    }

    public record TheatreInput(String name, String address) {
    }

    public record ScreenInput(Integer theatreId, String name) {
    }

    public record SeatInput(Integer screenId, String seatNumber, SeatType seatType, Double price) {
    }

    public record ShowInput(Integer movieId, Integer screenId, LocalDateTime startTime, LocalDateTime endTime) {
    }

    @GetMapping("/catalog")
    @Transactional(readOnly = true)
    public Map<String, Object> catalog() {
        List<Map<String, Object>> t = theatres.findAll().stream().map(x -> Map.<String, Object>of("id", x.getId(), "name", x.getName(), "address", x.getAddress())).toList();
        List<Map<String, Object>> sc = screens.findAll().stream().map(x -> Map.<String, Object>of("id", x.getId(), "name", x.getName(), "theatreId", x.getTheatre().getId())).toList();
        List<Map<String, Object>> sh = shows.findAll().stream().map(x -> Map.<String, Object>of("id", x.getId(), "movieId", x.getMovie().getId(), "screenId", x.getScreen().getId(), "startTime", x.getStartTime().toString())).toList();
        return Map.of("movies", movies.findAll().stream().map(x -> Map.of("id", x.getId(), "title", x.getTitle())).toList(), "theatres", t, "screens", sc, "shows", sh);
    }

    @PostMapping("/movies")
    public Map<String, Object> movie(@RequestBody MovieInput d) {
        if (d.title() == null || d.title().isBlank()) throw bad("Movie title required");
        Movie m = new Movie();
        m.setTitle(d.title().trim());
        m.setGenre(d.genre());
        m.setDescription(d.description());
        m.setPosterURL(d.posterURL());
        m.setStatus(d.status() == null ? "Now Showing" : d.status());
        m.setDuration(d.duration() == null ? 0 : d.duration());
        m.setRating(d.rating() == null ? 0 : d.rating());
        m = movies.save(m);
        return Map.of("id", m.getId(), "title", m.getTitle());
    }

    @PostMapping("/theatres")
    public Map<String, Object> theatre(@RequestBody TheatreInput d) {
        if (d.name() == null || d.name().isBlank() || d.address() == null || d.address().isBlank())
            throw bad("Name and address required");
        Theatre t = new Theatre();
        t.setName(d.name().trim());
        t.setAddress(d.address().trim());
        t = theatres.save(t);
        return Map.of("id", t.getId(), "name", t.getName());
    }

    @PostMapping("/screens")
    public Map<String, Object> screen(@RequestBody ScreenInput d) {
        Theatre t = theatres.findById(Objects.requireNonNull(d.theatreId())).orElseThrow(() -> bad("Theatre not found"));
        if (d.name() == null || d.name().isBlank()) throw bad("Screen name required");
        Screen s = new Screen();
        s.setName(d.name().trim());
        s.setTheatre(t);
        s.setTotalSeats(0);
        s = screens.save(s);
        return Map.of("id", s.getId(), "name", s.getName());
    }

    @PostMapping("/seats")
    @Transactional
    public Map<String, Object> seat(@RequestBody SeatInput d) {
        Screen sc = screens.findById(Objects.requireNonNull(d.screenId())).orElseThrow(() -> bad("Screen not found"));
        if (d.seatNumber() == null || !d.seatNumber().matches("[A-Za-z]+[1-9][0-9]*") || d.seatType() == null || d.price() == null || d.price() < 0)
            throw bad("Invalid seat number/type/price");
        if (seats.findByScreen_Id(sc.getId()).stream().anyMatch(x -> x.getSeatNumber().equalsIgnoreCase(d.seatNumber())))
            throw bad("Seat already exists on screen");
        Seat s = new Seat();
        s.setScreen(sc);
        s.setSeatNumber(d.seatNumber().toUpperCase());
        s.setSeatType(d.seatType());
        s.setPrice(d.price());
        s = seats.save(s);
        sc.setTotalSeats(seats.findByScreen_Id(sc.getId()).size());
        screens.save(sc);
        return Map.of("id", s.getId(), "seatNumber", s.getSeatNumber());
    }

    @PostMapping("/shows")
    @Transactional
    public Map<String, Object> show(@RequestBody ShowInput d) {
        Movie m = movies.findById(Objects.requireNonNull(d.movieId())).orElseThrow(() -> bad("Movie not found"));
        Screen sc = screens.findById(Objects.requireNonNull(d.screenId())).orElseThrow(() -> bad("Screen not found"));
        if (d.startTime() == null || d.endTime() == null || !d.endTime().isAfter(d.startTime()))
            throw bad("End time must be after start time");
        if (!d.startTime().isAfter(LocalDateTime.now())) throw bad("Show must start in the future");
        if (shows.findAll().stream().anyMatch(s -> s.getScreen().getId().equals(sc.getId()) && s.getStartTime().isBefore(d.endTime()) && s.getEndTime().isAfter(d.startTime())))
            throw bad("Overlapping show on this screen");
        List<Seat> physical = seats.findByScreen_Id(sc.getId());
        if (physical.isEmpty()) throw bad("Add seats to the screen first");
        Shows sh = new Shows();
        sh.setMovie(m);
        sh.setScreen(sc);
        sh.setStartTime(d.startTime());
        sh.setEndTime(d.endTime());
        sh = shows.save(sh);
        for (Seat seat : physical) {
            ShowSeat ss = new ShowSeat();
            ss.setShow(sh);
            ss.setSeat(seat);
            ss.setStatus(ShowSeatStatus.AVAILABLE);
            ss.setPrice(seat.getPrice());
            showSeats.save(ss);
        }
        return Map.of("id", sh.getId(), "createdSeats", physical.size());
    }
}
