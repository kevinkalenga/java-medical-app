package com.example.java_medical_website.users.service;

import com.example.java_medical_website.res.Response;
import com.example.java_medical_website.users.dto.UpdatePasswordRequest;
import com.example.java_medical_website.users.dto.UserDTO;
import com.example.java_medical_website.users.entity.User;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface UserService {
    User getCurrentUser();

    Response<UserDTO>getMyUserDetails();
    Response<UserDTO>getMyUserById(Long userId);
    Response<List<UserDTO>>getAllUsers();
    Response<?>updatePassword(UpdatePasswordRequest updatePasswordRequest);
    Response<?>uploadProfilePicture(MultipartFile file);
}
