package com.example.java_medical_website.users.service;

import com.example.java_medical_website.res.Response;
import com.example.java_medical_website.users.dto.LoginRequest;
import com.example.java_medical_website.users.dto.LoginResponse;
import com.example.java_medical_website.users.dto.RegistrationRequest;
import com.example.java_medical_website.users.dto.ResetPasswordRequest;

public interface AuthService {
    Response<String> register(RegistrationRequest request);
    Response<LoginResponse> login(LoginRequest loginRequest);

    Response<?> forgetPassword(String email);

    Response<?> updatePasswordViaResetCode(ResetPasswordRequest resetPasswordRequest);

}
