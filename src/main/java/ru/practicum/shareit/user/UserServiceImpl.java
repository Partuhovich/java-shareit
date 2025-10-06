package ru.practicum.shareit.user;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.user.dto.UserMapper;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    @Override
    public UserDto getUserById(long userId) {
        return UserMapper.toDto(findUserById(userId));
    }

    @Override
    public UserDto createUser(UserDto user) {
        if (user.getName() == null || user.getName().isBlank()) {
            throw new ValidationException("У пользователя должно быть имя!");
        }
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new ValidationException("У пользователя должен быть email!");
        }

        checkEmailExists(user.getEmail());

        User userModel = UserMapper.toModel(user);
        return UserMapper.toDto(userRepository.save(userModel));
    }

    @Override
    public UserDto updateUser(long userId, UserDto user) {
        User userModel = findUserById(userId);

        if (user.getName() != null && !user.getName().isBlank()) {
            userModel.setName(user.getName());
        }
        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            if (!user.getEmail().equals(userModel.getEmail())) {
                checkEmailExists(user.getEmail());
            }
            userModel.setEmail(user.getEmail());
        }

        return UserMapper.toDto(userRepository.save(userModel));
    }

    @Override
    public void deleteUser(long userId) {
        User userModel = findUserById(userId);
        userRepository.delete(userModel);
    }

    private User findUserById(long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Пользователь с данным ID не найден"));
    }

    private void checkEmailExists(String email) {
        List<User> userList = userRepository.findAll();
        if (userList.stream().anyMatch(u -> u.getEmail().equals(email))) {
            throw new ConflictException("Пользоваетль с таким Email уже существует");
        }
    }
}
