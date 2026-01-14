package com.ife.filestorage.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ife.filestorage.dto.RegisterRequest;
import com.ife.filestorage.model.Users;
import com.ife.filestorage.repository.UserRepo;

@RestController
@RequestMapping("/api/user")
public class UserController {
    @Autowired
    private UserRepo userRepo;


    @GetMapping("/me")
    public Object getUserDetails(Authentication auth) {
        Users user = (Users) auth.getPrincipal();
        return Map.of(
            "error", false,
            "message", "User details fetched successfully",
            "data", Map.of(
                "id", user.getId(),
                "firstName", user.getFirstName(),
                "lastName", user.getLastName(),
                "email", user.getEmail(),
                "phoneNumber", user.getPhoneNumber(),
                "role", user.getRole(),
                "createdAt", user.getCreatedAt()
            )
        );
    }

    @GetMapping("/all")
    public Object getAllUsers(Authentication auth) {
        Users user = (Users) auth.getPrincipal();
        if(!user.getRole().equals("ADMIN")) {
            return Map.of(
                "error", true,
                "message", "Access denied",
                "data", null
            );
        }

        return Map.of(
            "error", false,
            "message", "Users fetched successfully",
            "data", userRepo.findAll()
        );
    }

    @PutMapping("/edit")
    public Object editUserDetails(Authentication auth, @RequestBody RegisterRequest request) {
        Users user = (Users) auth.getPrincipal();
        Users existingUser = userRepo.findById(user.getId()).orElse(null);
        if(existingUser == null) {
            return Map.of(
                "error", true,
                "message", "User not found",
                "data", null
            );
        }

        // Update fields if they are provided in the request
        if(request.getFirstName() != null) existingUser.setFirstName(request.getFirstName());
        if(request.getLastName() != null) existingUser.setLastName(request.getLastName());
        if(request.getPhoneNumber() != null) existingUser.setPhoneNumber(request.getPhoneNumber());
        // Note: Email and password updates should be handled separately for security reasons

        userRepo.save(existingUser);

        return Map.of(
            "error", false,
            "message", "User details updated successfully",
            "data", Map.of(
                "id", existingUser.getId(),
                "firstName", existingUser.getFirstName(),
                "lastName", existingUser.getLastName(),
                "email", existingUser.getEmail(),
                "phoneNumber", existingUser.getPhoneNumber(),
                "role", existingUser.getRole(),
                "createdAt", existingUser.getCreatedAt()
            )
        );
        
    }

    @DeleteMapping("/{id}/delete")
    public Object deleteUser(Authentication auth, @PathVariable("id") Long id) {
        Users user = (Users) auth.getPrincipal();
        if(!user.getRole().equals("ADMIN")) {
            return Map.of(
                "error", true,
                "message", "Access denied",
                "data", null
            );
        }

        Users existingUser = userRepo.findById(id).orElse(null);
        if(existingUser == null) {
            return Map.of(
                "error", true,
                "message", "User not found",
                "data", null
            );
        }

        userRepo.delete(existingUser);

        return Map.of(
            "error", false,
            "message", "User deleted successfully"
        );
    }
        
    

}
