package com.example.java_medical_website.doctor.repo;

import com.example.java_medical_website.doctor.entity.Doctor;
import com.example.java_medical_website.enums.Specialization;
import com.example.java_medical_website.users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DoctorRepo extends JpaRepository<Doctor, Long> {
    //find the doctor of the user
    Optional<Doctor> findByUser(User user);

    List<Doctor> findBySpecialization(Specialization specialization);
}
