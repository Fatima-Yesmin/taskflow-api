package com.taskmanagement.api.services;

import com.taskmanagement.api.dtos.LoginRequest;
import com.taskmanagement.api.dtos.RegisterRequest;
import com.taskmanagement.api.dtos.AuthResponse;
import com.taskmanagement.api.dtos.UserResponse;
import com.taskmanagement.api.enums.Role;
import com.taskmanagement.api.enums.UserStatus;
import com.taskmanagement.api.exceptions.BadRequestException;
import com.taskmanagement.api.exceptions.ResourceNotFoundException;
import com.taskmanagement.api.models.User;
import com.taskmanagement.api.repositories.UserRepository;
import com.taskmanagement.api.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor // Automatically generates the clean constructor injection for final fields
public class UserService {

    // Clean architecture: changed fields to final and removed @Autowired
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final AuthenticationManager authenticationManager;

    // 1. Business Logic: User Registration
    public UserResponse registerUser(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BadRequestException("Username is already taken!");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email is already registered!");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.USER);
        user.setStatus(UserStatus.ACTIVE);

        User savedUser = userRepository.save(user);
        return mapToUserResponse(savedUser);
    }

    // 2. Business Logic: User Authentication / Login
    public AuthResponse authenticateUser(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User record missing"));

        if (user.getStatus() == UserStatus.INACTIVE) {
            throw new BadRequestException("Your account is deactivated. Please contact an admin.");
        }

        // Pass the complete validation security token context upstream to get claims generated
        String token = tokenProvider.generateToken(authentication);
        return new AuthResponse(token, user.getUsername(), user.getRole().name());
    }

    // 3. Business Logic: View own profile
    public UserResponse findByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with username: " + username));
        return mapToUserResponse(user);
    }

    // 4. Business Logic (Admin): View all users
    public List<UserResponse> findAllUsers() {
        return userRepository.findAll().stream()
                .map(this::mapToUserResponse)
                .collect(Collectors.toList());
    }

    // 5. Business Logic (Admin): Update user state status
    // FIX: Changed return type from 'void' to 'UserResponse' to clear your compilation error
    public UserResponse changeUserStatus(UUID id, String statusStr) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
        try {
            UserStatus newStatus = UserStatus.valueOf(statusStr.toUpperCase());
            user.setStatus(newStatus);
            User savedUser = userRepository.save(user);
            return mapToUserResponse(savedUser); // Now returns the updated data back to AdminUserController
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid status value. Use ACTIVE or INACTIVE.");
        }
    }

    // Private helper method to convert Entity model into an obfuscated clean response DTO
    private UserResponse mapToUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name(),
                user.getStatus().name()
        );
    }
}