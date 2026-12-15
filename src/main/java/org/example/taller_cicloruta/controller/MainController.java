package org.example.taller_cicloruta.controller;


import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.example.taller_cicloruta.dao.CicloRepository;
import org.example.taller_cicloruta.dao.PersistenciaException;
import org.example.taller_cicloruta.model.Ciclo;

import java.io.IOException;
import java.net.URL;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Optional;

/**
 * Controlador de la ventana principal de CicloRuta.
 * Trabaja únicamente con CicloRepository (IE 2.7.1).
 */
public class MainController {

    private static final String VISTA_FORMULARIO = "/org/example/taller_cicloruta/view/formulario-view.fxml";

    @FXML private TextField txtBuscar;
    @FXML private ComboBox<String> cmbFiltroTipo;
    @FXML private TableView<Ciclo> tablaCiclos;
    @FXML private TableColumn<Ciclo, String> colCodigo;
    @FXML private TableColumn<Ciclo, String> colTipo;
    @FXML private TableColumn<Ciclo, String> colVehiculo;
    @FXML private TableColumn<Ciclo, String> colDetalle;
    @FXML private TableColumn<Ciclo, String> colCiclista;
    @FXML private TableColumn<Ciclo, String> colEstado;
    @FXML private TableColumn<Ciclo, Number> colCosto;

    @FXML private Label lblTotalRegistros;
    @FXML private Label lblSumaValores;
    @FXML private Label lblMensaje;

    private final CicloRepository repository = new CicloRepository();
    private FilteredList<Ciclo> ciclosFiltrados;
    private final NumberFormat formatoPesos = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL"));

    @FXML
    private void initialize() {
        cmbFiltroTipo.setItems(FXCollections.observableArrayList("TODOS", "BICICLETA", "SCOOTER", "CARGA"));
        cmbFiltroTipo.setValue("TODOS");

        configurarTabla();
        cargarCiclos();
    }

    private void configurarTabla() {
        colCodigo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCodigoFicha()));
        colTipo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTipo()));
        colVehiculo.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getMarca() + " " + d.getValue().getModelo() + " (" + d.getValue().getAnioFabricacion() + ")"
        ));
        colDetalle.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDetalleEspecifico()));
        colCiclista.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCiclista().toString()));
        colEstado.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEstado()));
        colCosto.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().calcularCostoMantencion()));

        colCosto.setCellFactory(columna -> new TableCell<>() {
            @Override
            protected void updateItem(Number valor, boolean vacia) {
                super.updateItem(valor, vacia);
                setText(vacia || valor == null ? null : "$" + formatoPesos.format(valor.intValue()));
            }
        });

        tablaCiclos.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Ciclo item, boolean vacia) {
                super.updateItem(item, vacia);
                if (item == null || vacia) {
                    setStyle("");
                } else {
                    switch (item.getEstado()) {
                        case Ciclo.ESTADO_RECIBIDO -> setStyle("-fx-background-color: #fff3cd;");
                        case Ciclo.ESTADO_EN_AJUSTE -> setStyle("-fx-background-color: #cfe2ff;");
                        case Ciclo.ESTADO_LISTO -> setStyle("-fx-background-color: #d1e7dd;");
                        case Ciclo.ESTADO_ENTREGADO -> setStyle("-fx-background-color: #e2e3e5;");
                        default -> setStyle("");
                    }
                }
            }
        });

        ciclosFiltrados = new FilteredList<>(repository.getCiclos(), p -> true);
        txtBuscar.textProperty().addListener((obs, ant, act) -> aplicarFiltros());
        cmbFiltroTipo.valueProperty().addListener((obs, ant, act) -> aplicarFiltros());

        SortedList<Ciclo> ciclosOrdenados = new SortedList<>(ciclosFiltrados);
        ciclosOrdenados.comparatorProperty().bind(tablaCiclos.comparatorProperty());
        tablaCiclos.setItems(ciclosOrdenados);

        repository.getCiclos().addListener((ListChangeListener<Ciclo>) c -> actualizarIndicadores());
    }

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

    private void aplicarFiltros() {
        String texto = (txtBuscar.getText() == null) ? "" : txtBuscar.getText().trim().toLowerCase();
        String tipo = cmbFiltroTipo.getValue();

        ciclosFiltrados.setPredicate(ciclo -> {
            boolean coincideTipo = "TODOS".equals(tipo) || ciclo.getTipo().equalsIgnoreCase(tipo);
            if (!coincideTipo) return false;
            if (texto.isEmpty()) return true;

            return ciclo.getCodigoFicha().toLowerCase().contains(texto)
                    || ciclo.getCiclista().getRut().toLowerCase().contains(texto)
                    || ciclo.getCiclista().getNombreCompleto().toLowerCase().contains(texto);
        });
    }

    private void actualizarIndicadores() {
        int total = repository.getCiclos().size();
        int suma = repository.getCiclos().stream()
                .mapToInt(Ciclo::calcularCostoMantencion)
                .sum();
        lblTotalRegistros.setText("Fichas registradas: " + total);
        lblSumaValores.setText("Suma total mantenciones: $" + formatoPesos.format(suma));
    }

    @FXML
    private void onNuevo() {
        abrirFormulario(null);
    }

    @FXML
    private void onEditar() {
        Ciclo seleccionada = tablaCiclos.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarMensaje("Debe seleccionar una ficha de la tabla para editarla.");
            return;
        }
        abrirFormulario(seleccionada);
    }

    @FXML
    private void onEliminar() {
        Ciclo seleccionada = tablaCiclos.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarMensaje("Debe seleccionar una ficha de la tabla para eliminarla.");
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar eliminación");
        confirmacion.setHeaderText("¿Eliminar la ficha " + seleccionada.getCodigoFicha() + "?");
        confirmacion.setContentText("Vehículo: " + seleccionada.getMarca() + " " + seleccionada.getModelo());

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

    private void abrirFormulario(Ciclo cicloAEditar) {
        try {
            URL vista = getClass().getResource(VISTA_FORMULARIO);
            if (vista == null) {
                throw new IllegalStateException("No se encontró la vista del formulario: " + VISTA_FORMULARIO);
            }
            FXMLLoader loader = new FXMLLoader(vista);
            Parent root = loader.load();

            FormularioController controller = loader.getController();
            controller.inicializarDatos(repository, cicloAEditar, this::mostrarMensaje);

            Stage stage = new Stage();
            stage.setTitle(cicloAEditar == null ? "Nueva Ficha — CicloRuta" : "Editar Ficha " + cicloAEditar.getCodigoFicha());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setResizable(false);
            stage.setScene(new Scene(root));
            stage.showAndWait();

            tablaCiclos.refresh();
            actualizarIndicadores();
        } catch (IOException e) {
            mostrarMensaje("Error al abrir el formulario: " + e.getMessage());
        }
    }

    private void mostrarMensaje(String mensaje) {
        lblMensaje.setText(mensaje);
    }
}

