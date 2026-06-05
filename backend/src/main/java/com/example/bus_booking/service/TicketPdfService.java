package com.example.bus_booking.service;

import com.example.bus_booking.domain.Booking;
import com.example.bus_booking.domain.Passenger;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Service;

@Service
public class TicketPdfService {

	private static final Color BRAND_GREEN = new Color(20, 132, 79);
	private static final Color BRAND_DARK = new Color(23, 37, 84);
	private static final Color BRAND_LIGHT = new Color(236, 253, 245);
	private static final Color BORDER = new Color(209, 213, 219);
	private static final Color MUTED = new Color(75, 85, 99);
	private static final ZoneId INDIA_ZONE = ZoneId.of("Asia/Kolkata");
	private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy");
	private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("hh:mm a");

	private final QrCodeService qrCodeService;

	public TicketPdfService(QrCodeService qrCodeService) {
		this.qrCodeService = qrCodeService;
	}

	public byte[] buildTicketPdf(Booking booking, List<Passenger> passengers) {
		try {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
			PdfWriter.getInstance(doc, out);
			doc.open();

			addHeader(doc, booking);
			addTripSummary(doc, booking, passengers);
			addPassengerTable(doc, passengers);
			addQrSection(doc, passengers);
			addFooter(doc);

			doc.close();
			return out.toByteArray();
		} catch (Exception e) {
			throw new IllegalStateException("PDF generation failed", e);
		}
	}

	private void addHeader(Document doc, Booking booking) throws Exception {
		PdfPTable header = new PdfPTable(new float[] { 2.2f, 1f });
		header.setWidthPercentage(100);
		header.setSpacingAfter(18);

		PdfPCell brandCell = cell();
		brandCell.setBackgroundColor(BRAND_DARK);
		brandCell.setPadding(18);
		Paragraph brand = new Paragraph("TravelRanchi", font(24, Font.BOLD, Color.WHITE));
		brand.add(new Chunk("\nComfortable bus journeys from Ranchi", font(10, Font.NORMAL, new Color(219, 234, 254))));
		brandCell.addElement(brand);

		PdfPCell statusCell = cell();
		statusCell.setBackgroundColor(BRAND_GREEN);
		statusCell.setPadding(18);
		statusCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
		statusCell.addElement(right("CONFIRMED", font(16, Font.BOLD, Color.WHITE)));
		statusCell.addElement(right("Booking ID", font(9, Font.NORMAL, Color.WHITE)));
		statusCell.addElement(right(booking.getBookingReference(), font(13, Font.BOLD, Color.WHITE)));

		header.addCell(brandCell);
		header.addCell(statusCell);
		doc.add(header);
	}

	private void addTripSummary(Document doc, Booking booking, List<Passenger> passengers) throws Exception {
		String origin = booking.getTrip().getRoute().getOriginCity();
		String destination = booking.getTrip().getRoute().getDestinationCity();
		String date = booking.getTrip().getTripDate().format(DATE_FORMATTER);
		String departure = booking.getTrip().getDepartureAt().atZone(INDIA_ZONE).format(TIME_FORMATTER);
		String arrival = booking.getTrip().getArrivalAt() == null
				? "To be shared"
				: booking.getTrip().getArrivalAt().atZone(INDIA_ZONE).format(TIME_FORMATTER);

		PdfPTable summary = new PdfPTable(new float[] { 1.1f, 0.25f, 1.1f });
		summary.setWidthPercentage(100);
		summary.setSpacingAfter(12);

		PdfPCell from = panel();
		from.addElement(label("FROM"));
		from.addElement(new Paragraph(origin, font(22, Font.BOLD, BRAND_DARK)));
		from.addElement(new Paragraph("Departure " + departure, font(11, Font.NORMAL, MUTED)));

		PdfPCell arrow = panel();
		arrow.setHorizontalAlignment(Element.ALIGN_CENTER);
		arrow.setVerticalAlignment(Element.ALIGN_MIDDLE);
		arrow.addElement(center("TO", font(10, Font.BOLD, BRAND_GREEN)));

		PdfPCell to = panel();
		to.addElement(label("TO"));
		to.addElement(new Paragraph(destination, font(22, Font.BOLD, BRAND_DARK)));
		to.addElement(new Paragraph("Arrival " + arrival, font(11, Font.NORMAL, MUTED)));

		summary.addCell(from);
		summary.addCell(arrow);
		summary.addCell(to);
		doc.add(summary);

		PdfPTable details = new PdfPTable(4);
		details.setWidthPercentage(100);
		details.setSpacingAfter(18);
		addDetail(details, "Travel date", date);
		addDetail(details, "Bus type", booking.getTrip().getBus().getBusType().name().replace('_', ' '));
		addDetail(details, "Seats", seatLabels(passengers));
		addDetail(details, "Fare paid", formatMoney(booking.getTotalAmount()));
		doc.add(details);
	}

	private void addPassengerTable(Document doc, List<Passenger> passengers) throws Exception {
		Paragraph heading = new Paragraph("Passenger details", font(14, Font.BOLD, BRAND_DARK));
		heading.setSpacingAfter(8);
		doc.add(heading);

		PdfPTable table = new PdfPTable(new float[] { 0.5f, 2.2f, 1f, 1.5f });
		table.setWidthPercentage(100);
		table.setSpacingAfter(16);
		addHeaderCell(table, "#");
		addHeaderCell(table, "Passenger");
		addHeaderCell(table, "Seat");
		addHeaderCell(table, "Boarding");
		for (int i = 0; i < passengers.size(); i++) {
			Passenger passenger = passengers.get(i);
			addBodyCell(table, String.valueOf(i + 1));
			addBodyCell(table, passenger.getFullName());
			addBodyCell(table, passenger.getTripSeat().getSeatLabel());
			addBodyCell(table, "Not boarded");
		}
		doc.add(table);
	}

	private void addQrSection(Document doc, List<Passenger> passengers) throws Exception {
		Paragraph heading = new Paragraph("Boarding QR", font(14, Font.BOLD, BRAND_DARK));
		heading.setSpacingAfter(8);
		doc.add(heading);

		PdfPTable qrTable = new PdfPTable(2);
		qrTable.setWidthPercentage(100);
		qrTable.setSpacingAfter(16);
		for (Passenger passenger : passengers) {
			PdfPCell qrCell = panel();
			qrCell.addElement(new Paragraph(passenger.getFullName(), font(11, Font.BOLD, BRAND_DARK)));
			qrCell.addElement(new Paragraph("Seat " + passenger.getTripSeat().getSeatLabel(), font(10, Font.NORMAL, MUTED)));

			BufferedImage qr = qrCodeService.encodePng(passenger.getVerificationToken(), 150);
			ByteArrayOutputStream png = new ByteArrayOutputStream();
			ImageIO.write(qr, "png", png);
			Image img = Image.getInstance(png.toByteArray());
			img.scaleToFit(110, 110);
			img.setAlignment(Element.ALIGN_CENTER);
			qrCell.addElement(img);
			qrTable.addCell(qrCell);
		}
		if (passengers.size() % 2 != 0) {
			qrTable.addCell(panel());
		}
		doc.add(qrTable);
	}

	private void addFooter(Document doc) throws Exception {
		PdfPTable footer = new PdfPTable(1);
		footer.setWidthPercentage(100);
		PdfPCell note = cell();
		note.setBorder(Rectangle.TOP);
		note.setBorderColor(BORDER);
		note.setPaddingTop(12);
		note.addElement(new Paragraph("Please reach the boarding point at least 30 minutes before departure.",
				font(10, Font.BOLD, BRAND_DARK)));
		note.addElement(new Paragraph(
				"Carry a valid government ID. This ticket is valid only for the passengers, seats, and travel date shown above. For help, contact TravelRanchi support.",
				font(9, Font.NORMAL, MUTED)));
		footer.addCell(note);
		doc.add(footer);
	}

	private void addDetail(PdfPTable table, String label, String value) {
		PdfPCell detail = panel();
		detail.addElement(label(label.toUpperCase(Locale.ROOT)));
		detail.addElement(new Paragraph(value, font(11, Font.BOLD, BRAND_DARK)));
		table.addCell(detail);
	}

	private void addHeaderCell(PdfPTable table, String text) {
		PdfPCell cell = new PdfPCell(new Phrase(text, font(10, Font.BOLD, Color.WHITE)));
		cell.setBackgroundColor(BRAND_GREEN);
		cell.setBorderColor(BRAND_GREEN);
		cell.setPadding(8);
		table.addCell(cell);
	}

	private void addBodyCell(PdfPTable table, String text) {
		PdfPCell cell = new PdfPCell(new Phrase(text, font(10, Font.NORMAL, BRAND_DARK)));
		cell.setBorderColor(BORDER);
		cell.setPadding(8);
		table.addCell(cell);
	}

	private PdfPCell cell() {
		PdfPCell cell = new PdfPCell();
		cell.setBorder(Rectangle.NO_BORDER);
		return cell;
	}

	private PdfPCell panel() {
		PdfPCell cell = new PdfPCell();
		cell.setBorder(Rectangle.BOX);
		cell.setBorderColor(BORDER);
		cell.setBackgroundColor(BRAND_LIGHT);
		cell.setPadding(10);
		return cell;
	}

	private Paragraph label(String text) {
		Paragraph p = new Paragraph(text, font(8, Font.BOLD, BRAND_GREEN));
		p.setSpacingAfter(4);
		return p;
	}

	private Paragraph right(String text, Font font) {
		Paragraph p = new Paragraph(text, font);
		p.setAlignment(Element.ALIGN_RIGHT);
		return p;
	}

	private Paragraph center(String text, Font font) {
		Paragraph p = new Paragraph(text, font);
		p.setAlignment(Element.ALIGN_CENTER);
		return p;
	}

	private Font font(int size, int style, Color color) {
		return new Font(Font.HELVETICA, size, style, color);
	}

	private String seatLabels(List<Passenger> passengers) {
		return passengers.stream().map(p -> p.getTripSeat().getSeatLabel()).reduce((a, b) -> a + ", " + b).orElse("-");
	}

	private String formatMoney(BigDecimal amount) {
		return NumberFormat.getCurrencyInstance(new Locale("en", "IN")).format(amount);
	}
}
