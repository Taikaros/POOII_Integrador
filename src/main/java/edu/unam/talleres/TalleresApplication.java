package edu.unam.talleres;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class TalleresApplication {

	public static void main(String[] args) {
		SpringApplication.run(TalleresApplication.class, args);
	}

	// ADR-009: el reloj de la aplicación se fija a la zona de la bedelía.
	@Bean
	public Clock reloj() {
		return Clock.system(ZoneId.of("America/Argentina/Buenos_Aires"));
	}

}
