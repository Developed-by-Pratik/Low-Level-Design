package com.example.movie_booking.service;

import com.example.movie_booking.entity.Seat;
import com.example.movie_booking.enums.SeatStatus;
import com.example.movie_booking.repository.SeatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SeatService {

    private final SeatRepository repository;

    public List<Seat> getAllSeats() {
        return repository.findAll();
    }

    public Seat createSeat(String seatNumber) {
        Seat seat = new Seat();

        seat.setSeatNumber(seatNumber);
        seat.setStatus(SeatStatus.AVAILABLE);

        return repository.save(seat);
    }

//    Many Race Conditions will occur if we use the below method to book a seat.
//    So we will use the custom query in SeatRepository to book a seat.
//    but we can introduce pessimistic locking to avoid race conditions
/*
    @Transactional
    public Seat bookSeat(Long id, String username) {

//        Seat seat = repository.findById(id)
//                .orElseThrow(() -> new ResponseStatusException(
//                        HttpStatus.NOT_FOUND, "Seat not found"));

        // Pessimistic locking to avoid race conditions when booking a seat.
        Seat seat = repository.findByIdForUpdate(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Seat not found"));

        if (seat.getStatus() == SeatStatus.BOOKED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Seat already booked");
        }

        seat.setStatus(SeatStatus.BOOKED);
        seat.setBookedBy(username);

        return repository.save(seat);
    }
*/
//    @Transactional
//    public Seat bookSeat(Long id, String username) {
//
//        // Try requested seat first
//        int result = repository.bookSeat(
//                id, username,
//                SeatStatus.BOOKED,
//                SeatStatus.AVAILABLE);
//
//        if (result == 1) {
//            return repository.findById(id).orElseThrow();
//        }
//
//        // Find alternative seats
//        List<Long> availableSeats =
//                repository.findNextAvailableSeats(
//                        id, SeatStatus.AVAILABLE);
//
//        for (Long seatId : availableSeats) {
//
//            result = repository.bookSeat(
//                    seatId, username,
//                    SeatStatus.BOOKED,
//                    SeatStatus.AVAILABLE);
//
//            if (result == 1) {
//                return repository.findById(seatId).orElseThrow();
//            }
//        }
//
//        throw new ResponseStatusException(
//                HttpStatus.CONFLICT,
//                "No alternative seats available");
//    }

    @Transactional
    public Seat bookSeat(Long id, String username) {

        Seat seat = repository.findAvailableSeat(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "No immediately available seat"));

        seat.setStatus(SeatStatus.BOOKED);
        seat.setBookedBy(username);

        return repository.save(seat);
    }

//    To avoid race conditions, we will use a custom query in the SeatRepository to book a seat.
//    This method will attempt to update the seat's status and bookedBy fields in a single atomic operation.
//    If the seat is already booked, the update will not affect any rows, and we can handle that case accordingly.
/*
    @Transactional
    public Seat bookSeat(Long id, String username) {

        int result = repository.bookSeat(
                id,
                username,
                SeatStatus.BOOKED,
                SeatStatus.AVAILABLE
        );

        if (result == 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seat unavailable"
            );
        }

        return repository.findById(id).orElseThrow();
    }
*/


    //   The above method is commented out because we are now using optimistic locking to handle concurrent bookings.
/*
    @Transactional
    public Seat bookSeat(Long id, String username) {

        Seat seat = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Seat not found"));

        if (seat.getStatus() == SeatStatus.BOOKED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Seat already booked");
        }

        seat.setStatus(SeatStatus.BOOKED);
        seat.setBookedBy(username);

        return repository.save(seat);
    }
*/

    public Seat resetSeat(Long id) {

        Seat seat = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Seat not found"));

        seat.setStatus(SeatStatus.AVAILABLE);
        seat.setBookedBy(null);

        return repository.save(seat);
    }
}
