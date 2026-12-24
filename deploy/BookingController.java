package com.cinepass.booking.controller;
import com.cinepass.booking.service.BookingService;
import com.cinepass.booking.dto.BookingRequest;
import com.cinepass.booking.entity.Booking;
import com.cinepass.user.repository.UserRepository;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final UserRepository users;
    private final BookingService service;
    public BookingController(UserRepository users, BookingService service){
        this.users=users;
        this.service=service;
    }
    private Long owner(Principal p){return users.findByEmail(p.getName()).orElseThrow().getId();}
    @PostMapping public Booking book(Principal p,@RequestBody BookingRequest r){
        return service.createBooking(new BookingRequest(owner(p),r.movieId(),r.showId(),r.seatNumbers(),r.paymentMethod()));
    }
    @GetMapping public List<Booking> history(Principal p){
        Long id=owner(p);
        return service.getAllBookings().stream().filter(b->id.equals(b.getUserId())).toList();
    }
    @GetMapping("/{id}") public Booking one(Principal p,@PathVariable Long id){
        Booking b=service.getBookingById(id);
        if(b==null || !owner(p).equals(b.getUserId())) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return b;
    }
    @PutMapping("/{id}/cancel") public Booking cancel(Principal p,@PathVariable Long id){
        one(p,id);
        return service.cancelBooking(id);
    }
}
