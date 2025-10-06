package ru.practicum.shareit.item;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemMapper;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.UserStorage;

import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ItemServiceImpl implements ItemService {
    private final ItemStorage itemStorage;
    private final UserStorage userStorage;

    @Override
    public ItemDto getItemById(long itemId) {
        Item itemModel = itemStorage.getItemById(itemId);
        return ItemMapper.toDto(itemModel);
    }

    @Override
    public Collection<ItemDto> getUserItems(long userId) {
        return itemStorage.getUserItems(userId).stream().map(ItemMapper::toDto).toList();
    }

    @Override
    public Collection<ItemDto> itemsSearch(long userId, String text) {
        userStorage.checkUserExists(userId);
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return itemStorage.itemsSearch(userId, text).stream().map(ItemMapper::toDto).toList();
    }

    @Override
    public ItemDto createItem(long userId, ItemDto item) {
        userStorage.checkUserExists(userId);
        if (item.getName() == null || item.getName().isBlank()) {
            throw new ValidationException("У предмета должно быть название!");
        }
        if (item.getDescription() == null || item.getDescription().isBlank()) {
            throw new ValidationException("У предмета должно быть описание!");
        }
        if (item.getAvailable() == null) {
            throw new ValidationException("У предмета должна быть доступность!");
        }
        Item itemModel = ItemMapper.toModel(userId, item);
        return ItemMapper.toDto(itemStorage.createItem(itemModel));
    }

    @Override
    public ItemDto updateItem(long userId, long itemId, ItemDto item) {
        userStorage.checkUserExists(userId);
        Item itemModel = ItemMapper.toModel(userId, item);
        return ItemMapper.toDto(itemStorage.updateItem(itemId, itemModel));
    }
}
