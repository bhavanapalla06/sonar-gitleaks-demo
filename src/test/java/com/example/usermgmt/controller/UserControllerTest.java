package com.example.usermgmt.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.example.usermgmt.exception.InvalidUserException;
import com.example.usermgmt.model.CreateUserRequest;
import com.example.usermgmt.model.User;
import com.example.usermgmt.service.UserService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    private static final User JOHN = new User(1L, "John Doe", "john.doe@example.com");

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    @Test
    void createUserReturns201() {
        when(userService.createUser("John Doe", "john.doe@example.com")).thenReturn(JOHN);

        ResponseEntity<User> response =
                userController.createUser(new CreateUserRequest("John Doe", "john.doe@example.com"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(JOHN);
    }

    @Test
    void getUserReturns200WhenFound() {
        when(userService.findById(1L)).thenReturn(Optional.of(JOHN));

        ResponseEntity<User> response = userController.getUser(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(JOHN);
    }

    @Test
    void getUserReturns404WhenMissing() {
        when(userService.findById(42L)).thenReturn(Optional.empty());

        ResponseEntity<User> response = userController.getUser(42L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void listUsersReturnsAllUsers() {
        when(userService.findAll()).thenReturn(List.of(JOHN));

        assertThat(userController.listUsers()).containsExactly(JOHN);
    }

    @Test
    void invalidUserReturns400WithMessage() {
        ResponseEntity<Map<String, String>> response =
                userController.handleInvalidUser(new InvalidUserException("Email is not valid"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("error", "Email is not valid");
    }
}
