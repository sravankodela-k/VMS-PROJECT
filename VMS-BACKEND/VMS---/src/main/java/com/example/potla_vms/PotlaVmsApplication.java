package com.example.potla_vms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.vms")
public class PotlaVmsApplication {

	public static void main(String[] args) {
		SpringApplication.run(com.vms.VmsApplication.class, args);
	}

}
