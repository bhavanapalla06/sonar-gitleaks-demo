package com.example.usermgmt.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * New feature: password policy check.
 * Added WITHOUT unit tests on purpose, to show the coverage gate failing.
 */
@Service
public class PasswordPolicyService {

    private static final int MIN_LENGTH = 12;
    private static final int MAX_LENGTH = 64;

    public List<String> validate(String password) {
        List<String> violations = new ArrayList<>();
        if (password == null || password.isBlank()) {
            violations.add("Password must not be empty");
            return violations;
        }
        if (password.length() < MIN_LENGTH) {
            violations.add("Password must be at least " + MIN_LENGTH + " characters");
        }
        if (password.length() > MAX_LENGTH) {
            violations.add("Password must be at most " + MAX_LENGTH + " characters");
        }
        if (password.chars().noneMatch(Character::isUpperCase)) {
            violations.add("Password must contain an upper-case letter");
        }
        if (password.chars().noneMatch(Character::isLowerCase)) {
            violations.add("Password must contain a lower-case letter");
        }
        if (password.chars().noneMatch(Character::isDigit)) {
            violations.add("Password must contain a digit");
        }
        if (password.chars().allMatch(Character::isLetterOrDigit)) {
            violations.add("Password must contain a special character");
        }
        return violations;
    }

    public boolean isStrong(String password) {
        return validate(password).isEmpty();
    }

    public String strengthLabel(String password) {
        int violations = validate(password).size();
        if (violations == 0) {
            return "STRONG";
        }
        if (violations <= 2) {
            return "MEDIUM";
        }
        return "WEAK";
    }
}
