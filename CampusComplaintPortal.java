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

import java.text.SimpleDateFormat;
import java.util.*;

// ✅ Specific SQL imports (to avoid Date conflict)
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class CampusComplaintPortal extends Application {

    // ---------- UI COMPONENTS ----------
    private TextField tfName, tfDept, tfCategory, tfPriority, tfTitle;
    private TextArea taDetails;
    private TableView<Complaint> table;
    private ObservableList<Complaint> complaintList;

    // ---------- DATABASE CONNECTION ----------
    private Connection connectDB() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/campus_portal", // your database name
                "root",  // ✅ replace with your MySQL username
                "yourpassword" // ✅ replace with your MySQL password
            );
        } catch (Exception e) {
            showAlert("Database Connection Error", e.getMessage());
            return null;
        }
    }

    // ---------- START METHOD ----------
    @Override
    public void start(Stage primaryStage) {
        Label heading = new Label("Campus Complaint Portal");
        heading.setFont(new Font("Arial", 26));
        heading.setTextFill(Color.DARKBLUE);

        tfName = new TextField();
        tfDept = new TextField();
        tfCategory = new TextField();
        tfPriority = new TextField();
        tfTitle = new TextField();
        taDetails = new TextArea();

        Button btnSubmit = new Button("Submit Complaint");
        Button btnView = new Button("View Complaints");

        GridPane form = new GridPane();
        form.setVgap(10);
        form.setHgap(10);
        form.setPadding(new Insets(15));

        form.addRow(0, new Label("Name:"), tfName);
        form.addRow(1, new Label("Department:"), tfDept);
        form.addRow(2, new Label("Category:"), tfCategory);
        form.addRow(3, new Label("Priority:"), tfPriority);
        form.addRow(4, new Label("Title:"), tfTitle);
        form.addRow(5, new Label("Details:"), taDetails);
        form.add(btnSubmit, 0, 6);
        form.add(btnView, 1, 6);

        complaintList = FXCollections.observableArrayList();
        table = new TableView<>();
        table.setItems(complaintList);

        TableColumn<Complaint, String> colName = new TableColumn<>("Name");
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));

        TableColumn<Complaint, String> colDept = new TableColumn<>("Department");
        colDept.setCellValueFactory(new PropertyValueFactory<>("department"));

        TableColumn<Complaint, String> colCategory = new TableColumn<>("Category");
        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));

        TableColumn<Complaint, String> colPriority = new TableColumn<>("Priority");
        colPriority.setCellValueFactory(new PropertyValueFactory<>("priority"));

        TableColumn<Complaint, String> colTitle = new TableColumn<>("Title");
        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));

        TableColumn<Complaint, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        TableColumn<Complaint, String> colDate = new TableColumn<>("Date");
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));

        table.getColumns().addAll(colName, colDept, colCategory, colPriority, colTitle, colStatus, colDate);

        VBox layout = new VBox(20, heading, form, table);
        layout.setPadding(new Insets(20));
        Scene scene = new Scene(layout, 900, 700);

        btnSubmit.setOnAction(e -> saveComplaint());
        btnView.setOnAction(e -> loadComplaints());

        primaryStage.setScene(scene);
        primaryStage.setTitle("Campus Complaint Portal");
        primaryStage.show();
    }

    // ---------- SAVE COMPLAINT ----------
    private void saveComplaint() {
        String name = tfName.getText();
        String dept = tfDept.getText();
        String category = tfCategory.getText();
        String priority = tfPriority.getText();
        String title = tfTitle.getText();
        String details = taDetails.getText();

        if (name.isEmpty() || dept.isEmpty() || category.isEmpty() || title.isEmpty()) {
            showAlert("Validation Error", "Please fill all required fields.");
            return;
        }

        Connection conn = connectDB();
        if (conn == null) return;

        try {
            String sql = "INSERT INTO complaints(name, department, category, priority, title, details, status, date) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, name);
            ps.setString(2, dept);
            ps.setString(3, category);
            ps.setString(4, priority);
            ps.setString(5, title);
            ps.setString(6, details);
            ps.setString(7, "Open");
            ps.setTimestamp(8, new java.sql.Timestamp(new java.util.Date().getTime()));

            ps.executeUpdate();
            showAlert("Success", "Complaint submitted successfully!");
            conn.close();

            // Clear fields
            tfName.clear();
            tfDept.clear();
            tfCategory.clear();
            tfPriority.clear();
            tfTitle.clear();
            taDetails.clear();

        } catch (Exception e) {
            showAlert("Error", e.getMessage());
        }
    }

    // ---------- LOAD COMPLAINTS ----------
    private void loadComplaints() {
        complaintList.clear();
        Connection conn = connectDB();
        if (conn == null) return;

        try {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM complaints");
            while (rs.next()) {
                Complaint c = new Complaint(
                    rs.getInt("id"),
                    rs.getString("name"),
                    rs.getString("department"),
                    rs.getString("category"),
                    rs.getString("priority"),
                    rs.getString("title"),
                    rs.getString("details"),
                    rs.getString("status"),
                    new java.util.Date(rs.getTimestamp("date").getTime())
                );
                complaintList.add(c);
            }
            conn.close();
        } catch (Exception e) {
            showAlert("Error", e.getMessage());
        }
    }

    // ---------- SHOW ALERT ----------
    private void showAlert(String title, String message) {
        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // ---------- MAIN ----------
    public static void main(String[] args) {
        launch(args);
    }

    // ---------- COMPLAINT CLASS ----------
    public static class Complaint {
        private final SimpleStringProperty name, department, category, priority, title, details, status, date;

        public Complaint(int id, String name, String department, String category, String priority,
                         String title, String details, String status, java.util.Date date) {
            this.name = new SimpleStringProperty(name);
            this.department = new SimpleStringProperty(department);
            this.category = new SimpleStringProperty(category);
            this.priority = new SimpleStringProperty(priority);
            this.title = new SimpleStringProperty(title);
            this.details = new SimpleStringProperty(details);
            this.status = new SimpleStringProperty(status);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            this.date = new SimpleStringProperty(sdf.format(date));
        }

        public String getName() { return name.get(); }
        public String getDepartment() { return department.get(); }
        public String getCategory() { return category.get(); }
        public String getPriority() { return priority.get(); }
        public String getTitle() { return title.get(); }
        public String getDetails() { return details.get(); }
        public String getStatus() { return status.get(); }
        public String getDate() { return date.get(); }
    }
}
