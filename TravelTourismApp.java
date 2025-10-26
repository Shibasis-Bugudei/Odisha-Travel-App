import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/*
 Command-line Travel & Tourism App (Odisha-focused)
 Single-file Java program. Compile and run with:
 javac TravelTourismApp.java
 java TravelTourismApp

 Features:
 - Browse Odisha destinations (Puri, Konark, Chilika Lake, Bhubaneswar, Daringbadi)
 - View destination details
 - Search destinations
 - Make bookings (hotel + transport)
 - Generate booking proof (saved to file)
 - Simple in-memory datastore (no DB required)
*/

public class TravelTourismApp {
    private static final Scanner sc = new Scanner(System.in);
    private static final DataStore store = new DataStore();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static void main(String[] args) {
        seedData();
        greet();
        mainMenuLoop();
        sc.close();
    }

    private static void greet() {
        System.out.println("========================================");
        System.out.println("  WELCOME TO 'EXPLORE ODISHA' TRAVEL APP");
        System.out.println("========================================");
        System.out.println("Plan trips, view places and create bookings inside Odisha.\n");
    }

    private static void mainMenuLoop() {
        boolean running = true;
        while (running) {
            System.out.println("Main Menu - choose an option:");
            System.out.println("1. Browse destinations");
            System.out.println("2. Search destination");
            System.out.println("3. My bookings");
            System.out.println("4. Create booking");
            System.out.println("5. Save sample itinerary to file");
            System.out.println("0. Exit");
            System.out.print("Enter choice: ");
            String choice = sc.nextLine().trim();
            switch (choice) {
                case "1": showAllDestinations(); break;
                case "2": searchDestination(); break;
                case "3": listBookings(); break;
                case "4": createBookingFlow(); break;
                case "5": saveSampleItinerary(); break;
                case "0": running = false; break;
                default: System.out.println("Invalid choice, try again.\n");
            }
        }
        System.out.println("Thank you for using Explore Odisha. Goodbye!");
    }

    private static void showAllDestinations() {
        System.out.println("\n--- Destinations in Odisha ---");
        int i = 1;
        for (Destination d : store.getDestinations()) {
            System.out.printf("%d) %s - %s\n", i++, d.getName(), d.getShortDescription());
        }
        System.out.println("Enter destination number to see details or press ENTER to go back.");
        System.out.print("Choice: ");
        String in = sc.nextLine().trim();
        if (!in.isEmpty()) {
            try {
                int idx = Integer.parseInt(in) - 1;
                if (idx >= 0 && idx < store.getDestinations().size()) {
                    showDestinationDetails(store.getDestinations().get(idx));
                } else {
                    System.out.println("Invalid number.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Not a number.");
            }
        }
        System.out.println();
    }

    private static void showDestinationDetails(Destination d) {
        System.out.println("\n--- " + d.getName() + " ---");
        System.out.println(d.getLongDescription());
        System.out.println("Must-see: " + String.join(", ", d.getHighlights()));
        System.out.println("Approx. recommended stay: " + d.getRecommendedDays() + " day(s)");
        System.out.println();
    }

    private static void searchDestination() {
        System.out.print("Enter search term (name or keyword): ");
        String term = sc.nextLine().trim().toLowerCase();
        List<Destination> results = new ArrayList<>();
        for (Destination d : store.getDestinations()) {
            if (d.getName().toLowerCase().contains(term) || d.getLongDescription().toLowerCase().contains(term)) {
                results.add(d);
            }
        }
        if (results.isEmpty()) {
            System.out.println("No destinations found matching '" + term + "'.\n");
            return;
        }
        System.out.println("Found " + results.size() + " result(s):");
        for (int i = 0; i < results.size(); i++) {
            System.out.printf("%d) %s - %s\n", i + 1, results.get(i).getName(), results.get(i).getShortDescription());
        }
        System.out.println();
    }

    private static void listBookings() {
        List<Booking> bookings = store.getBookings();
        if (bookings.isEmpty()) {
            System.out.println("You have no bookings yet.\n");
            return;
        }
        System.out.println("Your Bookings:");
        for (Booking b : bookings) {
            System.out.println(b.brief());
        }
        System.out.println("Enter booking ID to view proof or press ENTER to go back.");
        System.out.print("Booking ID: ");
        String id = sc.nextLine().trim();
        if (!id.isEmpty()) {
            Booking b = store.findBookingById(id);
            if (b != null) {
                System.out.println(b.full());
            } else {
                System.out.println("Booking not found.");
            }
        }
        System.out.println();
    }

    private static void createBookingFlow() {
        System.out.println("\n--- Create Booking ---");
        System.out.print("Enter your full name: ");
        String customerName = sc.nextLine().trim();
        if (customerName.isEmpty()) {
            System.out.println("Name cannot be empty. Cancelling booking.\n");
            return;
        }

        // Choose destination
        System.out.println("Select destination:");
        for (int i = 0; i < store.getDestinations().size(); i++) {
            System.out.printf("%d) %s\n", i + 1, store.getDestinations().get(i).getName());
        }
        System.out.print("Destination number: ");
        int didx = readIntInRange(1, store.getDestinations().size()) - 1;
        Destination dest = store.getDestinations().get(didx);

        // Dates
        System.out.print("Enter check-in date (yyyy-mm-dd): ");
        LocalDate checkIn = readDate();
        System.out.print("Enter check-out date (yyyy-mm-dd): ");
        LocalDate checkOut = readDate();
        if (!checkOut.isAfter(checkIn)) {
            System.out.println("Check-out must be after check-in. Cancelling booking.\n");
            return;
        }
        long nights = java.time.temporal.ChronoUnit.DAYS.between(checkIn, checkOut);

        // Choose hotel
        System.out.println("Available hotels for " + dest.getName() + ":");
        List<Hotel> hotels = store.getHotelsForDestination(dest.getName());
        for (int i = 0; i < hotels.size(); i++) {
            Hotel h = hotels.get(i);
            System.out.printf("%d) %s (Rating: %.1f) - Rs %.2f per night\n", i + 1, h.getName(), h.getRating(), h.getPricePerNight());
        }
        System.out.print("Choose hotel number: ");
        int hidx = readIntInRange(1, hotels.size()) - 1;
        Hotel hotel = hotels.get(hidx);

        // Transport
        System.out.println("Transport options:");
        List<Transport> transports = store.getTransports();
        for (int i = 0; i < transports.size(); i++) {
            Transport t = transports.get(i);
            System.out.printf("%d) %s - Rs %.2f\n", i + 1, t.getName(), t.getPrice());
        }
        System.out.print("Choose transport number: ");
        int tidx = readIntInRange(1, transports.size()) - 1;
        Transport transport = transports.get(tidx);

        double price = nights * hotel.getPricePerNight() + transport.getPrice();

        System.out.println("\nBooking summary:");
        System.out.println("Name: " + customerName);
        System.out.println("Destination: " + dest.getName());
        System.out.println("Stay: " + checkIn.format(DATE_FMT) + " to " + checkOut.format(DATE_FMT) + " (" + nights + " nights)");
        System.out.println("Hotel: " + hotel.getName());
        System.out.println("Transport: " + transport.getName());
        System.out.printf("Total price: Rs %.2f\n", price);

        System.out.print("Confirm booking? (yes/no): ");
        String confirm = sc.nextLine().trim().toLowerCase();
        if (!confirm.equals("yes") && !confirm.equals("y")) {
            System.out.println("Booking cancelled.\n");
            return;
        }

        // Simulate payment
        if (!simulatePayment(price)) {
            System.out.println("Payment failed. Cancelling booking.\n");
            return;
        }

        // Create booking
        Booking b = new Booking(customerName, dest, checkIn, checkOut, hotel, transport, price);
        store.addBooking(b);
        System.out.println("Booking confirmed! Your booking ID: " + b.getId());

        // Save proof
        try {
            saveBookingProofToFile(b);
            System.out.println("Booking proof saved to file: booking_" + b.getId() + ".txt\n");
        } catch (IOException e) {
            System.out.println("Warning: Could not save booking proof to file: " + e.getMessage() + "\n");
        }
    }

    private static void saveSampleItinerary() {
        String sample = "Sample 5-day Odia Cultural Itinerary:\n"
                + "Day 1: Arrive Bhubaneswar, visit Lingaraja Temple and local markets.\n"
                + "Day 2: Drive to Konark, visit Sun Temple and Konark Museum.\n"
                + "Day 3: Head to Puri, beach and Jagannath Temple (outside view).\n"
                + "Day 4: Early morning to Chilika Lake for a boat ride and birdwatching.\n"
                + "Day 5: Return to Bhubaneswar, shopping and depart.\n";
        System.out.print("Enter filename to save sample itinerary (or press ENTER for 'itinerary.txt'): ");
        String fname = sc.nextLine().trim();
        if (fname.isEmpty()) fname = "itinerary.txt";
        try (FileWriter fw = new FileWriter(fname)) {
            fw.write(sample);
            System.out.println("Saved itinerary to " + fname + "\n");
        } catch (IOException e) {
            System.out.println("Failed to save itinerary: " + e.getMessage() + "\n");
        }
    }

    private static boolean simulatePayment(double amount) {
        System.out.printf("Proceed to payment of Rs %.2f (enter 'pay' to simulate): ", amount);
        String p = sc.nextLine().trim().toLowerCase();
        if (p.equals("pay")) {
            System.out.println("Payment successful.\n");
            return true;
        }
        return false;
    }

    private static void saveBookingProofToFile(Booking b) throws IOException {
        String filename = "booking_" + b.getId() + ".txt";
        try (FileWriter fw = new FileWriter(filename)) {
            fw.write(b.full());
        }
    }

    private static int readIntInRange(int min, int max) {
        while (true) {
            String in = sc.nextLine().trim();
            try {
                int val = Integer.parseInt(in);
                if (val >= min && val <= max) return val;
            } catch (NumberFormatException ignored) {}
            System.out.print("Please enter a number between " + min + " and " + max + ": ");
        }
    }

    private static LocalDate readDate() {
        while (true) {
            String in = sc.nextLine().trim();
            try {
                return LocalDate.parse(in, DATE_FMT);
            } catch (Exception e) {
                System.out.print("Invalid date. Please enter in yyyy-mm-dd format: ");
            }
        }
    }

    // Seed sample data (destinations, hotels, transport)
    private static void seedData() {
        Destination puri = new Destination("Puri",
                "Historic temple town famous for Jagannath Temple and a popular beach.",
                "Puri is an ancient coastal city known for the 12th-century Jagannath Temple, lively beach, local markets and rich Odia culture. It’s one of the Char Dhams and draws pilgrims and tourists year-round.",
                Arrays.asList("Jagannath Temple (outside view)", "Puri Beach", "Local handicrafts and markets"), 2);

        Destination konark = new Destination("Konark",
                "Home of the 13th-century Sun Temple (UNESCO-listed ruins).",
                "Konark is famous for the Sun Temple — a 13th-century architectural masterpiece built as a giant stone chariot. Visitors come for the monument, local sculptures and the nearby beaches.",
                Arrays.asList("Sun Temple", "Archaeological Museum", "Beach walks"), 1);

        Destination chilika = new Destination("Chilika Lake",
                "Asia’s largest brackish water lagoon — ideal for birdwatching and boat rides.",
                "Chilika Lake is a vast brackish lagoon that attracts migratory birds, offers boat trips to see Irrawaddy dolphins in season, and connects to local fishing communities.",
                Arrays.asList("Boat rides", "Birdwatching", "Dolphin spotting"), 1);

        Destination bhub = new Destination("Bhubaneswar",
                "The Temple City — rich in ancient temples and cultural sites.",
                "Bhubaneswar, Odisha’s capital, is dotted with historic temples like Lingaraj Temple and offers museums, markets and convenient transport links across the state.",
                Arrays.asList("Lingaraj Temple", "Museums", "Handicraft markets"), 1);

        Destination daring = new Destination("Daringbadi",
                "A cool hill station with pine forests, waterfalls and scenic viewpoints.",
                "Daringbadi is a scenic hill station in Kandhamal district, known for its pine forests, cool climate, coffee gardens, and waterfalls — a popular getaway in Odisha.",
                Arrays.asList("Pine forests", "Waterfalls", "Scenic viewpoints"), 2);

        store.addDestination(puri);
        store.addDestination(konark);
        store.addDestination(chilika);
        store.addDestination(bhub);
        store.addDestination(daring);

        // Hotels (sample pricing)
        store.addHotel(new Hotel("Seaside Comfort", "Puri", 4.2, 2500));
        store.addHotel(new Hotel("Temple View Inn", "Puri", 3.8, 1800));
        store.addHotel(new Hotel("Konark Heritage", "Konark", 4.5, 2200));
        store.addHotel(new Hotel("Chilika Lakeside Camp", "Chilika Lake", 4.0, 2100));
        store.addHotel(new Hotel("Capital Stay", "Bhubaneswar", 4.1, 2000));
        store.addHotel(new Hotel("Daringbadi Nature Lodge", "Daringbadi", 4.3, 1900));

        // Transport options
        store.addTransport(new Transport("AC Car (one-way)", 1500));
        store.addTransport(new Transport("Shared Van (per person)", 400));
        store.addTransport(new Transport("Train (approx)", 300));
    }
}

// ----- Data models and simple in-memory datastore -----
class DataStore {
    private final List<Destination> destinations = new ArrayList<>();
    private final List<Hotel> hotels = new ArrayList<>();
    private final List<Transport> transports = new ArrayList<>();
    private final List<Booking> bookings = new ArrayList<>();

    public void addDestination(Destination d) { destinations.add(d); }
    public List<Destination> getDestinations() { return Collections.unmodifiableList(destinations); }

    public void addHotel(Hotel h) { hotels.add(h); }
    public List<Hotel> getHotelsForDestination(String destName) {
        List<Hotel> out = new ArrayList<>();
        for (Hotel h : hotels) if (h.getDestination().equalsIgnoreCase(destName)) out.add(h);
        return out.isEmpty() ? Collections.unmodifiableList(hotels) : out; // fallback to all if none
    }

    public void addTransport(Transport t) { transports.add(t); }
    public List<Transport> getTransports() { return Collections.unmodifiableList(transports); }

    public void addBooking(Booking b) { bookings.add(b); }
    public List<Booking> getBookings() { return Collections.unmodifiableList(bookings); }
    public Booking findBookingById(String id) {
        for (Booking b : bookings) if (b.getId().equals(id)) return b;
        return null;
    }
}

class Destination {
    private final String name;
    private final String shortDescription;
    private final String longDescription;
    private final List<String> highlights;
    private final int recommendedDays;

    public Destination(String name, String shortDescription, String longDescription, List<String> highlights, int recommendedDays) {
        this.name = name; this.shortDescription = shortDescription; this.longDescription = longDescription;
        this.highlights = new ArrayList<>(highlights); this.recommendedDays = recommendedDays;
    }
    public String getName() { return name; }
    public String getShortDescription() { return shortDescription; }
    public String getLongDescription() { return longDescription; }
    public List<String> getHighlights() { return Collections.unmodifiableList(highlights); }
    public int getRecommendedDays() { return recommendedDays; }
}

class Hotel {
    private final String name;
    private final String destination;
    private final double rating;
    private final double pricePerNight;

    public Hotel(String name, String destination, double rating, double pricePerNight) {
        this.name = name; this.destination = destination; this.rating = rating; this.pricePerNight = pricePerNight;
    }
    public String getName() { return name; }
    public String getDestination() { return destination; }
    public double getRating() { return rating; }
    public double getPricePerNight() { return pricePerNight; }
}

class Transport {
    private final String name;
    private final double price;
    public Transport(String name, double price) { this.name = name; this.price = price; }
    public String getName() { return name; }
    public double getPrice() { return price; }
}

class Booking {
    private final String id;
    private final String customerName;
    private final Destination destination;
    private final LocalDate checkIn;
    private final LocalDate checkOut;
    private final Hotel hotel;
    private final Transport transport;
    private final double totalPrice;

    public Booking(String customerName, Destination destination, LocalDate checkIn, LocalDate checkOut, Hotel hotel, Transport transport, double totalPrice) {
        this.id = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.customerName = customerName; this.destination = destination; this.checkIn = checkIn; this.checkOut = checkOut;
        this.hotel = hotel; this.transport = transport; this.totalPrice = totalPrice;
    }

    public String getId() { return id; }
    public String brief() {
        return String.format("[%s] %s -> %s (%s to %s) - Rs %.2f", id, customerName, destination.getName(), checkIn, checkOut, totalPrice);
    }
    public String full() {
        StringBuilder sb = new StringBuilder();
        sb.append("========== Booking Confirmation ==========").append(System.lineSeparator());
        sb.append("Booking ID: ").append(id).append(System.lineSeparator());
        sb.append("Name: ").append(customerName).append(System.lineSeparator());
        sb.append("Destination: ").append(destination.getName()).append(System.lineSeparator());
        sb.append("Stay: ").append(checkIn).append(" to ").append(checkOut).append(System.lineSeparator());
        sb.append("Hotel: ").append(hotel.getName()).append(System.lineSeparator());
        sb.append("Transport: ").append(transport.getName()).append(System.lineSeparator());
        sb.append(String.format("Total Paid: Rs %.2f", totalPrice)).append(System.lineSeparator());
        sb.append("Thank you for booking with Explore Odisha!").append(System.lineSeparator());
        sb.append("===========================================").append(System.lineSeparator());
        return sb.toString();
    }
}
