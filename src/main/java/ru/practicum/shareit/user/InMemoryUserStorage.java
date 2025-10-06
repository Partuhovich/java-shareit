package ru.practicum.shareit.user;

import org.springframework.stereotype.Repository;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.model.User;

import java.util.HashMap;
import java.util.Map;

@Repository
public class InMemoryUserStorage implements UserStorage {
    private static Long nextId = 1L;
    private final Map<Long, User> users = new HashMap<>();
    private final Map<String, Long> usersEmailId = new HashMap<>();

    @Override
    public User getUserById(long userId) {
        checkUserExists(userId);
        return users.get(userId);
    }

    @Override
    public User createUser(User user) {
        checkEmailUnique(null, user.getEmail());
        user.setId(nextId);
        users.put(nextId, user);
        usersEmailId.put(user.getEmail(), nextId);
        nextId++;
        return user;
    }

    @Override
    public User updateUser(long userId, User user) {
        checkUserExists(userId);
        checkEmailUnique(userId, user.getEmail());
        User storedUser = users.get(userId);
        if (user.getName() != null && !user.getName().isBlank()) {
            storedUser.setName(user.getName());
        }
        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            usersEmailId.remove(storedUser.getEmail());
            storedUser.setEmail(user.getEmail());
            usersEmailId.put(storedUser.getEmail(), storedUser.getId());
        }
        return storedUser;
    }

    @Override
    public void deleteUser(long userId) {
        checkUserExists(userId);
        User user = users.remove(userId);
        usersEmailId.remove(user.getEmail());
    }

    @Override
    public void checkUserExists(long userId) {
        if (!users.containsKey(userId)) {
            throw new NotFoundException(String.format("Пользователь с id %d не найден!", userId));
        }
    }

    private void checkEmailUnique(Long userId, String email) {
        if (usersEmailId.containsKey(email) && !usersEmailId.get(email).equals(userId)) {
            throw new ConflictException(String.format("Пользователь с email %s уже зарегестрирован!", email));
        }
    }
}
