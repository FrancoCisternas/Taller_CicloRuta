// Define el paquete raíz del proyecto CicloRuta
package org.example.taller_cicloruta;

// Importaciones esenciales del ciclo de vida y escena gráfica de JavaFX
import javafx.application.Application; // Clase base abstracta de toda aplicación JavaFX
import javafx.fxml.FXMLLoader;         // Cargador que interpreta archivos XML de interfaz (.fxml)
import javafx.scene.Parent;            // Nodo raíz de la jerarquía visual de componentes
import javafx.scene.Scene;             // Contenedor del grafo de escena dentro de una ventana
import javafx.stage.Stage;             // Representa la ventana principal del sistema operativo

// Importación para localizar archivos dentro del classpath (carpeta resources)
import java.net.URL;

/**
 * Punto de entrada visual de la aplicación JavaFX CicloRuta.
 * Hereda de 'Application', lo que permite al entorno de ejecución de JavaFX inicializar
 * el hilo gráfico (JavaFX Application Thread) y construir la ventana principal (Stage).
 */
public class App extends Application {

    // Ruta absoluta dentro de 'src/main/resources' hacia la vista FXML principal
    private static final String VISTA_PRINCIPAL = "/org/example/taller_cicloruta/view/main-view.fxml";

    /**
     * Método principal del ciclo de vida de JavaFX: se ejecuta automáticamente cuando
     * la plataforma está lista para dibujar la interfaz gráfica.
     *
     * @param stage Ventana principal (escenario) creada automáticamente por JavaFX.
     * @throws Exception Propaga cualquier fallo crítico de carga inicial del archivo FXML.
     */
    @Override
    public void start(Stage stage) throws Exception {
        // Busca el archivo FXML en los recursos compilados; si la ruta falla devuelve null
        URL vista = App.class.getResource(VISTA_PRINCIPAL);
        if (vista == null) {
            throw new IllegalStateException("No se encontró la vista principal: " + VISTA_PRINCIPAL);
        }

        // Lee main-view.fxml, instancia sus controles visuales e invoca automáticamente
        // el método initialize() de MainController (declarado con fx:controller en el FXML)
        Parent root = FXMLLoader.load(vista);

        // Configura el título de la barra superior de la ventana
        stage.setTitle("Taller CicloRuta — Gestión de Mantenciones");
        // Envuelve la jerarquía visual (root) dentro de una Scene y la asigna a la ventana
        stage.setScene(new Scene(root));
        // Hace visible la ventana principal en pantalla
        stage.show();
    }
}
