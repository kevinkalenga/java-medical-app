package com.example.java_medical_website;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
@RequiredArgsConstructor
public class JavaMedicalWebsiteApplication {

	public static void main(String[] args) {
		SpringApplication.run(JavaMedicalWebsiteApplication.class, args);
	}

}
