package com.example.java_medical_website.patient.repo;

import com.example.java_medical_website.patient.entity.Patient;
import com.example.java_medical_website.users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PatientRepo extends JpaRepository<Patient, Long> {
    Optional<Patient> findByUser(User user);
}
