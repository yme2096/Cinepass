package com.cinepass.booking.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.cinepass.booking.dto.AdminShowRequest;
import com.cinepass.booking.entity.MovieScreen;
import com.cinepass.booking.entity.MovieShow;
import com.cinepass.booking.entity.ShowSeat;
import com.cinepass.booking.repository.BookingRepository;
import com.cinepass.booking.repository.MovieScreenRepository;
import com.cinepass.booking.repository.MovieShowRepository;
import com.cinepass.booking.repository.ShowSeatRepository;

@RestController
@RequestMapping("/api/admin/shows")
public class AdminShowController {
    private final MovieShowRepository showRepository;
    private final MovieScreenRepository screenRepository;
    private final ShowSeatRepository seatRepository;
    private final BookingRepository bookingRepository;

    public AdminShowController(MovieShowRepository showRepository,
            MovieScreenRepository screenRepository,
            ShowSeatRepository seatRepository,
            BookingRepository bookingRepository) {
        this.showRepository = showRepository;
        this.screenRepository = screenRepository;
        this.seatRepository = seatRepository;
        this.bookingRepository = bookingRepository;
    }

    @GetMapping
    public List<MovieShow> getAllShows() {
        return showRepository.findAll();
    }

    @PostMapping
    @Transactional
    public MovieShow createShow(@RequestBody AdminShowRequest request) {
        validate(request);
        MovieScreen screen = screenRepository.findById(request.screenId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Screen not found"));

        MovieShow show = new MovieShow(request.movieId(), request.showDate(),
                request.startTime(), request.price(), screen);
        MovieShow saved = showRepository.save(show);

        // Create a fresh set of available seats for every new show.
        for (int i = 1; i <= screen.getTotalSeats(); i++) {
            seatRepository.save(new ShowSeat(saved, String.valueOf(i), "AVAILABLE"));
        }
        return saved;
    }

    @PutMapping("/{id}")
    @Transactional
    public MovieShow updateShow(@PathVariable Long id, @RequestBody AdminShowRequest request) {
        validate(request);
        MovieShow show = showRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Show not found"));

        if (bookingRepository.existsByShowId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This show already has bookings. Cancel/refund bookings before changing its screen or schedule.");
        }

        MovieScreen screen = screenRepository.findById(request.screenId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Screen not found"));

        show.setMovieId(request.movieId());
        show.setShowDate(request.showDate());
        show.setStartTime(request.startTime());
        show.setPrice(request.price());
        show.setScreen(screen);

        seatRepository.deleteAll(seatRepository.findByShowId(id));
        for (int i = 1; i <= screen.getTotalSeats(); i++) {
            seatRepository.save(new ShowSeat(show, String.valueOf(i), "AVAILABLE"));
        }
        return showRepository.save(show);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public String deleteShow(@PathVariable Long id) {
        MovieShow show = showRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Show not found"));

        if (bookingRepository.existsByShowId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot delete a show that has bookings. Cancel/refund its bookings first.");
        }
        seatRepository.deleteAll(seatRepository.findByShowId(id));
        showRepository.delete(show);
        return "Show and its available seats deleted successfully";
    }

    private void validate(AdminShowRequest request) {
        if (request.movieId() == null || request.screenId() == null ||
                request.showDate() == null || request.startTime() == null ||
                request.price() == null || request.price() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Movie, screen, date, time and a positive ticket price are required");
        }
    }
}
