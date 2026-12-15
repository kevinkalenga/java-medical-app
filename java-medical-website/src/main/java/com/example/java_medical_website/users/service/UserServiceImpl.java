package com.example.java_medical_website.users.service;

import com.example.java_medical_website.exceptions.BadRequestException;
import com.example.java_medical_website.exceptions.NotFoundException;
import com.example.java_medical_website.notification.dto.NotificationDTO;
import com.example.java_medical_website.notification.service.NotificationService;
import com.example.java_medical_website.res.Response;
import com.example.java_medical_website.users.dto.UpdatePasswordRequest;
import com.example.java_medical_website.users.dto.UserDTO;
import com.example.java_medical_website.users.entity.User;
import com.example.java_medical_website.users.repo.UserRepo;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepo userRepo;
    private final ModelMapper modelMapper;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    //backend location for saving images
    private final String uploadDir = "uploads/profile-pictures/";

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
        User  user = getCurrentUser();

        String newPassword = updatePasswordRequest.getNewPassword();
        String oldPassword = updatePasswordRequest.getOldPassword();

        if(oldPassword == null || newPassword == null) {
            throw new BadRequestException("Old and New Password Required");
        }
        //validate the old password
        if(passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BadRequestException("Old Password not Correct");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepo.save(user);

        // Send password change confirmation email

        NotificationDTO notificationDTO = NotificationDTO.builder()
                .recipient(user.getEmail())
                .subject("Your Password Was Successfully Changed")
                .templateName("password-change")
                .templateVariables(Map.of(
                        "name", user.getName()
                ))
                .build();
        notificationService.sendEmail(notificationDTO, user);

        return Response.builder()
                .statusCode(200)
                .message("Password Changed Successfully")
                .build();
    }

    @Override
    public Response<?> uploadProfilePicture(MultipartFile file) {
        User user = getCurrentUser();

        try {
            Path uploadPath = Paths.get(uploadDir);

            if(!Files.exists(uploadPath)){
                Files.createDirectories(uploadPath);
            }
            if(user.getProfilePictureUrl() != null && !user.getProfilePictureUrl().isEmpty()){
                Path oldFile = Paths.get(user.getProfilePictureUrl());
                if(Files.exists(oldFile)){
                    Files.delete(oldFile);
                }
            }

            //Generate a unique file name to avoid conflicts
            String originalFileName = file.getOriginalFilename();
            String fileExtension = "";
            if(originalFileName != null && originalFileName.contains(".")) {
                fileExtension = originalFileName.substring(originalFileName.lastIndexOf("."));
            }
            String newFileName = UUID.randomUUID() + fileExtension;
            Path filePath = uploadPath.resolve(newFileName);

            Files.copy(file.getInputStream(), filePath);
            String fileUrl = uploadDir + newFileName;

            user.setProfilePictureUrl(fileUrl);
            userRepo.save(user);

            return Response.builder()
                    .statusCode(HttpStatus.OK.value())
                    .message("Profile picture uploaded Successfully")
                    .data(fileUrl)
                    .build();


        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
    }
}