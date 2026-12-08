package com.example.usermgmt.service;

import com.example.usermgmt.exception.InvalidUserException;
import com.example.usermgmt.model.User;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final Map<Long, User> users = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong();

    public User createUser(String name, String email) {
        if (name == null || name.isBlank()) {
            throw new InvalidUserException("Name must not be empty");
        }
        if (!isValidEmail(email)) {
            throw new InvalidUserException("Email is not valid");
        }
        String normalisedEmail = email.trim().toLowerCase(Locale.ROOT);
        boolean emailTaken = users.values().stream()
                .anyMatch(existing -> existing.email().equals(normalisedEmail));
        if (emailTaken) {
            throw new InvalidUserException("Email is already registered");
        }
        long id = idSequence.incrementAndGet();
        User user = new User(id, name.trim(), normalisedEmail);
        users.put(id, user);
        return user;
    }

    public Optional<User> findById(long id) {
        return Optional.ofNullable(users.get(id));
    }

    public List<User> findAll() {
        return List.copyOf(users.values());
    }

    static boolean isValidEmail(String email) {
        if (email == null) {
            return false;
        }
        String value = email.trim();
        int at = value.indexOf('@');
        int lastDot = value.lastIndexOf('.');
        return at > 0
                && at == value.lastIndexOf('@')
                && lastDot > at + 1
                && lastDot < value.length() - 1;
    }
}
