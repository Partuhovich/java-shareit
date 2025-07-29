package ru.practicum.shareit.user;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.user.dto.UserMapper;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserStorage userStorage;

    @Override
    public UserDto getUserById(long userId) {
        User userModel = userStorage.getUserById(userId);
        return UserMapper.toDto(userModel);
    }

    @Override
    public UserDto createUser(UserDto user) {
        if (user.getName() == null || user.getName().isBlank()) {
            throw new ValidationException("У пользователя должно быть имя!");
        }
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new ValidationException("У пользователя должен быть email!");
        }
        User userModel = UserMapper.toModel(user);
        return UserMapper.toDto(userStorage.createUser(userModel));
    }

    @Override
    public UserDto updateUser(long userId, UserDto user) {
        User userModel = UserMapper.toModel(user);
        return UserMapper.toDto(userStorage.updateUser(userId, userModel));
    }

    @Override
    public void deleteUser(long userId) {
        userStorage.deleteUser(userId);
    }
}
