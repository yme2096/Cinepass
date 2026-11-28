package com.cinepass.booking.controller;

import java.util.List;
import org.springframework.web.bind.annotation.*;
import com.cinepass.booking.entity.Booking;
import com.cinepass.booking.repository.BookingRepository;

@RestController
@RequestMapping("/api/admin/bookings")
public class AdminBookingController {
    private final BookingRepository bookingRepository;

    public AdminBookingController(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    @GetMapping
    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }
}
