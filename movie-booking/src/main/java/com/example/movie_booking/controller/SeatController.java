package com.example.movie_booking.controller;

import com.example.movie_booking.entity.Seat;
import com.example.movie_booking.service.SeatService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/seats")
@RequiredArgsConstructor
public class SeatController {

    private final SeatService service;

    @GetMapping
    public List<Seat> getAllSeats() {
        return service.getAllSeats();
    }

    @PostMapping
    public Seat createSeat(@RequestParam String seatNumber) {
        return service.createSeat(seatNumber);
    }

    @PostMapping("/{id}/book")
    public Seat bookSeat(
            @PathVariable Long id,
            @RequestParam String username) {

        return service.bookSeat(id, username);
    }

    @PutMapping("/{id}/reset")
    public Seat resetSeat(@PathVariable Long id) {
        return service.resetSeat(id);
    }
}
