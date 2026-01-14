package com.ife.filestorage.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ife.filestorage.model.Users;

public interface UserRepo extends JpaRepository<Users, Long> {
    
    
    
    Optional<Users> findByEmail(String email);
    
    boolean existsByEmail(String email);

}
