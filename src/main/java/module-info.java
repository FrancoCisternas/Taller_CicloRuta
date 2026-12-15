module org.example.taller_cicloruta {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires mysql.connector.j;

    opens org.example.taller_cicloruta to javafx.fxml;
    opens org.example.taller_cicloruta.controller to javafx.fxml;
    opens org.example.taller_cicloruta.model to javafx.base;

    exports org.example.taller_cicloruta;
}