package com.example.java_medical_website.notification.service;

import com.example.java_medical_website.notification.dto.NotificationDTO;
import com.example.java_medical_website.users.entity.User;

public interface NotificationService {
    void sendEmail(NotificationDTO notificationDTO, User user);
}


