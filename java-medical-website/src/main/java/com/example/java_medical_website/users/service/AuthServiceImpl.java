package com.example.java_medical_website.users.service;

import com.example.java_medical_website.doctor.entity.Doctor;
import com.example.java_medical_website.doctor.repo.DoctorRepo;
import com.example.java_medical_website.exceptions.BadRequestException;
import com.example.java_medical_website.exceptions.NotFoundException;
import com.example.java_medical_website.notification.dto.NotificationDTO;
import com.example.java_medical_website.notification.service.NotificationService;
import com.example.java_medical_website.patient.entity.Patient;
import com.example.java_medical_website.patient.repo.PatientRepo;
import com.example.java_medical_website.res.Response;
import com.example.java_medical_website.role.entity.Role;
import com.example.java_medical_website.role.repo.RoleRepo;
import com.example.java_medical_website.security.JwtService;
import com.example.java_medical_website.users.dto.LoginRequest;
import com.example.java_medical_website.users.dto.LoginResponse;
import com.example.java_medical_website.users.dto.RegistrationRequest;
import com.example.java_medical_website.users.dto.ResetPasswordRequest;
import com.example.java_medical_website.users.entity.PasswordResetCode;
import com.example.java_medical_website.users.entity.User;
import com.example.java_medical_website.users.repo.PasswordResetRepo;
import com.example.java_medical_website.users.repo.UserRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;


@Service
@Slf4j
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService{

    private final UserRepo userRepo;
    private final RoleRepo roleRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final NotificationService notificationService;

    private final PatientRepo patientRepo;
    private final DoctorRepo doctorRepo;

    private final CodeGenerator codeGenerator;
    private final PasswordResetRepo passwordResetRepo;

    @Value("${password.reset.link}")
    private String resetLink;

    @Value("${login.link}")
    private String loginLink;



    @Override
    public Response<String> register(RegistrationRequest request) {
        //1. Check if user already exists
        if(userRepo.findByEmail(request.getEmail()).isPresent()) {
            throw new BadRequestException("User with email already exists");
        }

        // Detemine the roles to assign. Default to Patient if none are provided
        List<String> requestedRoleNames = (request.getRoles() != null && !request.getRoles().isEmpty())
                ? request.getRoles().stream().map(String::toUpperCase).toList()
                : List.of("PATIENT");

        boolean isDoctor = requestedRoleNames.contains("DOCTOR");

        if(isDoctor && (request.getLicenseNumber() == null || request.getLicenseNumber().isBlank())) {
            throw new BadRequestException("License number required to register a doctor");
        }

        //2. Load and validate roles from the database
        List<Role> roles = requestedRoleNames.stream()
                .map(roleRepo::findByName)
                .flatMap(Optional::stream)
                .toList();

        if(roles.isEmpty()) {
            throw new NotFoundException("Registration failed: Requested roles were not found in the database.");
        }

        //3. Create and save new user entity
        User newUser = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .roles(roles)
                .build();

        User savedUser = userRepo.save(newUser);

        log.info("New user registered:{} with {} roles.", savedUser.getEmail(), roles.size());

        // 4. Process Profile Creation
        for(Role role : roles) {
            String roleName = role.getName();

            switch (roleName) {
                case "PATIENT":
                    creationPatientProfile(savedUser);
                    log.info("Patient profile created: {}", savedUser.getEmail());
                    break;
                case "DOCTOR":
                    creationDoctorProfile(request, savedUser);
                    log.info("Doctor profile created: {}", savedUser.getEmail());
                    break;
                case "ADMIN":

                    log.info("Admin role assigned to user: {}", savedUser.getEmail());
                    break;
                default:

                    log.warn("Assigned role '{}' has no corresponding profile creation logic.", roleName);
                    break;
            }
        }

        //5. Send welcome email out
        sendRegistrationEmail(request, savedUser);

        //6. Return success response
        return Response.<String>builder()
                .statusCode(200)
                .message("Registration successful. A welcome email has been sent to you.")
                .data(savedUser.getEmail())
                .build();
    }

    @Override
    public Response<LoginResponse> login(LoginRequest loginRequest) {
        String email = loginRequest.getEmail();
        String password = loginRequest.getPassword();

        User user = userRepo.findByEmail(email)
                .orElseThrow(()-> new NotFoundException("User Not Found"));

        if(!passwordEncoder.matches(password, user.getPassword())){
            throw new BadRequestException("Password doestn't match");
        }

        String token = jwtService.generateToken(user.getEmail());
        LoginResponse loginResponse = LoginResponse.builder()
                .roles(user.getRoles().stream().map(Role::getName).toList())
                .token(token)
                .build();

        return Response.<LoginResponse>builder()
                .statusCode(200)
                .message("Login Successful")
                .data(loginResponse)
                .build();
    }

    @Override
    @Transactional
    public Response<?> forgetPassword(String email) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(()-> new NotFoundException("User Not Found"));
        passwordResetRepo.deleteByUserId(user.getId());
        String code = codeGenerator.generateUniqueCode();

        PasswordResetCode resetCode = PasswordResetCode.builder()
                .user(user)
                .code(code)
                .expiryDate(calculateExpiryDate())
                .used(false)
                .build();

        passwordResetRepo.save(resetCode);

        //send email reset link out
        NotificationDTO passwordResetEmail = NotificationDTO.builder()
                .recipient(user.getEmail())
                .subject("Password Reset Code")
                .templateName("password-reset")
                .templateVariables(Map.of(
                        "name", user.getName(),
                        "resetLink", resetLink + code
                ))
                .build();
        notificationService.sendEmail(passwordResetEmail, user);

        return Response.builder()
                .statusCode(200)
                .message("Password reset code sent to your email")
                .build();
    }

    @Override
    @Transactional
    public Response<?> updatePasswordViaResetCode(ResetPasswordRequest resetPasswordRequest) {

        String code = resetPasswordRequest.getCode();
        String newPassword = resetPasswordRequest.getNewPassword();

        log.info("CODE IS: " + code);
        log.info("NEW PASSWORD IS: " + newPassword);

        //find and validate code
        PasswordResetCode resetCode = passwordResetRepo.findByCode(code)
                .orElseThrow(() -> new BadRequestException("Invalid reset code"));

        // Check expiration first
        if(resetCode.getExpiryDate().isBefore(LocalDateTime.now())) {
            passwordResetRepo.delete(resetCode); //clean up expired code
            throw new BadRequestException("Reset code has expired");
        }

        // update the password
        User user = resetCode.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepo.save(user);

        //Delete the code immediately after successful use
        passwordResetRepo.delete(resetCode);

        // Send password confirmation email
        NotificationDTO passwordResetEmail = NotificationDTO.builder()
                .recipient(user.getEmail())
                .subject("Password Updated Successfully")
                .templateName("password-update-confirmation")
                .templateVariables(Map.of(
                        "name", user.getName()
                ))
                .build();
        notificationService.sendEmail(passwordResetEmail, user);

        return Response.builder()
                .statusCode(200)
                .message("Password updated successfully")
                .build();
    }

    private void creationPatientProfile(User user){
        Patient patient = Patient.builder()
                .user(user)
                .build();
        patientRepo.save(patient);
        log.info("Patient profile created");
    }

    private void creationDoctorProfile(RegistrationRequest request, User user){
        Doctor doctor = Doctor.builder()
                .specialization(request.getSpecialization())
                .licenseNumber(request.getLicenseNumber())
                .user(user)
                .build();
        doctorRepo.save(doctor);
        log.info("Doctor profile created");
    }

    private void sendRegistrationEmail(RegistrationRequest request, User user){
        NotificationDTO welcomeEmail = NotificationDTO.builder()
                .recipient(user.getEmail())
                .subject("Welcome to DAT Health!")
                .templateName("welcome")
                .message("Thank you for registering your account is ready.")
                .templateVariables(Map.of(
                        "name", request.getName(),
                        "loginLink", loginLink
                ))
                .build();
        notificationService.sendEmail(welcomeEmail, user);
    }

    private LocalDateTime calculateExpiryDate(){
        return LocalDateTime.now().plusHours(5);
    }


}

