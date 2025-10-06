package ru.practicum.shareit.item;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.booking.dto.BookingMapper;
import ru.practicum.shareit.booking.model.Booking;
import ru.practicum.shareit.booking.model.BookingStatus;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.PermissionException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.dto.*;
import ru.practicum.shareit.item.model.Comment;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.UserRepository;
import ru.practicum.shareit.user.model.User;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ItemServiceImpl implements ItemService {
    private final ItemRepository itemRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;

    @Override
    public ItemDto getItemById(long itemId) {
        Item item = findItemById(itemId);
        ItemDto itemDto = ItemMapper.toDto(item);
        List<CommentDto> coments = commentRepository.findByItemId(itemId)
                .stream().map(CommentMapper::toDto).toList();
        itemDto.setComments(coments);
        return itemDto;
    }

    @Override
    public Collection<ItemDto> getUserItems(long userId) {
        findUserById(userId);

        return itemRepository.findByOwnerId(userId).stream().map(item -> {
            ItemDto ownerItemDto = ItemMapper.toDto(item);

            Optional<Booking> lastBooking = bookingRepository.findLastBookingForItem(item.getId());
            Optional<Booking> nextBooking = bookingRepository.findNextBookingForItem(item.getId());

            lastBooking.ifPresent(booking -> ownerItemDto.setLastBooking(BookingMapper.toDto(booking)));
            nextBooking.ifPresent(booking -> ownerItemDto.setNextBooking(BookingMapper.toDto(booking)));

            List<CommentDto> comments = commentRepository.findByItemId(item.getId())
                    .stream()
                    .map(CommentMapper::toDto)
                    .toList();
            ownerItemDto.setComments(comments);

            return ownerItemDto;
        }).toList();
    }

    @Override
    public Collection<ItemDto> itemsSearch(long userId, String text) {
        findUserById(userId);
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return itemRepository.itemsSearch(text.toLowerCase()).stream().map(ItemMapper::toDto).toList();
    }

    @Override
    public ItemDto createItem(long userId, ItemDto item) {
        User user = findUserById(userId);
        if (item.getName() == null || item.getName().isBlank()) {
            throw new ValidationException("У предмета должно быть название!");
        }
        if (item.getDescription() == null || item.getDescription().isBlank()) {
            throw new ValidationException("У предмета должно быть описание!");
        }
        if (item.getAvailable() == null) {
            throw new ValidationException("У предмета должна быть доступность!");
        }

        Item itemModel = ItemMapper.toModel(item);
        itemModel.setOwner(user);
        return ItemMapper.toDto(itemRepository.save(itemModel));
    }

    @Override
    public ItemDto updateItem(long userId, long itemId, ItemDto item) {
        findUserById(userId);
        Item itemModel = findItemById(itemId);
        if (!itemModel.getOwner().getId().equals(userId)) {
            throw new PermissionException("Эту операцию иоже совершить только владелец предмета");
        }
        if (item.getName() != null && !item.getName().isBlank()) {
            itemModel.setName(item.getName());
        }
        if (item.getDescription() != null && !item.getDescription().isBlank()) {
            itemModel.setDescription(item.getDescription());
        }
        if (item.getAvailable() != null) {
            itemModel.setAvailable(item.getAvailable());
        }
        return ItemMapper.toDto(itemRepository.save(itemModel));
    }

    @Override
    public CommentDto addComment(long userId, long itemId, CommentCreateDto comment) {
        User user = findUserById(userId);
        Item item = findItemById(itemId);
        LocalDateTime now = LocalDateTime.now();

        Optional<Booking> completedBooking = bookingRepository
                .findFirstByBookerIdAndItemIdAndEndBeforeAndStatusOrderByEndDesc(
                        userId, itemId, now, BookingStatus.APPROVED);

        if (completedBooking.isEmpty()) {
            String reason = String.format("Your booking of item %d not found, or has invalid state!", itemId);
            throw new ValidationException(reason);
        }

        commentRepository.findByItemIdAndAuthorId(itemId, userId)
                .ifPresent(c -> {
                    throw new ValidationException("You have already left a comment for this item!");
                });

        Comment newComment = new Comment(null, comment.getText(), item, user, now);
        return CommentMapper.toDto(commentRepository.save(newComment));

    }

    private Item findItemById(long itemId) {
        return itemRepository.findById(itemId).orElseThrow(() -> new NotFoundException("Предмет с данным ID не найден"));
    }

    private User findUserById(long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Пользователь с данным ID не найден"));
    }
}
