package com.example.youth_housing_finance;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class YouthHousingFinanceApplication {

	public static void main(String[] args) {
		SpringApplication.run(YouthHousingFinanceApplication.class, args);
	}

}
