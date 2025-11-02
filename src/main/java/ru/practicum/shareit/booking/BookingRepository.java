package ru.practicum.shareit.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.shareit.booking.model.Booking;
import ru.practicum.shareit.booking.model.BookingStatus;
import ru.practicum.shareit.item.model.Item;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> getBookingsListByItem(Item item);

    Optional<Booking> findFirstByBookerIdAndItemIdAndEndBeforeAndStatusOrderByEndDesc(
            Long bookerId, Long itemId, LocalDateTime end, BookingStatus status);

    @Query("""
            SELECT b
              FROM Booking b
              JOIN b.item i
             WHERE i.id = :itemId
               AND b.status = 'APPROVED'
               AND b.start < :end
               AND b.end > :start
            """)
    Optional<Booking> findConflictingBooking(@Param("itemId") long itemId,
                                             @Param("start") LocalDateTime start,
                                             @Param("end") LocalDateTime end);


    @Query("SELECT b FROM Booking b WHERE b.booker.id = :bookerId")
    List<Booking> getBookingsListByBookerUserId(@Param("bookerId") Long bookerId);


    @Query("SELECT b FROM Booking b WHERE b.item.id = :itemId " +
            "AND b.end < CURRENT_TIMESTAMP AND b.status = 'APPROVED' " +
            "ORDER BY b.end DESC LIMIT 1")
    Optional<Booking> findLastBookingForItem(@Param("itemId") Long itemId);

    @Query("SELECT b FROM Booking b WHERE b.item.id = :itemId " +
            "AND b.start > CURRENT_TIMESTAMP AND b.status = 'APPROVED' " +
            "ORDER BY b.start ASC LIMIT 1")
    Optional<Booking> findNextBookingForItem(@Param("itemId") Long itemId);
}
