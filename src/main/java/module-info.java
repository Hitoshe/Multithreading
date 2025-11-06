module com.example.multithreadinglab {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.management;

    opens com.example.multithreadinglab to javafx.fxml;
    exports com.example.multithreadinglab;
}