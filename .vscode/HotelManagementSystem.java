import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.io.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Optional;

// ---------------- ROOM CLASS ----------------
class Room {
    int roomNumber;
    String roomType;
    double price;
    boolean isAvailable;

    Room(int roomNumber, String roomType, double price) {
        this.roomNumber  = roomNumber;
        this.roomType    = roomType;
        this.price       = price;
        this.isAvailable = true;
    }

    String getStatus() { return isAvailable ? "Available" : "Booked"; }

    @Override
    public String toString() {
        return roomNumber + "," + roomType + "," + price + "," + isAvailable;
    }

    static Room fromString(String line) {
        String[] p = line.split(",");
        Room r = new Room(Integer.parseInt(p[0].trim()), p[1].trim(), Double.parseDouble(p[2].trim()));
        r.isAvailable = Boolean.parseBoolean(p[3].trim());
        return r;
    }
}

// ---------------- CUSTOMER CLASS ----------------
class Customer {
    String name;
    String contact;
    int    roomNumber;
    String checkInDate;

    Customer(String name, String contact, int roomNumber, String checkInDate) {
        this.name        = name;
        this.contact     = contact;
        this.roomNumber  = roomNumber;
        this.checkInDate = checkInDate;
    }

    @Override
    public String toString() {
        return name + "," + contact + "," + roomNumber + "," + checkInDate;
    }

    static Customer fromString(String line) {
        String[] p = line.split(",");
        return new Customer(p[0].trim(), p[1].trim(), Integer.parseInt(p[2].trim()), p[3].trim());
    }
}

// ---------------- MAIN APPLICATION ----------------
public class HotelManagementSystem extends Application {

    private static final String ROOMS_FILE     = "rooms.txt";
    private static final String CUSTOMERS_FILE = "customers.txt";

    ObservableList<Room>     roomData     = FXCollections.observableArrayList();
    ObservableList<Customer> customerData = FXCollections.observableArrayList();

    // Keep plain ArrayLists in sync for file I/O
    ArrayList<Room>     rooms     = new ArrayList<>();
    ArrayList<Customer> customers = new ArrayList<>();

    Label statusLabel = new Label("Welcome to Hotel Management System");

    @Override
    public void start(Stage stage) {
        loadRoomsFromFile();
        loadCustomersFromFile();
        // Populate observable lists from loaded data
        roomData.setAll(rooms);
        customerData.setAll(customers);

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab roomTab     = new Tab("Room Management"); roomTab.setContent(buildRoomTab());
        Tab bookingTab  = new Tab("Booking");          bookingTab.setContent(buildBookingTab());
        Tab customerTab = new Tab("Customers");        customerTab.setContent(buildCustomerTab());
        Tab billingTab  = new Tab("Billing");          billingTab.setContent(buildBillingTab());

        tabPane.getTabs().addAll(roomTab, bookingTab, customerTab, billingTab);

        statusLabel.setMaxWidth(Double.MAX_VALUE);
        statusLabel.setStyle("-fx-background-color:#2c3e50;-fx-text-fill:white;-fx-padding:8px;-fx-font-size:13px;");

        Label header = new Label("Hotel Management System");
        header.setFont(Font.font("Arial", FontWeight.BOLD, 22));
        header.setTextFill(Color.WHITE);
        header.setPadding(new Insets(15, 20, 15, 20));
        HBox headerBox = new HBox(header);
        headerBox.setStyle("-fx-background-color:#1a252f;");
        headerBox.setAlignment(Pos.CENTER_LEFT);

        VBox root = new VBox(0, headerBox, tabPane, statusLabel);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        Scene scene = new Scene(root, 820, 620);
        stage.setTitle("Hotel Management System");
        stage.setScene(scene);
        stage.show();
    }

    // ===================== ROOM TAB =====================
    @SuppressWarnings("unchecked")
    private VBox buildRoomTab() {
        TextField roomNoField = new TextField();
        roomNoField.setPromptText("Room Number");
        roomNoField.setMaxWidth(130);

        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getItems().addAll("Single", "Double", "Deluxe", "Suite");
        typeBox.setPromptText("Room Type");

        TextField priceField = new TextField();
        priceField.setPromptText("Price per Night (Rs.)");
        priceField.setMaxWidth(170);

        Button addRoomBtn    = new Button("+ Add Room");
        Button deleteRoomBtn = new Button("Delete Room");
        styleButton(addRoomBtn, "#27ae60");
        styleButton(deleteRoomBtn, "#e74c3c");

        HBox formRow = new HBox(10, roomNoField, typeBox, priceField, addRoomBtn, deleteRoomBtn);
        formRow.setPadding(new Insets(15));
        formRow.setAlignment(Pos.CENTER_LEFT);
        formRow.setStyle("-fx-background-color:#ecf0f1;");

        // --- Lambda-based cell value factories (always work) ---
        TableColumn<Room, Integer> numCol = new TableColumn<>("Room No.");
        numCol.setCellValueFactory(cd ->
                new SimpleIntegerProperty(cd.getValue().roomNumber).asObject());
        numCol.setPrefWidth(120);

        TableColumn<Room, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().roomType));
        typeCol.setPrefWidth(140);

        TableColumn<Room, Double> priceCol = new TableColumn<>("Price/Night (Rs.)");
        priceCol.setCellValueFactory(cd ->
                new SimpleDoubleProperty(cd.getValue().price).asObject());
        priceCol.setPrefWidth(160);

        TableColumn<Room, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getStatus()));
        statusCol.setPrefWidth(130);

        TableView<Room> roomTable = new TableView<>(roomData);
        roomTable.getColumns().addAll(numCol, typeCol, priceCol, statusCol);
        roomTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        // Add Room
        addRoomBtn.setOnAction(e -> {
            try {
                int    number = Integer.parseInt(roomNoField.getText().trim());
                String type   = typeBox.getValue();
                double price  = Double.parseDouble(priceField.getText().trim());

                if (type == null)  { setStatus("Please select a room type!", "red"); return; }
                boolean dup = rooms.stream().anyMatch(r -> r.roomNumber == number);
                if (dup)           { setStatus("Room number already exists!", "red"); return; }

                Room newRoom = new Room(number, type, price);
                rooms.add(newRoom);
                roomData.add(newRoom);          // directly add to ObservableList
                saveRoomsToFile();
                setStatus("Room " + number + " added successfully!", "green");
                roomNoField.clear(); priceField.clear(); typeBox.setValue(null);

            } catch (NumberFormatException ex) {
                setStatus("Invalid input! Enter valid numbers.", "red");
            }
        });

        // Delete Room
        deleteRoomBtn.setOnAction(e -> {
            Room selected = roomTable.getSelectionModel().getSelectedItem();
            if (selected == null)          { setStatus("Select a room to delete.", "red"); return; }
            if (!selected.isAvailable)     { setStatus("Cannot delete a booked room!", "red"); return; }

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Delete Room " + selected.roomNumber + "?", ButtonType.YES, ButtonType.NO);
            confirm.setTitle("Confirm Delete");
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.YES) {
                rooms.remove(selected);
                roomData.remove(selected);      // directly remove from ObservableList
                saveRoomsToFile();
                setStatus("Room " + selected.roomNumber + " deleted.", "orange");
            }
        });

        VBox layout = new VBox(0, formRow, roomTable);
        VBox.setVgrow(roomTable, Priority.ALWAYS);
        return layout;
    }

    // ===================== BOOKING TAB =====================
    private VBox buildBookingTab() {
        TextField custName    = new TextField(); custName.setPromptText("Customer Name");
        TextField custContact = new TextField(); custContact.setPromptText("Contact Number");
        TextField bookRoomNo  = new TextField(); bookRoomNo.setPromptText("Room Number");
        DatePicker checkInPicker = new DatePicker(LocalDate.now());

        Button bookBtn     = new Button("Book Room");
        Button checkoutBtn = new Button("Checkout");
        styleButton(bookBtn, "#2980b9");
        styleButton(checkoutBtn, "#8e44ad");

        Label formTitle = new Label("New Booking");
        formTitle.setFont(Font.font("Arial", FontWeight.BOLD, 15));
        formTitle.setTextFill(Color.web("#2c3e50"));

        GridPane form = new GridPane();
        form.setHgap(10); form.setVgap(12);
        form.setPadding(new Insets(20));
        form.setStyle("-fx-background-color:#ecf0f1;");
        form.add(formTitle,              0, 0, 4, 1);
        form.add(new Label("Name:"),     0, 1); form.add(custName,      1, 1);
        form.add(new Label("Contact:"),  2, 1); form.add(custContact,   3, 1);
        form.add(new Label("Room No:"),  0, 2); form.add(bookRoomNo,    1, 2);
        form.add(new Label("Check-In:"), 2, 2); form.add(checkInPicker, 3, 2);
        form.add(bookBtn,                0, 3);
        form.add(checkoutBtn,            1, 3);

        bookBtn.setOnAction(e -> {
            try {
                int    roomNo  = Integer.parseInt(bookRoomNo.getText().trim());
                String name    = custName.getText().trim();
                String contact = custContact.getText().trim();
                String date    = checkInPicker.getValue().toString();

                if (name.isEmpty() || contact.isEmpty()) { setStatus("Fill all fields!", "red"); return; }

                for (Room r : rooms) {
                    if (r.roomNumber == roomNo) {
                        if (r.isAvailable) {
                            r.isAvailable = false;
                            Customer c = new Customer(name, contact, roomNo, date);
                            customers.add(c);
                            customerData.add(c);
                            saveRoomsToFile(); saveCustomersToFile();
                            // Refresh room table to update status column
                            roomData.setAll(rooms);
                            setStatus("Room " + roomNo + " booked for " + name + "!", "green");
                            custName.clear(); custContact.clear(); bookRoomNo.clear();
                        } else {
                            setStatus("Room " + roomNo + " is already booked!", "red");
                        }
                        return;
                    }
                }
                setStatus("Room " + roomNo + " not found!", "red");
            } catch (NumberFormatException ex) {
                setStatus("Invalid room number!", "red");
            }
        });

        checkoutBtn.setOnAction(e -> {
            try {
                int roomNo = Integer.parseInt(bookRoomNo.getText().trim());
                for (Room r : rooms) {
                    if (r.roomNumber == roomNo) {
                        r.isAvailable = true;
                        customers.removeIf(c -> c.roomNumber == roomNo);
                        customerData.removeIf(c -> c.roomNumber == roomNo);
                        saveRoomsToFile(); saveCustomersToFile();
                        roomData.setAll(rooms);
                        setStatus("Room " + roomNo + " checked out successfully!", "green");
                        bookRoomNo.clear();
                        return;
                    }
                }
                setStatus("Room " + roomNo + " not found!", "red");
            } catch (NumberFormatException ex) {
                setStatus("Invalid room number!", "red");
            }
        });

        return new VBox(0, form);
    }

    // ===================== CUSTOMER TAB =====================
    @SuppressWarnings("unchecked")
    private VBox buildCustomerTab() {
        TableColumn<Customer, String>  nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().name));

        TableColumn<Customer, String>  contactCol = new TableColumn<>("Contact");
        contactCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().contact));

        TableColumn<Customer, Integer> roomCol = new TableColumn<>("Room No.");
        roomCol.setCellValueFactory(cd ->
                new SimpleIntegerProperty(cd.getValue().roomNumber).asObject());

        TableColumn<Customer, String>  dateCol = new TableColumn<>("Check-In Date");
        dateCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().checkInDate));

        TableView<Customer> customerTable = new TableView<>(customerData);
        customerTable.getColumns().addAll(nameCol, contactCol, roomCol, dateCol);
        customerTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        Button refreshBtn = new Button("Refresh");
        styleButton(refreshBtn, "#16a085");
        refreshBtn.setOnAction(e -> {
            customerData.setAll(customers);
            setStatus("Customer list refreshed.", "green");
        });

        HBox toolbar = new HBox(10, refreshBtn);
        toolbar.setPadding(new Insets(10));
        toolbar.setStyle("-fx-background-color:#ecf0f1;");

        VBox layout = new VBox(0, toolbar, customerTable);
        VBox.setVgrow(customerTable, Priority.ALWAYS);
        return layout;
    }

    // ===================== BILLING TAB =====================
    private VBox buildBillingTab() {
        TextField  billRoomNo     = new TextField(); billRoomNo.setPromptText("Room Number");
        DatePicker checkOutPicker = new DatePicker(LocalDate.now());

        Button generateBtn = new Button("Generate Bill");
        styleButton(generateBtn, "#d35400");

        TextArea billArea = new TextArea();
        billArea.setEditable(false);
        billArea.setStyle("-fx-font-family:'Courier New';-fx-font-size:13px;");

        Label title = new Label("Bill Generation");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 15));
        title.setTextFill(Color.web("#2c3e50"));

        GridPane form = new GridPane();
        form.setHgap(10); form.setVgap(12);
        form.setPadding(new Insets(20));
        form.setStyle("-fx-background-color:#ecf0f1;");
        form.add(title,                   0, 0, 4, 1);
        form.add(new Label("Room No:"),   0, 1); form.add(billRoomNo,     1, 1);
        form.add(new Label("Check-Out:"), 2, 1); form.add(checkOutPicker, 3, 1);
        form.add(generateBtn,             0, 2);

        generateBtn.setOnAction(e -> {
            try {
                int roomNo = Integer.parseInt(billRoomNo.getText().trim());

                Customer cust = null;
                for (Customer c : customers) if (c.roomNumber == roomNo) { cust = c; break; }
                if (cust == null) { setStatus("No customer for room " + roomNo, "red"); return; }

                Room room = null;
                for (Room r : rooms) if (r.roomNumber == roomNo) { room = r; break; }
                if (room == null) { setStatus("Room not found!", "red"); return; }

                LocalDate checkIn  = LocalDate.parse(cust.checkInDate);
                LocalDate checkOut = checkOutPicker.getValue();
                if (checkOut.isBefore(checkIn)) { setStatus("Check-out is before check-in!", "red"); return; }

                long   nights     = Math.max(1, ChronoUnit.DAYS.between(checkIn, checkOut));
                double roomCharge = nights * room.price;
                double tax        = roomCharge * 0.18;
                double total      = roomCharge + tax;

                billArea.setText(String.format(
                    "========================================\n" +
                    "        HOTEL MANAGEMENT SYSTEM        \n" +
                    "                INVOICE                \n" +
                    "========================================\n" +
                    "Customer   : %s\n" +
                    "Contact    : %s\n" +
                    "Room No.   : %d (%s)\n" +
                    "Check-In   : %s\n" +
                    "Check-Out  : %s\n" +
                    "Nights     : %d\n" +
                    "----------------------------------------\n" +
                    "Rate/Night : Rs.%.2f\n" +
                    "Room Total : Rs.%.2f\n" +
                    "GST (18%%) : Rs.%.2f\n" +
                    "========================================\n" +
                    "TOTAL AMOUNT: Rs.%.2f\n" +
                    "========================================\n",
                    cust.name, cust.contact, roomNo,
                    room.roomType, checkIn, checkOut, nights,
                    room.price, roomCharge, tax, total
                ));
                setStatus("Bill generated for Room " + roomNo, "green");

            } catch (NumberFormatException ex) {
                setStatus("Invalid room number!", "red");
            }
        });

        VBox layout = new VBox(10, form, billArea);
        layout.setPadding(new Insets(0, 10, 10, 10));
        VBox.setVgrow(billArea, Priority.ALWAYS);
        return layout;
    }

    // ===================== FILE I/O =====================
    private void saveRoomsToFile() {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(ROOMS_FILE))) {
            for (Room r : rooms) bw.write(r + "\n");
        } catch (IOException e) { setStatus("Error saving rooms: " + e.getMessage(), "red"); }
    }

    private void loadRoomsFromFile() {
        File f = new File(ROOMS_FILE);
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null)
                if (!line.trim().isEmpty()) rooms.add(Room.fromString(line));
        } catch (IOException e) { System.out.println("Could not load rooms: " + e.getMessage()); }
    }

    private void saveCustomersToFile() {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(CUSTOMERS_FILE))) {
            for (Customer c : customers) bw.write(c + "\n");
        } catch (IOException e) { setStatus("Error saving customers: " + e.getMessage(), "red"); }
    }

    private void loadCustomersFromFile() {
        File f = new File(CUSTOMERS_FILE);
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null)
                if (!line.trim().isEmpty()) customers.add(Customer.fromString(line));
        } catch (IOException e) { System.out.println("Could not load customers: " + e.getMessage()); }
    }

    // ===================== HELPERS =====================
    private void setStatus(String msg, String color) {
        String hex = color.equals("green") ? "#27ae60" : color.equals("red") ? "#e74c3c" : "#e67e22";
        statusLabel.setStyle("-fx-background-color:#2c3e50;-fx-text-fill:" + hex +
                ";-fx-padding:8px;-fx-font-size:13px;-fx-font-weight:bold;");
        statusLabel.setText(msg);
    }

    private void styleButton(Button btn, String color) {
        String base  = "-fx-background-color:" + color + ";-fx-text-fill:white;" +
                       "-fx-font-size:13px;-fx-padding:7 15 7 15;-fx-cursor:hand;-fx-background-radius:5;";
        String hover = "-fx-background-color:derive(" + color + ",-15%);-fx-text-fill:white;" +
                       "-fx-font-size:13px;-fx-padding:7 15 7 15;-fx-cursor:hand;-fx-background-radius:5;";
        btn.setStyle(base);
        btn.setOnMouseEntered(e -> btn.setStyle(hover));
        btn.setOnMouseExited(e  -> btn.setStyle(base));
    }

    public static void main(String[] args) { launch(); }
}