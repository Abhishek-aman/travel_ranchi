package com.example.bus_booking.service.notification;

import com.example.bus_booking.config.NotificationProperties;
import com.example.bus_booking.domain.Booking;
import com.example.bus_booking.domain.Passenger;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailTicketNotificationService {

	private static final Logger log = LoggerFactory.getLogger(EmailTicketNotificationService.class);
	private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy");
	private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("hh:mm a");
	private static final ZoneId INDIA_ZONE = ZoneId.of("Asia/Kolkata");

	private final NotificationProperties properties;
	private final ObjectProvider<JavaMailSender> mailSenderProvider;

	public EmailTicketNotificationService(NotificationProperties properties,
			ObjectProvider<JavaMailSender> mailSenderProvider) {
		this.properties = properties;
		this.mailSenderProvider = mailSenderProvider;
	}

	public void sendTicketConfirmation(Booking booking, List<Passenger> passengers, byte[] pdfBytes) {
		if (!properties.emailEnabled()) {
			log.info("Email notifications disabled; skipping booking ref={}", booking.getBookingReference());
			return;
		}
		JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
		if (mailSender == null) {
			log.warn("Email notifications enabled but JavaMailSender is unavailable; skipping ref={}",
					booking.getBookingReference());
			return;
		}
		String recipient = booking.getBookedBy().getEmail();
		if (recipient == null || recipient.isBlank()) {
			log.warn("Booking ref={} has no customer email; skipping ticket email", booking.getBookingReference());
			return;
		}

		try {
			MimeMessage message = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
			helper.setFrom(properties.emailFromOrDefault());
			helper.setTo(recipient);
			helper.setSubject(properties.ticketSubjectPrefixOrDefault() + " - " + booking.getBookingReference());
			helper.setText(emailText(booking, passengers), false);
			if (pdfBytes != null && pdfBytes.length > 0) {
				helper.addAttachment(ticketFileName(booking), new ByteArrayResource(pdfBytes), "application/pdf");
			}
			mailSender.send(message);
			log.info("Ticket email sent to={} ref={}", recipient, booking.getBookingReference());
		} catch (MessagingException | RuntimeException ex) {
			log.error("Ticket email failed for ref={} to={}: {}", booking.getBookingReference(), recipient,
					ex.getMessage());
		}
	}

	private String emailText(Booking booking, List<Passenger> passengers) {
		String passengerNames = passengers.stream().map(Passenger::getFullName).collect(Collectors.joining(", "));
		String seatLabels = passengers.stream().map(p -> p.getTripSeat().getSeatLabel()).collect(Collectors.joining(", "));
		String route = booking.getTrip().getRoute().getOriginCity() + " to "
				+ booking.getTrip().getRoute().getDestinationCity();
		String travelDate = booking.getTrip().getTripDate().format(DATE_FORMATTER);
		String departureTime = booking.getTrip().getDepartureAt().atZone(INDIA_ZONE).format(TIME_FORMATTER);

		return """
				Dear %s,

				Your %s bus ticket is confirmed.

				Booking ID: %s
				Route: %s
				Travel date: %s
				Departure: %s
				Seats: %s

				Your e-ticket PDF is attached. Please carry a valid ID and show the QR code or booking ID while boarding.

				Need help? Call %s or email %s.

				Have a safe and comfortable journey.
				Team %s
				""".formatted(
				passengerNames,
				properties.brandNameOrDefault(),
				booking.getBookingReference(),
				route,
				travelDate,
				departureTime,
				seatLabels,
				properties.supportPhoneOrDefault(),
				properties.supportEmailOrDefault(),
				properties.brandNameOrDefault());
	}

	private String ticketFileName(Booking booking) {
		return "TravelRanchi-ticket-" + booking.getBookingReference() + ".pdf";
	}
}
