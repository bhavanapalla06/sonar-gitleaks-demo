package com.example.usermgmt.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.usermgmt.exception.InvalidUserException;
import com.example.usermgmt.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class UserServiceTest {

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService();
    }

    @Test
    @DisplayName("Creates a user with valid name and email")
    void createsUserWithValidData() {
        User user = userService.createUser("John Doe", "john.doe@example.com");

        assertThat(user.id()).isEqualTo(1L);
        assertThat(user.name()).isEqualTo("John Doe");
        assertThat(user.email()).isEqualTo("john.doe@example.com");
    }

    @Test
    @DisplayName("Trims the name and stores the email in lower case")
    void normalisesNameAndEmail() {
        User user = userService.createUser("  Jane Roe  ", "Jane.Roe@Example.COM");

        assertThat(user.name()).isEqualTo("Jane Roe");
        assertThat(user.email()).isEqualTo("jane.roe@example.com");
    }

    @ParameterizedTest(name = "rejects name [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingName(String name) {
        assertThatThrownBy(() -> userService.createUser(name, "valid@example.com"))
                .isInstanceOf(InvalidUserException.class)
                .hasMessage("Name must not be empty");
    }

    @ParameterizedTest(name = "rejects email [{0}]")
    @NullSource
    @ValueSource(strings = {"plainaddress", "@example.com", "a@b@example.com",
        "user@example", "user@.com", "user@example."})
    void rejectsInvalidEmail(String email) {
        assertThatThrownBy(() -> userService.createUser("John Doe", email))
                .isInstanceOf(InvalidUserException.class)
                .hasMessage("Email is not valid");
    }

    @Test
    @DisplayName("Rejects a duplicate email, ignoring case")
    void rejectsDuplicateEmail() {
        userService.createUser("John Doe", "john.doe@example.com");

        assertThatThrownBy(() -> userService.createUser("Johnny", "JOHN.DOE@example.com"))
                .isInstanceOf(InvalidUserException.class)
                .hasMessage("Email is already registered");
    }

    @Test
    @DisplayName("Finds an existing user by id")
    void findsUserById() {
        User created = userService.createUser("John Doe", "john.doe@example.com");

        assertThat(userService.findById(created.id())).contains(created);
    }

    @Test
    @DisplayName("Returns empty for an unknown id")
    void returnsEmptyForUnknownId() {
        assertThat(userService.findById(99L)).isEmpty();
    }

    @Test
    @DisplayName("Lists all created users")
    void listsAllUsers() {
        userService.createUser("John Doe", "john.doe@example.com");
        userService.createUser("Jane Roe", "jane.roe@example.com");

        assertThat(userService.findAll()).hasSize(2);
    }
}
