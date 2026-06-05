package com.example.bus_booking.service;

import com.example.bus_booking.config.JwtProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Service;

@Service
public class TicketAccessTokenService {

	private static final String HMAC_ALGORITHM = "HmacSHA256";

	private final JwtProperties jwtProperties;

	public TicketAccessTokenService(JwtProperties jwtProperties) {
		this.jwtProperties = jwtProperties;
	}

	public String tokenFor(String bookingReference) {
		if (bookingReference == null || bookingReference.isBlank()) {
			throw new IllegalArgumentException("Booking reference is required");
		}
		return sign(bookingReference);
	}

	public boolean isValid(String bookingReference, String token) {
		if (bookingReference == null || bookingReference.isBlank() || token == null || token.isBlank()) {
			return false;
		}
		byte[] expected = tokenFor(bookingReference).getBytes(StandardCharsets.UTF_8);
		byte[] actual = token.getBytes(StandardCharsets.UTF_8);
		return MessageDigest.isEqual(expected, actual);
	}

	private String sign(String bookingReference) {
		try {
			Mac mac = Mac.getInstance(HMAC_ALGORITHM);
			mac.init(new SecretKeySpec(jwtProperties.secret().getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
			return Base64.getUrlEncoder().withoutPadding()
					.encodeToString(mac.doFinal(bookingReference.getBytes(StandardCharsets.UTF_8)));
		} catch (Exception e) {
			throw new IllegalStateException("Could not create ticket access token", e);
		}
	}
}
