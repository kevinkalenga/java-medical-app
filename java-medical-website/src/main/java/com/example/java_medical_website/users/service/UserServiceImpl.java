package com.example.java_medical_website.users.service;

import com.example.java_medical_website.exceptions.NotFoundException;
import com.example.java_medical_website.notification.service.NotificationService;
import com.example.java_medical_website.res.Response;
import com.example.java_medical_website.users.dto.UpdatePasswordRequest;
import com.example.java_medical_website.users.dto.UserDTO;
import com.example.java_medical_website.users.entity.User;
import com.example.java_medical_website.users.repo.UserRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepo userRepo;
    private final ModelMapper modelMapper;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    @Override
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if(authentication == null) {
            throw new NotFoundException("User is not authenticated");
        }
        String email = authentication.getName();
        return userRepo.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User Not Found"));
    }

    @Override
    public Response<UserDTO> getMyUserDetails() {
        User user = getCurrentUser();

        UserDTO userDTO = modelMapper.map(user, UserDTO.class);

        return Response.<UserDTO>builder()
                .statusCode(200)
                .message("User details retrieved successfully.")
                .data(userDTO)
                .build();
    }

    @Override
    public Response<UserDTO> getMyUserById(Long userId) {
       User user = userRepo.findById(userId)
               .orElseThrow(() -> new NotFoundException("User not found with ID: " + userId));
       UserDTO userDTO = modelMapper.map(user, UserDTO.class);

       return Response.<UserDTO>builder()
               .statusCode(200)
               .message("User details retrieved successfully")
               .data(userDTO)
               .build();
    }

    @Override
    public Response<List<UserDTO>> getAllUsers() {
       List<UserDTO> userDTOS = userRepo.findAll().stream()
               .map(user -> modelMapper.map(user, UserDTO.class)).toList();
       return Response.<List<UserDTO>>builder()
               .statusCode(200)
               .message("All users retrieved successfully")
               .data(userDTOS)
               .build();
    }

    @Override
    public Response<?> updatePassword(UpdatePasswordRequest updatePasswordRequest) {
        return null;
    }

    @Override
    public Response<?> uploadProfilePicture(MultipartFile file) {
        return null;
    }
}