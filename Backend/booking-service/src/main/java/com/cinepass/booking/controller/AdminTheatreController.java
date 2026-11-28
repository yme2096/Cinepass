package com.cinepass.booking.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.cinepass.booking.entity.MovieScreen;
import com.cinepass.booking.entity.Theatre;
import com.cinepass.booking.repository.MovieScreenRepository;
import com.cinepass.booking.repository.MovieShowRepository;
import com.cinepass.booking.repository.TheatreRepository;

@RestController
@RequestMapping("/api/admin")
public class AdminTheatreController {
    private final TheatreRepository theatreRepository;
    private final MovieScreenRepository screenRepository;
    private final MovieShowRepository showRepository;

    public AdminTheatreController(TheatreRepository theatreRepository,
            MovieScreenRepository screenRepository, MovieShowRepository showRepository) {
        this.theatreRepository = theatreRepository;
        this.screenRepository = screenRepository;
        this.showRepository = showRepository;
    }

    @GetMapping("/theatres")
    public List<Theatre> theatres() {
        return theatreRepository.findAll();
    }

    @PostMapping("/theatres")
    public Theatre addTheatre(@RequestBody TheatreRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Theatre name is required");
        }
        return theatreRepository.save(new Theatre(request.name(), request.city(), request.address()));
    }

    @PutMapping("/theatres/{id}")
    public Theatre updateTheatre(@PathVariable Long id, @RequestBody TheatreRequest request) {
        Theatre theatre = theatreRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Theatre not found"));
        theatre.setName(request.name());
        theatre.setCity(request.city());
        theatre.setAddress(request.address());
        return theatreRepository.save(theatre);
    }

    @DeleteMapping("/theatres/{id}")
    @Transactional
    public String deleteTheatre(@PathVariable Long id) {
        Theatre theatre = theatreRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Theatre not found"));
        if (!screenRepository.findByTheatreId(id).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Delete the theatre's screens and scheduled shows before deleting this theatre");
        }
        theatreRepository.delete(theatre);
        return "Theatre deleted successfully";
    }

    @GetMapping("/screens")
    public List<MovieScreen> screens() {
        return screenRepository.findAll();
    }

    @PostMapping("/screens")
    public MovieScreen addScreen(@RequestBody ScreenRequest request) {
        if (request.name() == null || request.name().isBlank() ||
                request.totalSeats() == null || request.totalSeats() < 1 ||
                request.theatreId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Screen name, seat count and theatre are required");
        }
        Theatre theatre = theatreRepository.findById(request.theatreId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Theatre not found"));
        return screenRepository.save(new MovieScreen(request.name(), request.totalSeats(), theatre));
    }

    @PutMapping("/screens/{id}")
    public MovieScreen updateScreen(@PathVariable Long id, @RequestBody ScreenRequest request) {
        MovieScreen screen = screenRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Screen not found"));
        Theatre theatre = theatreRepository.findById(request.theatreId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Theatre not found"));
        screen.setName(request.name());
        screen.setTotalSeats(request.totalSeats());
        screen.setTheatre(theatre);
        return screenRepository.save(screen);
    }

    @DeleteMapping("/screens/{id}")
    public String deleteScreen(@PathVariable Long id) {
        MovieScreen screen = screenRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Screen not found"));
        if (showRepository.existsByScreen_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Delete or move all shows scheduled on this screen before deleting it");
        }
        screenRepository.delete(screen);
        return "Screen deleted successfully";
    }

    public record TheatreRequest(String name, String city, String address) {}
    public record ScreenRequest(String name, Integer totalSeats, Long theatreId) {}
}
