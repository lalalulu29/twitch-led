package ru.kirill98.twitch_led;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableConfigurationProperties
@SpringBootApplication
@EnableScheduling
public class TwitchLedApplication {

	public static void main(String[] args) {
		SpringApplication.run(TwitchLedApplication.class, args);
	}

}
