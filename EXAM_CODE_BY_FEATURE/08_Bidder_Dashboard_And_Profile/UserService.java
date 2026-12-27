package com.blindauction.service;

import com.blindauction.dto.PasswordChangeDto;
import com.blindauction.dto.ProfileUpdateDto;
import com.blindauction.dto.RegisterRequestDto;
import com.blindauction.entity.Role;
import com.blindauction.entity.User;
import com.blindauction.exception.BusinessException;
import com.blindauction.exception.ResourceNotFoundException;
import com.blindauction.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Handles user registration, authentication profile updates, password changes,
 * and administrator user management operations.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Registers a new bidder account with a BCrypt-hashed password.
     * Self-registration always assigns {@link Role#ROLE_BIDDER}.
     */
    @Transactional
    public User registerBidder(RegisterRequestDto dto) {
        String email = normalizeEmail(dto.getEmail());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("An account with this email address already exists.");
        }
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException("Passwords do not match.");
        }

        User user = new User();
        user.setFullName(dto.getFullName().trim());
        user.setEmail(email);
        user.setPhone(dto.getPhone() != null && !dto.getPhone().isBlank() ? dto.getPhone().trim() : null);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole(Role.ROLE_BIDDER);
        user.setEnabled(true);

        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }

    @Transactional(readOnly = true)
    public User getByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }

    @Transactional
    public User updateProfile(Long userId, ProfileUpdateDto dto) {
        User user = getById(userId);
        user.setFullName(dto.getFullName().trim());
        user.setPhone(dto.getPhone() != null && !dto.getPhone().isBlank() ? dto.getPhone().trim() : null);
        user.setBio(dto.getBio() != null && !dto.getBio().isBlank() ? dto.getBio().trim() : null);
        return userRepository.save(user);
    }

    @Transactional
    public void changePassword(Long userId, PasswordChangeDto dto) {
        User user = getById(userId);
        if (!passwordEncoder.matches(dto.getCurrentPassword(), user.getPassword())) {
            throw new BusinessException("Your current password is incorrect.");
        }
        if (!dto.getNewPassword().equals(dto.getConfirmNewPassword())) {
            throw new BusinessException("New password and confirmation do not match.");
        }
        if (passwordEncoder.matches(dto.getNewPassword(), user.getPassword())) {
            throw new BusinessException("New password must be different from your current password.");
        }
        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public List<User> searchUsers(Role role, String keyword) {
        String cleanKeyword = keyword == null ? null : keyword.trim();
        return userRepository.searchUsers(role, cleanKeyword);
    }

    @Transactional(readOnly = true)
    public List<User> getRecentUsers() {
        return userRepository.findTop5ByOrderByCreatedAtDesc();
    }

    /**
     * Enables or disables a bidder account. Administrators cannot disable themselves.
     */
    @Transactional
    public User toggleUserEnabled(Long targetUserId, Long currentAdminId) {
        if (targetUserId.equals(currentAdminId)) {
            throw new BusinessException("You cannot disable your own administrator account.");
        }
        User target = getById(targetUserId);
        target.setEnabled(!target.isEnabled());
        return userRepository.save(target);
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
