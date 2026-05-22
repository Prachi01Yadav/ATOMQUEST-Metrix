package com.atomquest.portal.service;

import com.atomquest.portal.dto.user.UserCreateRequest;
import com.atomquest.portal.dto.user.UserResponse;
import com.atomquest.portal.dto.user.UserUpdateRequest;
import com.atomquest.portal.exception.ApiException;
import com.atomquest.portal.mapper.UserMapper;
import com.atomquest.portal.model.User;
import com.atomquest.portal.model.enums.Role;
import com.atomquest.portal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers(Role roleFilter) {
        List<User> users = roleFilter == null
                ? userRepository.findAll()
                : userRepository.findByRole(roleFilter);
        return users.stream().map(UserMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(UUID id) {
        return UserMapper.toResponse(findUser(id));
    }

    public UserResponse createUser(UserCreateRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Email already registered");
        }
        User user = User.builder()
                .email(request.email())
                .hashedPassword(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .role(request.role())
                .department(request.department())
                .build();
        if (request.managerId() != null) {
            user.setManager(findUser(request.managerId()));
        }
        return UserMapper.toResponse(userRepository.save(user));
    }

    public UserResponse updateUser(UUID id, UserUpdateRequest request) {
        User user = findUser(id);
        if (request.fullName() != null) {
            user.setFullName(request.fullName());
        }
        if (request.role() != null) {
            user.setRole(request.role());
        }
        if (request.department() != null) {
            user.setDepartment(request.department());
        }
        if (request.managerId() != null) {
            user.setManager(request.managerId().equals(id) ? null : findUser(request.managerId()));
        }
        return UserMapper.toResponse(userRepository.save(user));
    }

    public void deleteUser(UUID id) {
        if (!userRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "User not found");
        }
        userRepository.deleteById(id);
    }

    private User findUser(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
