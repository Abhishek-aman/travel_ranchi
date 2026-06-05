package com.example.bus_booking.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.notifications")
public record NotificationProperties(
		boolean emailEnabled,
		String emailFrom,
		String supportPhone,
		String supportEmail,
		String brandName,
		String ticketSubjectPrefix) {

	public String emailFromOrDefault() {
		return hasText(emailFrom) ? emailFrom : "tickets@travelranchi.com";
	}

	public String supportPhoneOrDefault() {
		return hasText(supportPhone) ? supportPhone : "+91 00000 00000";
	}

	public String supportEmailOrDefault() {
		return hasText(supportEmail) ? supportEmail : "support@travelranchi.com";
	}

	public String brandNameOrDefault() {
		return hasText(brandName) ? brandName : "TravelRanchi";
	}

	public String ticketSubjectPrefixOrDefault() {
		return hasText(ticketSubjectPrefix) ? ticketSubjectPrefix : "Your TravelRanchi ticket";
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}
}
