package com.Nehal.BookMyShow.controllers;

import com.Nehal.BookMyShow.repositories.*;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/theatres")
public class TheatreController {
    private final TheatreRepository theatres;
    private final ShowRepository shows;

    public TheatreController(TheatreRepository theatres, ShowRepository shows) {
        this.theatres = theatres;
        this.shows = shows;
    }

    @GetMapping
    public List<Map<String, Object>> getTheatres(@RequestParam(required = false) Long movieId) {
        Set<Integer> ids = movieId == null ? null : new HashSet<>(shows.theatreIdsForMovie(movieId));
        return theatres.findAll().stream().filter(t -> ids == null || ids.contains(t.getId())).map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("name", t.getName());
            m.put("location", t.getAddress());
            return m;
        }).toList();
    }
}
