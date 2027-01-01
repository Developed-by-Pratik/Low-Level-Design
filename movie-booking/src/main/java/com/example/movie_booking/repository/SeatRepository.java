package com.example.movie_booking.repository;

import com.example.movie_booking.entity.Seat;
import com.example.movie_booking.enums.SeatStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SeatRepository
        extends JpaRepository<Seat, Long> {


    // Pessimistic locking to avoid race conditions when booking a seat.
//    @Lock(LockModeType.PESSIMISTIC_WRITE)
//    @Query("SELECT s FROM Seat s WHERE s.id = :id")
//    Optional<Seat> findByIdForUpdate(@Param("id") Long id);

    // Custom query to book a seat atomically, avoiding race conditions.
    // Optimistic locking can also be used, but this approach is simpler for this use case.

    @Modifying(clearAutomatically = true)
    @Query("""
    UPDATE Seat s
    SET s.status = :booked,
        s.bookedBy = :username
    WHERE s.id = :id
    AND s.status = :available
    """)
    int bookSeat(
            @Param("id") Long id,
            @Param("username") String username,
            @Param("booked") SeatStatus booked,
            @Param("available") SeatStatus available
    );

    @Query(value = """
        SELECT * FROM seats
        WHERE id >= :id
        AND status = 'AVAILABLE'
        ORDER BY id
        LIMIT 1
        FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    Optional<Seat> findAvailableSeat(@Param("id") Long id);
}
