package com.cinepass.movie.controller;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.cinepass.movie.entity.Movie;
import com.cinepass.movie.repository.MovieRepository;

@RestController
@RequestMapping("/api/movies")
public class MovieController {
    private static final long MAX_POSTER_BYTES = 5L * 1024 * 1024;
    private final MovieRepository movieRepository;

    public MovieController(MovieRepository movieRepository) {
        this.movieRepository = movieRepository;
    }

    @GetMapping
    public List<Movie> getAllMovies() {
        return movieRepository.findAll();
    }

    @GetMapping("/{id}")
    public Movie getMovieById(@PathVariable Long id) {
        return findMovie(id);
    }

    @GetMapping("/{id}/poster")
    public ResponseEntity<byte[]> getPoster(@PathVariable Long id) {
        Movie movie = findMovie(id);
        if (movie.getPosterData() == null || movie.getPosterData().length == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Poster not found");
        }
        MediaType type = MediaType.parseMediaType(movie.getPosterContentType());
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CACHE_CONTROL, "no-cache")
                .body(movie.getPosterData());
    }

    // Existing JSON API remains available for clients that do not upload a poster.
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Movie addMovie(@RequestBody Movie movie) {
        validate(movie);
        movie.setId(null);
        return movieRepository.save(movie);
    }

    // Multipart API used by the admin form.
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Movie addMovieWithPoster(
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) Integer duration,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) MultipartFile poster) {
        Movie movie = new Movie(title, description, language, duration, genre);
        validate(movie);
        applyPoster(movie, poster);
        return movieRepository.save(movie);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Movie updateMovie(@PathVariable Long id, @RequestBody Movie request) {
        validate(request);
        Movie movie = findMovie(id);
        copyMovieFields(request, movie);
        return movieRepository.save(movie);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Movie updateMovieWithPoster(
            @PathVariable Long id,
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) Integer duration,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) MultipartFile poster) {
        Movie movie = findMovie(id);
        Movie request = new Movie(title, description, language, duration, genre);
        validate(request);
        copyMovieFields(request, movie);
        // A missing/empty poster means preserve the existing bytes and content type.
        if (poster != null && !poster.isEmpty()) applyPoster(movie, poster);
        return movieRepository.save(movie);
    }

    @DeleteMapping("/{id}")
    public String deleteMovie(@PathVariable Long id) {
        Movie movie = findMovie(id);
        movieRepository.delete(movie); // poster bytes are part of this row and are deleted with it
        return "Movie deleted successfully";
    }

    private Movie findMovie(Long id) {
        return movieRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Movie not found"));
    }

    private void copyMovieFields(Movie source, Movie target) {
        target.setTitle(source.getTitle());
        target.setDescription(source.getDescription());
        target.setLanguage(source.getLanguage());
        target.setDuration(source.getDuration());
        target.setGenre(source.getGenre());
    }

    private void applyPoster(Movie movie, MultipartFile poster) {
        if (poster == null || poster.isEmpty()) return;
        if (poster.getSize() > MAX_POSTER_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Poster must be 5 MB or smaller");
        }
        String contentType = poster.getContentType();
        if (contentType == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported poster type");
        }
        contentType = contentType.toLowerCase(Locale.ROOT);
        if (!List.of("image/jpeg", "image/png", "image/webp").contains(contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only JPG, JPEG, PNG, and WEBP posters are allowed");
        }
        try {
            byte[] bytes = poster.getBytes();
            if (!matchesSignature(bytes, contentType)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uploaded file content does not match its image type");
            }
            movie.setPosterData(bytes);
            movie.setPosterContentType(contentType);
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to read poster file", ex);
        }
    }

    private boolean matchesSignature(byte[] b, String type) {
        if (b.length < 12) return false;
        if ("image/jpeg".equals(type))
            return (b[0] & 0xff) == 0xff && (b[1] & 0xff) == 0xd8 && (b[2] & 0xff) == 0xff;
        if ("image/png".equals(type))
            return (b[0] & 0xff) == 0x89 && b[1] == 0x50 && b[2] == 0x4e && b[3] == 0x47;
        if ("image/webp".equals(type))
            return b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                    && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
        return false;
    }

    private void validate(Movie movie) {
        if (movie.getTitle() == null || movie.getTitle().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Movie title is required");
        }
    }
}
