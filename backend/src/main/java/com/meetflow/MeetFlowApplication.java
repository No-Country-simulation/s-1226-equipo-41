package com.meetflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MeetFlowApplication {

	public static void main(String[] args) {
		SpringApplication.run(MeetFlowApplication.class, args);
	}

}
