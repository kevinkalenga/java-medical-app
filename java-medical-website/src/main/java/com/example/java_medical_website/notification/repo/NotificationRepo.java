package com.example.java_medical_website.notification.repo;

import com.example.java_medical_website.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepo extends JpaRepository<Notification, Long> {
}
