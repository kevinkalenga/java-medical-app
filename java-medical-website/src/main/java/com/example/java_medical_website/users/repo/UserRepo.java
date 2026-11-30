package com.example.java_medical_website.users.repo;

import com.example.java_medical_website.users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepo extends JpaRepository<User, Long> {
    //Find the user by email
    Optional<User> findByEmail(String email);
}
