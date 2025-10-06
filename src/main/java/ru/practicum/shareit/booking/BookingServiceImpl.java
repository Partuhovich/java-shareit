package ru.practicum.shareit.booking;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingMapper;
import ru.practicum.shareit.booking.model.Booking;
import ru.practicum.shareit.booking.model.BookingStatus;
import ru.practicum.shareit.booking.model.BookingsState;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.PermissionException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.UserRepository;
import ru.practicum.shareit.user.model.User;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final ItemRepository itemRepository;

    LocalDateTime currentDate = LocalDateTime.now();

    @Override
    public BookingDto createBooking(long userId, BookingCreateDto booking) {
        LocalDateTime start = booking.getStart();
        LocalDateTime end = booking.getEnd();
        if (start.isEqual(end) || start.isAfter(end)) {
            throw new ValidationException("Начало бронирования должно быть перед концом");
        }
        User user = findUserById(userId);
        Item item = findItemById(booking.getItemId());
        if (!item.getAvailable()) {
            throw new ValidationException("Предмет недоступен для бронирования");
        }
        bookingRepository.findConflictingBooking(item.getId(), start, end).ifPresent(i -> {
            throw new ConflictException("Предмет уже забронирован на этот периуд");
        });

        Booking bookingModel = new Booking(null, item, user, start, end, BookingStatus.WAITING);
        return BookingMapper.toDto(bookingRepository.save(bookingModel));
    }

    @Override
    public BookingDto approveBooking(long userId, long bookingId, boolean approved) {
        Booking bookingModel = findBookingById(bookingId);
        if (bookingModel.getItem().getOwner().getId() != userId) {
            throw new PermissionException("Подтвердить бронь может только владелец");
        }
        bookingModel.setStatus(approved ? BookingStatus.APPROVED : BookingStatus.REJECTED);
        return BookingMapper.toDto(bookingRepository.save(bookingModel));
    }

    @Override
    public BookingDto getBookingById(long userId, long bookingId) {
        findUserById(userId);
        Booking bookingModel = findBookingById(bookingId);
        long bookerId = bookingModel.getBooker().getId();
        long ownerId = bookingModel.getItem().getOwner().getId();
        if (!Set.of(bookerId, ownerId).contains(userId)) {
            throw new PermissionException("Получение данных о бронировании может быть выполнено" +
                    " либо автором бронирования, либо владельцем вещи");
        }
        return BookingMapper.toDto(bookingModel);
    }

    @Override
    public List<BookingDto> getBookings(long userId, BookingsState state) {
        findUserById(userId);

        List<Booking> bookings = bookingRepository.getBookingsListByBookerUserId(userId);

        if (bookings.isEmpty())
            throw new NotFoundException("У пользователя " + userId + " нет бронирований.");

        List<BookingDto> bookingsDto = bookings.stream()
                .map(BookingMapper::toDto)
                .toList();

        return filterBookings(bookingsDto, state);
    }

    @Override
    public List<BookingDto> getOwnerBookings(long userId, BookingsState state) {
        findUserById(userId);
        List<Item> itemsByOwner = itemRepository.findByOwnerId(userId);
        if (itemsByOwner.isEmpty())
            throw new NotFoundException("У пользователя " + userId + " нет вещей.");

        List<Booking> bookings = itemsByOwner.stream()
                .flatMap(item -> bookingRepository.getBookingsListByItem(item).stream())
                .toList();

        if (bookings.isEmpty())
            throw new NotFoundException("У пользователя " + userId + " нет бронирований.");

        List<BookingDto> bookingsDto = bookings.stream()
                .map(BookingMapper::toDto)
                .toList();

        return filterBookings(bookingsDto, state);
    }

    private List<BookingDto> filterBookings(List<BookingDto> bookingsDto, BookingsState state) {
        return switch (state) {
            case CURRENT -> bookingsDto.stream()
                    .filter(booking -> booking.getStatus().equals(BookingStatus.APPROVED))
                    .filter(booking -> booking.getStart().isBefore(currentDate)
                            && booking.getEnd().isAfter(currentDate))
                    .sorted(Comparator.comparing(BookingDto::getStart).reversed())
                    .toList();
            case PAST -> bookingsDto.stream()
                    .filter(booking -> booking.getStatus().equals(BookingStatus.APPROVED))
                    .filter(booking -> booking.getEnd().isBefore(currentDate))
                    .sorted(Comparator.comparing(BookingDto::getStart).reversed())
                    .toList();
            case FUTURE -> bookingsDto.stream()
                    .filter(booking -> booking.getStatus().equals(BookingStatus.APPROVED))
                    .filter(booking -> booking.getStart().isAfter(currentDate))
                    .sorted(Comparator.comparing(BookingDto::getStart).reversed())
                    .toList();
            case WAITING -> bookingsDto.stream()
                    .filter(booking -> booking.getStatus().equals(BookingStatus.WAITING))
                    .sorted(Comparator.comparing(BookingDto::getStart).reversed())
                    .toList();
            case REJECTED -> bookingsDto.stream()
                    .filter(booking -> booking.getStatus().equals(BookingStatus.REJECTED))
                    .sorted(Comparator.comparing(BookingDto::getStart).reversed())
                    .toList();
            default -> bookingsDto.stream().toList();
        };
    }

    private Item findItemById(long itemId) {
        return itemRepository.findById(itemId).orElseThrow(() -> new NotFoundException("Предмет с данным ID не найден"));
    }

    private User findUserById(long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Пользователь с данным ID не найден"));
    }

    private Booking findBookingById(long bookingId) {
        return bookingRepository.findById(bookingId).orElseThrow(() -> new NotFoundException("Бронь с данным ID не найдена"));
    }
}
