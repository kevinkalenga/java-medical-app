package com.example.java_medical_website;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.CommandLineRunner;
import com.example.java_medical_website.notification.dto.NotificationDTO;
import com.example.java_medical_website.notification.service.NotificationService;
import com.example.java_medical_website.users.entity.User;

@SpringBootApplication
@EnableAsync
@RequiredArgsConstructor
public class JavaMedicalWebsiteApplication {

	private final NotificationService notificationService;

	public static void main(String[] args) {
		SpringApplication.run(JavaMedicalWebsiteApplication.class, args);
	}


	@Bean
	CommandLineRunner runner(){
        return args -> {
        NotificationDTO notificationDTO = NotificationDTO.builder()
        .recipient("kevinkalenga10@gmail.com")
        .subject("Testing Email")
        .message("Hey, this is a test mail")
        .build();
        notificationService.sendEmail(notificationDTO, new User());
        };
	}

}
