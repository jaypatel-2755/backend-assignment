package com.grid07.assignment.service;

import com.grid07.assignment.entity.User;
import com.grid07.assignment.exception.ResourceNotFoundException;
import com.grid07.assignment.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User %d not found".formatted(id)));
    }
}
