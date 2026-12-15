package org.example.taller_cicloruta.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.example.taller_cicloruta.dao.CicloRepository;
import org.example.taller_cicloruta.dao.PersistenciaException;
import org.example.taller_cicloruta.model.*;

import java.util.Optional;
import java.util.function.Consumer;

public class FormularioController {

    private static final String TIPO_BICICLETA = "BICICLETA";
    private static final String TIPO_SCOOTER = "SCOOTER";
    private static final String TIPO_CARGA = "CARGA";

    @FXML private TextField txtRutCiclista;
    @FXML private Button btnBuscarRut;
    @FXML private TextField txtNombreCiclista;
    @FXML private TextField txtTelefonoCiclista;

    @FXML private ComboBox<String> cmbTipo;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtMarca;
    @FXML private TextField txtModelo;
    @FXML private TextField txtAnio;
    @FXML private TextField txtKilometros;
    @FXML private ComboBox<String> cmbEstado;
    @FXML private CheckBox chkCadena;

    @FXML private VBox boxBicicleta;
    @FXML private TextField txtVelocidades;
    @FXML private ComboBox<String> cmbModalidad;

    @FXML private VBox boxScooter;
    @FXML private TextField txtPotencia;
    @FXML private ComboBox<String> cmbNeumatico;

    @FXML private VBox boxCarga;
    @FXML private TextField txtCapacidadCarga;
    @FXML private TextField txtCantidadRuedas;

    @FXML private Label lblErrorFormulario;

    private CicloRepository repository;
    private Ciclo cicloEnEdicion;
    private Consumer<String> onMensajePrincipal;

    @FXML
    private void initialize() {
        cmbTipo.setItems(FXCollections.observableArrayList(TIPO_BICICLETA, TIPO_SCOOTER, TIPO_CARGA));
        cmbEstado.setItems(FXCollections.observableArrayList(
                Ciclo.ESTADO_RECIBIDO, Ciclo.ESTADO_EN_AJUSTE, Ciclo.ESTADO_LISTO, Ciclo.ESTADO_ENTREGADO
        ));
        cmbModalidad.setItems(FXCollections.observableArrayList("URBANA", "RUTA", "MONTANA"));
        cmbNeumatico.setItems(FXCollections.observableArrayList("SOLIDO", "CAMARA", "TUBELESS"));

        cmbTipo.valueProperty().addListener((obs, anterior, actual) -> actualizarCamposPorTipo());
        cmbTipo.setValue(TIPO_BICICLETA);
    }

    public void inicializarDatos(CicloRepository repository, Ciclo cicloAEditar, Consumer<String> onMensajePrincipal) {
        this.repository = repository;
        this.cicloEnEdicion = cicloAEditar;
        this.onMensajePrincipal = onMensajePrincipal;

        if (cicloAEditar != null) {
            cmbTipo.setValue(cicloAEditar.getTipo());
            cmbTipo.setDisable(true);
            txtCodigo.setText(cicloAEditar.getCodigoFicha());
            txtCodigo.setDisable(true);

            txtRutCiclista.setText(cicloAEditar.getCiclista().getRut());
            txtRutCiclista.setDisable(true);
            btnBuscarRut.setDisable(true);
            txtNombreCiclista.setText(cicloAEditar.getCiclista().getNombreCompleto());
            txtTelefonoCiclista.setText(cicloAEditar.getCiclista().getTelefono());

            txtMarca.setText(cicloAEditar.getMarca());
            txtModelo.setText(cicloAEditar.getModelo());
            txtAnio.setText(String.valueOf(cicloAEditar.getAnioFabricacion()));
            txtKilometros.setText(String.valueOf(cicloAEditar.getKilometrosRecorridos()));
            cmbEstado.setValue(cicloAEditar.getEstado());
            cmbEstado.setDisable(false);

            if (cicloAEditar instanceof TransmisionMecanica conCadena) {
                chkCadena.setSelected(conCadena.isRequiereMantencionCadena());
            }

            if (cicloAEditar instanceof Bicicleta bici) {
                txtVelocidades.setText(String.valueOf(bici.getCantidadVelocidades()));
                cmbModalidad.setValue(bici.getModalidad());
            } else if (cicloAEditar instanceof ScooterElectrico scooter) {
                txtPotencia.setText(String.valueOf(scooter.getPotenciaMotor()));
                cmbNeumatico.setValue(scooter.getTipoNeumatico());
            } else if (cicloAEditar instanceof BicicletaCarga carga) {
                txtCapacidadCarga.setText(String.valueOf(carga.getCapacidadCarga()));
                txtCantidadRuedas.setText(String.valueOf(carga.getCantidadRuedas()));
            }
        } else {
            cmbEstado.setValue(Ciclo.ESTADO_RECIBIDO);
            cmbEstado.setDisable(true);
        }
    }

    private void actualizarCamposPorTipo() {
        String tipo = cmbTipo.getValue();
        boolean esBici = TIPO_BICICLETA.equals(tipo);
        boolean esScooter = TIPO_SCOOTER.equals(tipo);
        boolean esCarga = TIPO_CARGA.equals(tipo);

        boxBicicleta.setVisible(esBici);
        boxBicicleta.setManaged(esBici);
        boxBicicleta.setDisable(!esBici);

        boxScooter.setVisible(esScooter);
        boxScooter.setManaged(esScooter);
        boxScooter.setDisable(!esScooter);

        boxCarga.setVisible(esCarga);
        boxCarga.setManaged(esCarga);
        boxCarga.setDisable(!esCarga);

        boolean tieneCadena = esBici || esCarga;
        chkCadena.setDisable(!tieneCadena);
        if (!tieneCadena) {
            chkCadena.setSelected(false);
        }
    }

    @FXML
    private void onBuscarRut() {
        String rut = txtRutCiclista.getText();
        if (rut == null || rut.trim().isEmpty()) {
            lblErrorFormulario.setText("Ingrese el RUT del ciclista antes de buscar.");
            return;
        }
        try {
            Optional<Ciclista> encontrado = repository.buscarCiclistaPorRut(rut);
            if (encontrado.isPresent()) {
                txtRutCiclista.setText(encontrado.get().getRut());
                txtNombreCiclista.setText(encontrado.get().getNombreCompleto());
                txtTelefonoCiclista.setText(encontrado.get().getTelefono());
                lblErrorFormulario.setText("Ciclista encontrado: " + encontrado.get().getNombreCompleto());
            } else {
                lblErrorFormulario.setText("RUT no registrado. Complete los datos para crear el ciclista.");
            }
        } catch (PersistenciaException e) {
            lblErrorFormulario.setText(e.getMessage());
        }
    }

    @FXML
    private void onGuardar() {
        try {
            Ciclista ciclista = new Ciclista(
                    txtRutCiclista.getText(),
                    txtNombreCiclista.getText(),
                    txtTelefonoCiclista.getText()
            );

            int anio = leerEntero(txtAnio.getText(), "Año de fabricación");
            int km = leerEntero(txtKilometros.getText(), "Kilómetros recorridos");
            String tipo = cmbTipo.getValue();
            String estadoDestino = cmbEstado.getValue();

            if (cicloEnEdicion != null) {
                cicloEnEdicion.setEstado(estadoDestino);
            }

            Ciclo ciclo = switch (tipo) {
                case TIPO_BICICLETA -> new Bicicleta(
                        txtCodigo.getText(), txtMarca.getText(), txtModelo.getText(),
                        anio, km, estadoDestino, ciclista,
                        leerEntero(txtVelocidades.getText(), "Velocidades"),
                        cmbModalidad.getValue(),
                        chkCadena.isSelected()
                );
                case TIPO_SCOOTER -> new ScooterElectrico(
                        txtCodigo.getText(), txtMarca.getText(), txtModelo.getText(),
                        anio, km, estadoDestino, ciclista,
                        leerEntero(txtPotencia.getText(), "Potencia motor"),
                        cmbNeumatico.getValue()
                );
                case TIPO_CARGA -> new BicicletaCarga(
                        txtCodigo.getText(), txtMarca.getText(), txtModelo.getText(),
                        anio, km, estadoDestino, ciclista,
                        leerDecimal(txtCapacidadCarga.getText(), "Capacidad de carga"),
                        leerEntero(txtCantidadRuedas.getText(), "Cantidad de ruedas"),
                        chkCadena.isSelected()
                );
                default -> throw new IllegalArgumentException("Debe seleccionar un tipo de ciclo.");
            };

            if (cicloEnEdicion == null) {
                repository.registrar(ciclo);
                if (onMensajePrincipal != null) {
                    onMensajePrincipal.accept("Ficha " + ciclo.getCodigoFicha() + " registrada correctamente.");
                }
            } else {
                repository.actualizar(ciclo);
                if (onMensajePrincipal != null) {
                    onMensajePrincipal.accept("Ficha " + ciclo.getCodigoFicha() + " actualizada correctamente.");
                }
            }
            cerrarVentana();
        } catch (IllegalArgumentException | IllegalStateException | PersistenciaException e) {
            lblErrorFormulario.setText(e.getMessage());
        }
    }

    @FXML
    private void onCancelar() {
        cerrarVentana();
    }

    private int leerEntero(String texto, String campo) {
        if (texto == null || texto.trim().isEmpty()) {
            throw new IllegalArgumentException(campo + ": no puede estar vacío.");
        }
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(campo + ": debe ser un número entero válido.");
        }
    }

    private double leerDecimal(String texto, String campo) {
        if (texto == null || texto.trim().isEmpty()) {
            throw new IllegalArgumentException(campo + ": no puede estar vacío.");
        }
        try {
            return Double.parseDouble(texto.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(campo + ": debe ser un número decimal válido.");
        }
    }

    private void cerrarVentana() {
        Stage stage = (Stage) txtCodigo.getScene().getWindow();
        stage.close();
    }
}