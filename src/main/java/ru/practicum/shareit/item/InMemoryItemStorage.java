package ru.practicum.shareit.item;

import org.springframework.stereotype.Repository;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.PermissionException;
import ru.practicum.shareit.item.model.Item;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Repository
public class InMemoryItemStorage implements ItemStorage {
    private static Long nextId = 1L;
    private final Map<Long, Item> items = new HashMap<>();

    @Override
    public Item getItemById(long itemId) {
        checkItemExists(itemId);
        return items.get(itemId);
    }

    @Override
    public Collection<Item> getUserItems(long userId) {
        return items.values().stream().filter(x -> x.getOwnerId().equals(userId)).toList();
    }

    @Override
    public Collection<Item> itemsSearch(long userId, String text) {
        final String query = text.toLowerCase();
        return items.values().stream()
                .filter(Item::getAvailable)
                .filter(x -> x.getName().toLowerCase().contains(query) ||
                        x.getDescription().toLowerCase().contains(query))
                .toList();
    }

    @Override
    public Item createItem(Item item) {
        item.setId(nextId);
        items.put(nextId, item);
        nextId++;
        return item;
    }

    @Override
    public Item updateItem(long itemId, Item item) {
        checkItemExists(itemId);
        Item storedItem = items.get(itemId);
        if (!storedItem.getOwnerId().equals(item.getOwnerId())) {
            throw new PermissionException("Обновить предмет может только владелец!");
        }
        if (item.getName() != null && !item.getName().isBlank()) {
            storedItem.setName(item.getName());
        }
        if (item.getDescription() != null && !item.getDescription().isBlank()) {
            storedItem.setDescription(item.getDescription());
        }
        if (item.getAvailable() != null) {
            storedItem.setAvailable(item.getAvailable());
        }
        return storedItem;
    }


    @Override
    public void checkItemExists(long itemId) {
        if (!items.containsKey(itemId)) {
            throw new NotFoundException(String.format("Предмет с id %d не найден!", itemId));
        }
    }
}
