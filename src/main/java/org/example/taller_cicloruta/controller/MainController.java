// Define el paquete al que pertenece este controlador dentro de la arquitectura MVC
package org.example.taller_cicloruta.controller;

// Importaciones de propiedades observables de JavaFX para enlazar los datos del modelo con las celdas de la tabla
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;

// Importaciones de colecciones reactivas: FilteredList (filtrado en vivo) y SortedList (ordenamiento por columnas)
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;

// Importaciones de JavaFX para cargar vistas FXML, controlar ventanas (Stage/Modality) y componentes gráficos
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

// Importaciones de la capa de datos (Repository y excepción personalizada) y de la superclase del modelo
import org.example.taller_cicloruta.dao.CicloRepository;
import org.example.taller_cicloruta.dao.PersistenciaException;
import org.example.taller_cicloruta.model.Ciclo;

// Utilidades estándar de Java para manejo de rutas, formateo de moneda chilena (pesos sin decimales) y Optional
import java.io.IOException;
import java.net.URL;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Optional;

/**
 * Controlador de la ventana principal de CicloRuta (main-view.fxml).
 * Administra la visualización de fichas en la TableView, los filtros en tiempo real,
 * los indicadores resumen (cantidad y suma en pesos) y la navegación hacia el formulario modal.
 * Se comunica únicamente con CicloRepository sin tocar directamente SQL ni el DAO.
 */
public class MainController {

    // Ruta absoluta dentro de 'resources' donde se encuentra la vista FXML de la ventana secundaria
    private static final String VISTA_FORMULARIO = "/org/example/taller_cicloruta/view/formulario-view.fxml";

    // --- CONTROLES DE BÚSQUEDA Y TABLA VINCULADOS DESDE main-view.fxml ---
    @FXML private TextField txtBuscar;                     // Buscador por código de ficha, RUT o nombre del ciclista
    @FXML private ComboBox<String> cmbFiltroTipo;          // Desplegable para filtrar por tipo (TODOS, BICICLETA, SCOOTER, CARGA)
    @FXML private TableView<Ciclo> tablaCiclos;            // Tabla principal que muestra objetos polimórficos de tipo Ciclo
    @FXML private TableColumn<Ciclo, String> colCodigo;    // Columna: Código único de ficha (ej. CR-001)
    @FXML private TableColumn<Ciclo, String> colTipo;      // Columna: Tipo de ciclo (BICICLETA, SCOOTER o CARGA)
    @FXML private TableColumn<Ciclo, String> colVehiculo;  // Columna: Marca, modelo y año de fabricación
    @FXML private TableColumn<Ciclo, String> colDetalle;   // Columna: Datos específicos (polimorfismo via getDetalleEspecifico())
    @FXML private TableColumn<Ciclo, String> colCiclista;  // Columna: Nombre y RUT del cliente dueño
    @FXML private TableColumn<Ciclo, String> colEstado;    // Columna: Etapa actual en el taller
    @FXML private TableColumn<Ciclo, Number> colCosto;     // Columna: Costo total calculado polimórficamente

    // --- ETIQUETAS DE RESUMEN Y MENSAJES EN LA BARRA INFERIOR ---
    @FXML private Label lblTotalRegistros; // Muestra el conteo total de fichas registradas
    @FXML private Label lblSumaValores;    // Muestra la suma monetaria de todas las mantenciones
    @FXML private Label lblMensaje;        // Barra de estado para avisos, confirmaciones o errores al usuario

    // --- ATRIBUTOS INTERNOS DEL CONTROLADOR ---
    // Instancia única del repositorio que mantiene la ObservableList en memoria sincronizada con MySQL
    private final CicloRepository repository = new CicloRepository();
    // Envoltorio reactivo sobre la lista del repositorio que permite ocultar/mostrar filas según criterios de búsqueda
    private FilteredList<Ciclo> ciclosFiltrados;
    // Formateador numérico configurado para Chile ("es-CL"), que formatea miles con punto (ej. $18.500)
    private final NumberFormat formatoPesos = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL"));

    /**
     * Se ejecuta automáticamente al cargar main-view.fxml.
     * Inicializa el ComboBox de filtro, configura las columnas de la tabla y carga los registros desde MySQL.
     */
    @FXML
    private void initialize() {
        // Pobla las opciones del filtro por tipo y selecciona "TODOS" por defecto
        cmbFiltroTipo.setItems(FXCollections.observableArrayList("TODOS", "BICICLETA", "SCOOTER", "CARGA"));
        cmbFiltroTipo.setValue("TODOS");

        // Enlaza columnas, formatos de celda, colores de fila y listeners de búsqueda
        configurarTabla();
        // Trae los registros iniciales desde la base de datos MySQL
        cargarCiclos();
    }

    /**
     * Define cómo cada columna extrae su información de un objeto Ciclo, formatea el dinero,
     * pinta el fondo de cada fila según su estado y conecta los filtros y el ordenamiento de la tabla.
     */
    private void configurarTabla() {
        // Mapeo de cada columna a los getters del modelo (usando propiedades observables de JavaFX)
        colCodigo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCodigoFicha()));
        colTipo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTipo()));
        colVehiculo.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getMarca() + " " + d.getValue().getModelo() + " (" + d.getValue().getAnioFabricacion() + ")"
        ));
        // Llamada polimórfica: cada subclase (Bicicleta, ScooterElectrico, BicicletaCarga) devuelve su propio detalle
        colDetalle.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDetalleEspecifico()));
        // Invoca ciclista.toString() para mostrar "Nombre Completo (RUT)"
        colCiclista.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCiclista().toString()));
        colEstado.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEstado()));
        // Llamada polimórfica: cada subclase aplica su propia tarifa base + recargos
        colCosto.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().calcularCostoMantencion()));

        // Personaliza el dibujo visual de la columna Costo para anteponer "$" y usar separador de miles
        colCosto.setCellFactory(columna -> new TableCell<>() {
            @Override
            protected void updateItem(Number valor, boolean vacia) {
                super.updateItem(valor, vacia);
                // Si la fila está vacía se limpia el texto; si tiene valor se formatea como moneda
                setText(vacia || valor == null ? null : "$" + formatoPesos.format(valor.intValue()));
            }
        });

        // Personaliza cada fila (TableRow) aplicando un color de fondo suave según el estado de la ficha.
        tablaCiclos.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Ciclo item, boolean vacia) {
                super.updateItem(item, vacia);
                if (item == null || vacia) {
                    setStyle(""); // Fila vacía sin estilo
                } else {
                    switch (item.getEstado()) {
                        case Ciclo.ESTADO_RECIBIDO -> setStyle("-fx-background-color: #fff3cd;");   // Amarillo suave
                        case Ciclo.ESTADO_EN_AJUSTE -> setStyle("-fx-background-color: #cfe2ff;");  // Azul suave
                        case Ciclo.ESTADO_LISTO -> setStyle("-fx-background-color: #d1e7dd;");      // Verde suave
                        case Ciclo.ESTADO_ENTREGADO -> setStyle("-fx-background-color: #e2e3e5;");  // Gris suave
                        default -> setStyle("");
                    }
                }
            }
        });

        // Envuelve la ObservableList del repositorio dentro de un FilteredList (inicialmente muestra todo: p -> true)
        ciclosFiltrados = new FilteredList<>(repository.getCiclos(), p -> true);

        // Escucha cualquier tecla escrita en txtBuscar o cambio en cmbFiltroTipo para refiltrar al instante
        txtBuscar.textProperty().addListener((obs, ant, act) -> aplicarFiltros());
        cmbFiltroTipo.valueProperty().addListener((obs, ant, act) -> aplicarFiltros());

        // Envuelve el FilteredList en un SortedList para que al hacer clic en los encabezados de columna ordene sin romper el filtro
        SortedList<Ciclo> ciclosOrdenados = new SortedList<>(ciclosFiltrados);
        ciclosOrdenados.comparatorProperty().bind(tablaCiclos.comparatorProperty());
        tablaCiclos.setItems(ciclosOrdenados);

        // Cada vez que se agrega, modifica o elimina un elemento en el repositorio, recalcula los totales inferiores
        repository.getCiclos().addListener((ListChangeListener<Ciclo>) c -> actualizarIndicadores());
    }

    /**
     * Solicita al repositorio cargar todas las fichas desde MySQL y actualiza los indicadores y mensaje de estado.
     */
    private void cargarCiclos() {
        try {
            repository.cargarTodos();
            actualizarIndicadores();
            mostrarMensaje(repository.getCiclos().isEmpty()
                    ? "No hay fichas registradas en el taller."
                    : repository.getCiclos().size() + " ficha(s) cargada(s) desde MySQL.");
        } catch (PersistenciaException e) {
            mostrarMensaje("Error al leer la información: " + e.getMessage());
        }
    }

    /**
     * aplicarFiltros: Función para BUSCAR, ya sea por código, rut o nombre
     * Define la regla (Predicate) del FilteredList combinando el filtro de tipo y el texto de búsqueda.
     * Busca coincidencias parciales sin distinguir mayúsculas/minúsculas en código, RUT o nombre del cliente.
     */
    private void aplicarFiltros() {
        String texto = (txtBuscar.getText() == null) ? "" : txtBuscar.getText().trim().toLowerCase();
        String tipo = cmbFiltroTipo.getValue();

        ciclosFiltrados.setPredicate(ciclo -> {
            // 1. Verifica si el tipo coincide con el ComboBox (o si está en "TODOS")
            boolean coincideTipo = "TODOS".equals(tipo) || ciclo.getTipo().equalsIgnoreCase(tipo);
            if (!coincideTipo) return false;

            // 2. Si el buscador de texto está vacío, basta con que coincida el tipo
            if (texto.isEmpty()) return true;

            // 3. Verifica si el texto aparece en el código de ficha, el RUT o el nombre del ciclista
            return ciclo.getCodigoFicha().toLowerCase().contains(texto)
                    || ciclo.getCiclista().getRut().toLowerCase().contains(texto)
                    || ciclo.getCiclista().getNombreCompleto().toLowerCase().contains(texto);
        });
    }

    /**
     * Calcula y actualiza en la barra inferior el total de fichas y la suma total de mantenciones en pesos.
     */
    private void actualizarIndicadores() {
        int total = repository.getCiclos().size();
        // Usa Java Streams para sumar polimórficamente el costo de cada Ciclo en memoria
        int suma = repository.getCiclos().stream()
                .mapToInt(Ciclo::calcularCostoMantencion)
                .sum();
        lblTotalRegistros.setText("Fichas registradas: " + total);
        lblSumaValores.setText("Suma total mantenciones: $" + formatoPesos.format(suma));
    }

    /**
     * Evento del botón "+ Nueva Ficha": abre el formulario modal vacío (pasando null).
     */
    @FXML
    private void onNuevo() {
        abrirFormulario(null);
    }

    /**
     * Evento del botón "Editar": verifica que haya una fila seleccionada en la tabla y abre el formulario con sus datos.
     */
    @FXML
    private void onEditar() {
        Ciclo seleccionada = tablaCiclos.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarMensaje("Debe seleccionar una ficha de la tabla para editarla.");
            return;
        }
        abrirFormulario(seleccionada);
    }

    /**
     * Evento del botón "Eliminar": pide confirmación mediante un cuadro de diálogo Alert antes de borrar en MySQL.
     */
    @FXML
    private void onEliminar() {
        Ciclo seleccionada = tablaCiclos.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarMensaje("Debe seleccionar una ficha de la tabla para eliminarla.");
            return;
        }

        // Construye un diálogo modal de confirmación nativo de JavaFX
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar eliminación");
        confirmacion.setHeaderText("¿Eliminar la ficha " + seleccionada.getCodigoFicha() + "?");
        confirmacion.setContentText("Vehículo: " + seleccionada.getMarca() + " " + seleccionada.getModelo());

        // Espera la respuesta del usuario y ejecuta el borrado solo si presionó OK (Aceptar)
        Optional<ButtonType> respuesta = confirmacion.showAndWait();
        if (respuesta.isPresent() && respuesta.get() == ButtonType.OK) {
            try {
                repository.eliminar(seleccionada);
                tablaCiclos.refresh();
                mostrarMensaje("Ficha " + seleccionada.getCodigoFicha() + " eliminada correctamente.");
            } catch (PersistenciaException e) {
                mostrarMensaje("Error al eliminar: " + e.getMessage());
            }
        }
    }

    /**
     * Carga formulario-view.fxml, le inyecta el repositorio, la ficha a editar (o null) y un callback
     * para mensajes, y lo abre como ventana modal bloqueante (showAndWait).
     */
    private void abrirFormulario(Ciclo cicloAEditar) {
        try {
            // Localiza el archivo FXML en el classpath
            URL vista = getClass().getResource(VISTA_FORMULARIO);
            if (vista == null) {
                throw new IllegalStateException("No se encontró la vista del formulario: " + VISTA_FORMULARIO);
            }
            FXMLLoader loader = new FXMLLoader(vista);
            Parent root = loader.load();

            // Obtiene la instancia de FormularioController creada por el FXMLLoader y le pasa los datos
            FormularioController controller = loader.getController();
            controller.inicializarDatos(repository, cicloAEditar, this::mostrarMensaje);

            // Crea una nueva ventana (Stage) modal que bloquea la interacción con la ventana principal hasta cerrarse
            Stage stage = new Stage();
            stage.setTitle(cicloAEditar == null ? "Nueva Ficha — CicloRuta" : "Editar Ficha " + cicloAEditar.getCodigoFicha());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setResizable(false);
            stage.setScene(new Scene(root));
            stage.showAndWait(); // Pausa este método hasta que el usuario guarde o cancele el formulario

            // Al volver del formulario, refresca la vista de celdas (por si cambió un estado/color) y recalcula totales
            tablaCiclos.refresh();
            actualizarIndicadores();
        } catch (IOException e) {
            mostrarMensaje("Error al abrir el formulario: " + e.getMessage());
        }
    }

    /**
     * Actualiza el texto de la etiqueta de estado ubicada en la esquina inferior izquierda.
     */
    private void mostrarMensaje(String mensaje) {
        lblMensaje.setText(mensaje);
    }
}
