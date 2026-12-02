package com.Nehal.BookMyShow.controllers;

import com.Nehal.BookMyShow.models.Movie;
import com.Nehal.BookMyShow.models.Language;
import com.Nehal.BookMyShow.repositories.MovieRepository;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Movie Controller - REST endpoints for movie operations
 * 
 * Base URL: /api/movies
 * 
 * Endpoints:
 * - GET /api/movies          → Get all movies
 * - GET /api/movies/{id}     → Get movie by ID
 * - GET /api/movies/search   → Search movies
 */
@RestController
@RequestMapping("/api/movies")
public class MovieController {
    @Autowired
    private MovieRepository movieRepository;
    @Autowired
    private Cloudinary cloudinary;

    private Map<String, Object> toResponse(Movie movie) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", movie.getId());
        response.put("title", movie.getTitle());
        response.put("status", movie.getStatus());
        response.put("languages", movie.getLanguages() == null ? List.of() : new ArrayList<>(movie.getLanguages()));
        response.put("posterURL", movie.getPosterURL());
        response.put("duration", movie.getDuration());
        response.put("genre", movie.getGenre());
        response.put("description", movie.getDescription());
        response.put("actors", movie.getActors() == null ? List.of() : new ArrayList<>(movie.getActors()));
        response.put("rating", movie.getRating());
        return response;
    }

    /**
     * Get all movies
     *
     * @return List of all movies
     */
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> getMovies() {
        return ResponseEntity.ok(movieRepository.findAll().stream().map(this::toResponse).toList());
    }

    /**
     * Get a single movie by ID
     * <p>
     * ⚠️ CRITICAL: Frontend sends numeric ID in path param
     * Spring Boot converts it to int via @PathVariable
     *
     * @param id Movie ID (must be a valid integer)
     * @return Movie object if found
     * @throws ResponseStatusException 404 if movie not found
     */
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getMovieById(@PathVariable int id) {
        System.out.println("🔍 GET /api/movies/" + id);

        // ✅ Validate ID
        if (id <= 0) {
            System.err.println("❌ Invalid movie ID: " + id);
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Movie ID must be a positive integer, received: " + id
            );
        }

        // ✅ Find movie
        Movie movie = movieRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Movie not found"));

        // ✅ Return 404 if not found
        if (movie == null) {
            System.err.println("❌ Movie not found with ID: " + id);
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Movie with ID " + id + " not found"
            );
        }

        System.out.println("✅ Returning movie: " + movie.getTitle());
        return ResponseEntity.ok(toResponse(movie));
    }

    /**
     * Search movies by query
     *
     * @param q Search query (title, genre, etc.)
     * @return List of matching movies
     */
    @GetMapping("/search")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> searchMovies(@RequestParam String q) {
        System.out.println("🔍 Searching movies with query: " + q);

        if (q == null || q.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Search query cannot be empty"
            );
        }

        String searchTerm = q.toLowerCase().trim();
        List<Map<String, Object>> results = movieRepository.findAll()
                .stream()
                .filter(m ->
                        (m.getTitle() != null && m.getTitle().toLowerCase().contains(searchTerm)) ||
                                (m.getGenre() != null && m.getGenre().toLowerCase().contains(searchTerm)))
                .map(this::toResponse)
                .toList();

        System.out.println("✅ Found " + results.size() + " matching movies");
        return ResponseEntity.ok(results);
    }

    /**
     * Get upcoming movies
     *
     * @return List of upcoming movies
     */
    @GetMapping("/upcoming")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> getUpcomingMovies() {
        System.out.println("✅ GET /api/movies/upcoming");
        List<Map<String, Object>> upcomingMovies = movieRepository.findAll()
                .stream()
                .filter(m -> "Upcoming".equalsIgnoreCase(m.getStatus()))
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(upcomingMovies);
    }

}
