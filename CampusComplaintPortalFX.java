import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.*;
import javafx.scene.text.Font;
import javafx.scene.paint.Color;
import javafx.scene.control.Alert.AlertType;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class CampusComplaintPortalFX extends Application {

    private TextField tfName, tfDept, tfTitle, tfSearch;
    private TextArea taDetails;
    private ComboBox<String> cbCategory, cbPriority, cbStatusFilter;
    private TableView<Complaint> table;
    private ObservableList<Complaint> complaints;
    private final File storageFile = new File("complaints.dat");
    private int nextId = 1;
    private Label lblTotal, lblOpen, lblInProgress, lblResolved;

    private final String[] CATEGORIES = {
        "Academic", "Administrative", "Facilities", "Hostel",
        "Library", "Cafeteria", "Sports", "Transport", "Other"
    };

    private final String[] PRIORITIES = {"Low", "Medium", "High", "Urgent"};
    private final String[] STATUS_FILTERS = {"All", "Open", "Resolved", "In Progress"};

    @Override
    public void start(Stage stage) {
        loadData();

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(10));

        root.setTop(buildHeader());
        root.setCenter(buildMainContent());

        Scene scene = new Scene(root, 1200, 700);
        stage.setScene(scene);
        stage.setTitle("🏛️ Campus Complaint Portal (JavaFX)");
        stage.setOnCloseRequest(e -> saveData());
        stage.show();
    }

    private VBox buildHeader() {
        VBox box = new VBox(5);
        box.setPadding(new Insets(15));
        box.setStyle("-fx-background-color: #4682B4;");

        Label title = new Label("🏛️ Campus Complaint Management System");
        title.setFont(Font.font("Segoe UI", 24));
        title.setTextFill(Color.WHITE);

        Label subtitle = new Label("Submit and track your complaints efficiently");
        subtitle.setTextFill(Color.LIGHTGRAY);

        HBox stats = new HBox(20);
        stats.setAlignment(Pos.CENTER_RIGHT);
        lblTotal = new Label();
        lblOpen = new Label();
        lblInProgress = new Label();
        lblResolved = new Label();
        lblTotal.setTextFill(Color.WHITE);
        lblOpen.setTextFill(Color.ORANGE);
        lblInProgress.setTextFill(Color.CORNFLOWERBLUE);
        lblResolved.setTextFill(Color.LIGHTGREEN);
        stats.getChildren().addAll(lblTotal, lblOpen, lblInProgress, lblResolved);

        HBox headerTop = new HBox(Region.USE_COMPUTED_SIZE);
        headerTop.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(stats, Priority.ALWAYS);
        headerTop.getChildren().addAll(title, new Region(), stats);

        box.getChildren().addAll(headerTop, subtitle);
        updateStats();
        return box;
    }

    private SplitPane buildMainContent() {
        SplitPane split = new SplitPane();
        split.getItems().addAll(buildFormPanel(), buildTablePanel());
        split.setDividerPositions(0.33);
        return split;
    }

    private VBox buildFormPanel() {
        VBox form = new VBox(10);
        form.setPadding(new Insets(20));
        form.setStyle("-fx-background-color: white; -fx-border-color: #cccccc;");

        Label heading = new Label("📝 Lodge New Complaint");
        heading.setFont(Font.font("Segoe UI", 20));

        tfName = new TextField();
        tfDept = new TextField();
        tfTitle = new TextField();
        taDetails = new TextArea();

        cbCategory = new ComboBox<>(FXCollections.observableArrayList(CATEGORIES));
        cbPriority = new ComboBox<>(FXCollections.observableArrayList(PRIORITIES));
        cbCategory.getSelectionModel().selectFirst();
        cbPriority.getSelectionModel().select(1);

        form.getChildren().addAll(
            heading,
            new Label("👤 Your Name:"), tfName,
            new Label("🏫 Department / Class:"), tfDept,
            new Label("📂 Category:"), cbCategory,
            new Label("🚨 Priority:"), cbPriority,
            new Label("📋 Complaint Title:"), tfTitle,
            new Label("📄 Details:"), taDetails
        );

        Button btnSubmit = new Button("Submit Complaint");
        Button btnClear = new Button("Clear Form");

        btnSubmit.setStyle("-fx-background-color: #4682B4; -fx-text-fill: white;");
        btnClear.setStyle("-fx-background-color: gray; -fx-text-fill: white;");

        btnSubmit.setOnAction(e -> submitComplaint());
        btnClear.setOnAction(e -> clearForm());

        HBox buttons = new HBox(10, btnSubmit, btnClear);
        form.getChildren().add(buttons);

        return form;
    }

    private VBox buildTablePanel() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(10));
        box.setStyle("-fx-background-color: white; -fx-border-color: #cccccc;");

        HBox filterBox = new HBox(10);
        filterBox.setAlignment(Pos.CENTER_RIGHT);
        tfSearch = new TextField();
        tfSearch.setPromptText("Search...");
        tfSearch.textProperty().addListener(e -> filterTable());
        cbStatusFilter = new ComboBox<>(FXCollections.observableArrayList(STATUS_FILTERS));
        cbStatusFilter.getSelectionModel().selectFirst();
        cbStatusFilter.setOnAction(e -> filterTable());
        filterBox.getChildren().addAll(new Label("Search:"), tfSearch, new Label("Status:"), cbStatusFilter);

        table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Complaint, String> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().id)));

        TableColumn<Complaint, String> colName = new TableColumn<>("Name");
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name));

        TableColumn<Complaint, String> colDept = new TableColumn<>("Dept");
        colDept.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().department));

        TableColumn<Complaint, String> colCat = new TableColumn<>("Category");
        colCat.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().category));

        TableColumn<Complaint, String> colPriority = new TableColumn<>("Priority");
        colPriority.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().priority));

        TableColumn<Complaint, String> colTitle = new TableColumn<>("Title");
        colTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().title));

        TableColumn<Complaint, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().status));

        TableColumn<Complaint, String> colDate = new TableColumn<>("Date");
        colDate.setCellValueFactory(c -> new SimpleStringProperty(new SimpleDateFormat("yyyy-MM-dd HH:mm").format(c.getValue().date)));

        table.getColumns().addAll(colId, colName, colDept, colCat, colPriority, colTitle, colStatus, colDate);

        complaints = FXCollections.observableArrayList();
        table.setItems(complaints);

        HBox controls = new HBox(10);
        Button btnView = new Button("View Details");
        Button btnProgress = new Button("Mark In Progress");
        Button btnResolve = new Button("Mark Resolved");
        Button btnDelete = new Button("Delete");
        Button btnExport = new Button("Export CSV");

        btnView.setOnAction(e -> viewDetails());
        btnProgress.setOnAction(e -> updateStatus("In Progress"));
        btnResolve.setOnAction(e -> updateStatus("Resolved"));
        btnDelete.setOnAction(e -> deleteComplaint());
        btnExport.setOnAction(e -> exportCSV());

        controls.getChildren().addAll(btnView, btnProgress, btnResolve, btnDelete, btnExport);

        box.getChildren().addAll(filterBox, table, controls);
        refreshTable();
        return box;
    }

    private void submitComplaint() {
        if (tfName.getText().isEmpty() || tfDept.getText().isEmpty() || tfTitle.getText().isEmpty() || taDetails.getText().isEmpty()) {
            showAlert("Incomplete Form", "Please fill all required fields.", AlertType.WARNING);
            return;
        }

        Complaint c = new Complaint(nextId++, tfName.getText(), tfDept.getText(),
                cbCategory.getValue(), cbPriority.getValue(), tfTitle.getText(),
                taDetails.getText(), "Open", new Date());

        complaints.add(c);
        saveData();
        refreshTable();
        clearForm();
        showAlert("Success", "Complaint submitted successfully!\nComplaint ID: " + c.id, AlertType.INFORMATION);
    }

    private void clearForm() {
        tfName.clear();
        tfDept.clear();
        tfTitle.clear();
        taDetails.clear();
        cbCategory.getSelectionModel().selectFirst();
        cbPriority.getSelectionModel().select(1);
    }

    private void viewDetails() {
        Complaint c = table.getSelectionModel().getSelectedItem();
        if (c == null) {
            showAlert("No Selection", "Please select a complaint first.", AlertType.WARNING);
            return;
        }

        String info = String.format("""
                📋 ID: %d
                👤 Name: %s
                🏫 Department: %s
                📂 Category: %s
                🚨 Priority: %s
                📝 Title: %s
                📄 Details: %s
                📊 Status: %s
                📅 Date: %s
                """,
                c.id, c.name, c.department, c.category, c.priority,
                c.title, c.details, c.status, new SimpleDateFormat("yyyy-MM-dd HH:mm").format(c.date));

        showAlert("Complaint Details", info, AlertType.INFORMATION);
    }

    private void updateStatus(String newStatus) {
        Complaint c = table.getSelectionModel().getSelectedItem();
        if (c == null) {
            showAlert("No Selection", "Please select a complaint first.", AlertType.WARNING);
            return;
        }

        c.status = newStatus;
        saveData();
        refreshTable();
    }

    private void deleteComplaint() {
        Complaint c = table.getSelectionModel().getSelectedItem();
        if (c == null) {
            showAlert("No Selection", "Please select a complaint first.", AlertType.WARNING);
            return;
        }

        complaints.remove(c);
        saveData();
        refreshTable();
    }

    private void exportCSV() {
        FileChooser chooser = new FileChooser();
        chooser.setInitialFileName("complaints_export.csv");
        File file = chooser.showSaveDialog(null);
        if (file == null) return;

        try (PrintWriter writer = new PrintWriter(file)) {
            writer.println("ID,Name,Department,Category,Priority,Title,Details,Status,Date");
            for (Complaint c : complaints) {
                writer.printf("%d,%s,%s,%s,%s,%s,%s,%s,%s%n",
                        c.id, c.name, c.department, c.category, c.priority,
                        c.title, c.details, c.status,
                        new SimpleDateFormat("yyyy-MM-dd HH:mm").format(c.date));
            }
            showAlert("Export Success", "Data exported to: " + file.getAbsolutePath(), AlertType.INFORMATION);
        } catch (Exception e) {
            showAlert("Error", e.getMessage(), AlertType.ERROR);
        }
    }

    private void refreshTable() {
        complaints.clear();
        complaints.addAll(loadData());
        updateStats();
    }

    private void filterTable() {
        String search = tfSearch.getText().toLowerCase();
        String status = cbStatusFilter.getValue();
        ObservableList<Complaint> filtered = FXCollections.observableArrayList();

        for (Complaint c : loadData()) {
            boolean matchesSearch = c.name.toLowerCase().contains(search)
                    || c.title.toLowerCase().contains(search)
                    || c.details.toLowerCase().contains(search);
            boolean matchesStatus = status.equals("All") || c.status.equals(status);
            if (matchesSearch && matchesStatus) filtered.add(c);
        }

        complaints.setAll(filtered);
        updateStats();
    }

    private void updateStats() {
        List<Complaint> all = loadData();
        long open = all.stream().filter(c -> c.status.equals("Open")).count();
        long prog = all.stream().filter(c -> c.status.equals("In Progress")).count();
        long res = all.stream().filter(c -> c.status.equals("Resolved")).count();
        lblTotal.setText("📋 Total: " + all.size());
        lblOpen.setText("🕒 Open: " + open);
        lblInProgress.setText("🔄 In Progress: " + prog);
        lblResolved.setText("✅ Resolved: " + res);
    }

    private void showAlert(String title, String msg, AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    @SuppressWarnings("unchecked")
    private List<Complaint> loadData() {
        if (!storageFile.exists()) return new ArrayList<>();
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(storageFile))) {
            List<Complaint> list = (ArrayList<Complaint>) ois.readObject();
            nextId = list.stream().mapToInt(c -> c.id).max().orElse(0) + 1;
            return list;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    private void saveData() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(storageFile))) {
            oos.writeObject(new ArrayList<>(complaints));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static class Complaint implements Serializable {
        int id;
        String name, department, category, priority, title, details, status;
        Date date;

        public Complaint(int id, String name, String department, String category, String priority,
                         String title, String details, String status, Date date) {
            this.id = id;
            this.name = name;
            this.department = department;
            this.category = category;
            this.priority = priority;
            this.title = title;
            this.details = details;
            this.status = status;
            this.date = date;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}