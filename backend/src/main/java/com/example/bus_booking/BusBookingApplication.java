package com.example.bus_booking;

import com.example.bus_booking.config.JwtProperties;
import com.example.bus_booking.config.NotificationProperties;
import com.example.bus_booking.config.WhatsAppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({JwtProperties.class, WhatsAppProperties.class, NotificationProperties.class})
public class BusBookingApplication {

	public static void main(String[] args) {
		SpringApplication.run(BusBookingApplication.class, args);
	}

}
