module org.example.taller_cicloruta2 {
    requires javafx.controls;
    requires javafx.fxml;


    opens org.example.taller_cicloruta2 to javafx.fxml;
    exports org.example.taller_cicloruta2;
}