
package com.Nehal.BookMyShow.Services;

import com.Nehal.BookMyShow.models.*;
import com.Nehal.BookMyShow.repositories.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final ShowRepository showRepository;
    private final ShowSeatRepository showSeatRepository;
    private final UserRepository userRepository;

    private static final long BLOCK_DURATION_SECONDS = 300;

    public BookingService(
            BookingRepository bookingRepository,
            ShowRepository showRepository,
            ShowSeatRepository showSeatRepository,
            UserRepository userRepository) {

        this.bookingRepository = bookingRepository;
        this.showRepository = showRepository;
        this.showSeatRepository = showSeatRepository;
        this.userRepository = userRepository;
    }

    // 1. Create booking and reserve seats atomically
    @Transactional
    public Booking baseTickets(
            List<Long> showSeatIds,
            Long showId,
            Integer userId) {

        if (showSeatIds == null || showSeatIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please select at least one seat");
        }

        if (new HashSet<>(showSeatIds).size()
                != showSeatIds.size()) {
            throw new IllegalArgumentException(
                    "Duplicate seat IDs are not allowed");
        }
        // User identity must be authenticated before production use.
        
        
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found"));

        Shows show = showRepository.findById(showId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Show does not exist"));

        // Lock all seats in a consistent order
        List<Long> sortedIds = new ArrayList<>(showSeatIds);
        Collections.sort(sortedIds);

        List<ShowSeat> showSeats = new ArrayList<>();

        for (Long seatId : sortedIds) {

            ShowSeat seat = showSeatRepository
                    .findByIdForUpdate(seatId)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Invalid show seat: " + seatId));

            if (seat.getShow().getId().longValue() != showId.longValue()) {
                throw new IllegalArgumentException(
                        "Seat does not belong to this show"
                );
            }

            checkAvailability(seat);

            showSeats.add(seat);
        }

        Date blockedAt = new Date();

        for (ShowSeat seat : showSeats) {
            seat.setStatus(ShowSeatStatus.BLOCKED);
            seat.setBlockedAt(blockedAt);
        }

        showSeatRepository.saveAll(showSeats);

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setShow(show);
        booking.setShowSeats(showSeats);
        booking.setAmount(
                (int) calculateTotalAmount(showSeats));
        booking.setBookingStatus(BookingStatus.PENDING);

        Booking saved=bookingRepository.saveAndFlush(booking);
        for(ShowSeat seat:showSeats){seat.setHeldByBookingId(saved.getId());}
        showSeatRepository.saveAll(showSeats);
        return saved;
    }

    // 2. Validate availability of a locked seat
    private void checkAvailability(ShowSeat seat) {

        if (seat.getStatus() == ShowSeatStatus.BOOKED) {
            throw new SeatUnavailableException(
                    "Seat is already booked");
        }

        if (seat.getStatus() == ShowSeatStatus.BLOCKED) {

            if (seat.getBlockedAt() == null) {
                throw new SeatUnavailableException(
                        "Seat is blocked");
            }

            long seconds = Duration.between(
                    seat.getBlockedAt().toInstant(),
                    Instant.now()
            ).getSeconds();

            if (seconds < BLOCK_DURATION_SECONDS) {
                throw new SeatUnavailableException(
                        "Seat is currently blocked");
            }
        }
    }

    // 3. Calculate booking amount
    public double calculateTotalAmount(
            List<ShowSeat> showSeats) {

        double total = 0;

        for (ShowSeat seat : showSeats) {
            total += seat.getPrice();
        }

        return total;
    }

    // 4. Confirm booking after payment verification
    @Transactional
    public Booking confirmBooking(Long bookingId) {

        Booking booking = bookingRepository
                .findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found"));

        if (booking.getVerifiedPaymentId()==null) throw new IllegalStateException("Verified payment required");
        if (booking.getBookingStatus()
                != BookingStatus.PENDING) {
            throw new IllegalStateException(
                    "Booking is not pending");
        }

        // Sort to maintain consistent locking order
        List<Long> seatIds = booking.getShowSeats()
                .stream()
                .map(seat -> seat.getId().longValue())
                .sorted()
                .toList();

        for (Long seatId : seatIds) {

            ShowSeat seat = showSeatRepository
                    .findByIdForUpdate(seatId)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Seat not found"));

            if (!booking.getId().equals(seat.getHeldByBookingId()) || seat.getStatus() != ShowSeatStatus.BLOCKED
                    || seat.getBlockedAt() == null) {
                throw new IllegalStateException(
                        "Seat reservation is no longer active");
            }

            long seconds = Duration.between(
                    seat.getBlockedAt().toInstant(),
                    Instant.now()
            ).getSeconds();

            if (seconds >= BLOCK_DURATION_SECONDS) {
                throw new IllegalStateException(
                        "Seat reservation has expired");
            }

            seat.setStatus(ShowSeatStatus.BOOKED);
            seat.setBlockedAt(null);
            seat.setHeldByBookingId(null);

            showSeatRepository.save(seat);
        }

        booking.setBookingStatus(BookingStatus.CONFIRMED);

        return bookingRepository.save(booking);
    }

    // 5. Cancel a pending booking
    @Transactional
    public void cancelBooking(Long bookingId) {

        Booking booking = bookingRepository
                .findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found"));

        if (booking.getBookingStatus()
                == BookingStatus.CANCELLED) {
            return;
        }

        if (booking.getBookingStatus()
                == BookingStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Confirmed booking requires refund handling");
        }

        List<Long> seatIds = booking.getShowSeats()
                .stream()
                .map(seat -> seat.getId().longValue())
                .sorted()
                .toList();

        for (Long seatId : seatIds) {

            ShowSeat seat = showSeatRepository
                    .findByIdForUpdate(seatId)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Seat not found"));

            // Do not release a seat reserved by another
            // booking after the original hold expired.
            if (seat.getStatus() == ShowSeatStatus.BLOCKED
                    && seat.getBlockedAt() != null
                    && bookingOwnsReservation(booking, seat)) {

                seat.setStatus(ShowSeatStatus.AVAILABLE);
                seat.setBlockedAt(null);
                seat.setHeldByBookingId(null);

                showSeatRepository.save(seat);
            }
        }

        booking.setBookingStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);
    }

    // Temporary ownership check:
    // Requires a reservation ownership field in ShowSeat.
    private boolean bookingOwnsReservation(
            Booking booking,
            ShowSeat seat) {

        // Fail closed until reservation ownership is
        // implemented and verified.
        return booking.getId().equals(seat.getHeldByBookingId());
    }
}
