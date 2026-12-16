// Define el paquete al que pertenece este controlador dentro de la arquitectura MVC del proyecto
package org.example.taller_cicloruta.controller;

// Importaciones de JavaFX para listas observables, vinculación FXML, controles gráficos y ventanas (Stage)
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

// Importaciones de la capa de acceso a datos (Repository y excepción personalizada)
import org.example.taller_cicloruta.dao.CicloRepository;
import org.example.taller_cicloruta.dao.PersistenciaException;

// Importaciones de todas las clases del modelo (Ciclo, Ciclista, subclases e interfaz)
import org.example.taller_cicloruta.model.*;

// Utilidades estándar de Java: Optional (para búsquedas sin nulos) y Consumer (callback hacia la ventana principal)
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Controlador de la ventana secundaria modal (formulario-view.fxml).
 * Su responsabilidad es gestionar tanto la creación de una ficha nueva como la edición de una existente,
 * validando entradas del usuario y delegando el guardado al CicloRepository (Patrón MVC).
 */
public class FormularioController {

    // Constantes internas que representan los 3 tipos de vehículo permitidos
    private static final String TIPO_BICICLETA = "BICICLETA";
    private static final String TIPO_SCOOTER = "SCOOTER";
    private static final String TIPO_CARGA = "CARGA";

    // --- CONTROLES VINCULADOS DESDE EL ARCHIVO FXML (@FXML) ---
    // Sección de datos del cliente (Ciclista)
    @FXML private TextField txtRutCiclista;
    @FXML private Button btnBuscarRut;
    @FXML private TextField txtNombreCiclista;
    @FXML private TextField txtTelefonoCiclista;

    // Sección de datos comunes a cualquier vehículo (superclase Ciclo)
    @FXML private ComboBox<String> cmbTipo;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtMarca;
    @FXML private TextField txtModelo;
    @FXML private TextField txtAnio;
    @FXML private TextField txtKilometros;
    @FXML private ComboBox<String> cmbEstado;
    @FXML private CheckBox chkCadena; // Servicio adicional de transmisión mecánica (+$4.500)

    // Contenedor y campos exclusivos para Bicicleta
    @FXML private VBox boxBicicleta;
    @FXML private TextField txtVelocidades;
    @FXML private ComboBox<String> cmbModalidad;

    // Contenedor y campos exclusivos para Scooter Eléctrico
    @FXML private VBox boxScooter;
    @FXML private TextField txtPotencia;
    @FXML private ComboBox<String> cmbNeumatico;

    // Contenedor y campos exclusivos para Bicicleta de Carga
    @FXML private VBox boxCarga;
    @FXML private TextField txtCapacidadCarga;
    @FXML private TextField txtCantidadRuedas;

    // Etiqueta roja en la parte inferior del formulario para mostrar errores de validación o mensajes de búsqueda
    @FXML private Label lblErrorFormulario;

    // --- ATRIBUTOS DE ESTADO DEL CONTROLADOR ---
    // Referencia compartida al repositorio para consultar y persistir datos en MySQL
    private CicloRepository repository;
    // Si es null, estamos creando una ficha nueva; si contiene un objeto, estamos editando esa ficha
    private Ciclo cicloEnEdicion;
    // Función de retorno (callback) para enviar un mensaje de confirmación a la barra inferior de MainController
    private Consumer<String> onMensajePrincipal;

    /**
     * Método ejecutado automáticamente por JavaFX justo después de cargar formulario-view.fxml.
     * Prepara las opciones de los ComboBox y activa el listener que adapta el formulario según el tipo de ciclo.
     */
    @FXML
    private void initialize() {
        // Carga las listas cerradas de opciones en cada desplegable
        cmbTipo.setItems(FXCollections.observableArrayList(TIPO_BICICLETA, TIPO_SCOOTER, TIPO_CARGA));
        cmbEstado.setItems(FXCollections.observableArrayList(
                Ciclo.ESTADO_RECIBIDO, Ciclo.ESTADO_EN_AJUSTE, Ciclo.ESTADO_LISTO, Ciclo.ESTADO_ENTREGADO
        ));
        cmbModalidad.setItems(FXCollections.observableArrayList("URBANA", "RUTA", "MONTANA"));
        cmbNeumatico.setItems(FXCollections.observableArrayList("SOLIDO", "CAMARA", "TUBELESS"));

        // Escucha cada cambio en el selector de tipo para mostrar/ocultar los campos específicos dinámicamente
        cmbTipo.valueProperty().addListener((obs, anterior, actual) -> actualizarCamposPorTipo());

        // Selecciona BICICLETA por defecto al abrir el formulario
        cmbTipo.setValue(TIPO_BICICLETA);
    }

    /**
     * Método invocado desde MainController antes de mostrar la ventana.
     * Configura el formulario en "Modo Edición" si recibe un Ciclo, o en "Modo Creación" si recibe null.
     */
    public void inicializarDatos(CicloRepository repository, Ciclo cicloAEditar, Consumer<String> onMensajePrincipal) {
        this.repository = repository;
        this.cicloEnEdicion = cicloAEditar;
        this.onMensajePrincipal = onMensajePrincipal;

        if (cicloAEditar != null) {
            // --- MODO EDICIÓN ---
            // Bloquea el tipo, el código de ficha y el RUT porque son claves primarias/foráneas inmutables en la BD
            cmbTipo.setValue(cicloAEditar.getTipo());
            cmbTipo.setDisable(true);
            txtCodigo.setText(cicloAEditar.getCodigoFicha());
            txtCodigo.setDisable(true);

            txtRutCiclista.setText(cicloAEditar.getCiclista().getRut());
            txtRutCiclista.setDisable(true);
            btnBuscarRut.setDisable(true);

            // Precarga nombre y teléfono del ciclista (estos sí se pueden actualizar)
            txtNombreCiclista.setText(cicloAEditar.getCiclista().getNombreCompleto());
            txtTelefonoCiclista.setText(cicloAEditar.getCiclista().getTelefono());

            // Precarga los datos comunes de la superclase Ciclo
            txtMarca.setText(cicloAEditar.getMarca());
            txtModelo.setText(cicloAEditar.getModelo());
            txtAnio.setText(String.valueOf(cicloAEditar.getAnioFabricacion()));
            txtKilometros.setText(String.valueOf(cicloAEditar.getKilometrosRecorridos()));

            // Habilita el selector de estado para poder avanzar la etapa del servicio en el taller
            cmbEstado.setValue(cicloAEditar.getEstado());
            cmbEstado.setDisable(false);

            // Si el vehículo implementa la interfaz TransmisionMecanica (Bicicleta o Carga), marca el CheckBox si corresponde
            if (cicloAEditar instanceof TransmisionMecanica conCadena) {
                chkCadena.setSelected(conCadena.isRequiereMantencionCadena());
            }

            // Según la subclase real del objeto, rellena los campos específicos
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
            // --- MODO CREACIÓN (NUEVA FICHA) ---
            // Por regla de negocio (C6), todo vehículo nuevo ingresa obligatoriamente en estado RECIBIDO
            cmbEstado.setValue(Ciclo.ESTADO_RECIBIDO);
            cmbEstado.setDisable(true);
        }
    }

    /**
     * Adapta la interfaz gráfica en tiempo real según el tipo de vehículo seleccionado.
     * Muestra solo el bloque de campos correspondiente y deshabilita el servicio de cadena para Scooters.
     */
    private void actualizarCamposPorTipo() {
        String tipo = cmbTipo.getValue();
        boolean esBici = TIPO_BICICLETA.equals(tipo);
        boolean esScooter = TIPO_SCOOTER.equals(tipo);
        boolean esCarga = TIPO_CARGA.equals(tipo);

        // setVisible oculta visualmente; setManaged(false) hace que el VBox no ocupe espacio vacío en la ventana
        boxBicicleta.setVisible(esBici);
        boxBicicleta.setManaged(esBici);
        boxBicicleta.setDisable(!esBici);

        boxScooter.setVisible(esScooter);
        boxScooter.setManaged(esScooter);
        boxScooter.setDisable(!esScooter);

        boxCarga.setVisible(esCarga);
        boxCarga.setManaged(esCarga);
        boxCarga.setDisable(!esCarga);

        // Cumple requisito C3: solo Bicicleta y BicicletaCarga tienen transmisión mecánica por cadena
        boolean tieneCadena = esBici || esCarga;
        chkCadena.setDisable(!tieneCadena);
        if (!tieneCadena) {
            chkCadena.setSelected(false); // Desmarca la casilla si el usuario cambia a Scooter
        }
    }

    /**
     * Evento del botón "Buscar RUT": consulta en MySQL si el cliente ya vino anteriormente al taller.
     * Si existe, autocompleta su nombre y teléfono para agilizar el registro.
     */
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
                // Rellena los campos con los datos recuperados desde la tabla 'ciclista'
                txtRutCiclista.setText(encontrado.get().getRut());
                txtNombreCiclista.setText(encontrado.get().getNombreCompleto());
                txtTelefonoCiclista.setText(encontrado.get().getTelefono());
                lblErrorFormulario.setText("Ciclista encontrado: " + encontrado.get().getNombreCompleto());
            } else {
                lblErrorFormulario.setText("RUT no registrado. Complete los datos para crear el ciclista.");
            }
        } catch (PersistenciaException e) {
            // Muestra error amigable si falla la consulta a la base de datos
            lblErrorFormulario.setText(e.getMessage());
        }
    }

    /**
     * Evento del botón "Guardar ficha":
     * 1. Valida datos del Ciclista y convierte campos numéricos.
     * 2. Verifica la transición secuencial de estado (si es edición).
     * 3. Instancia la subclase correspondiente (Bicicleta, ScooterElectrico o BicicletaCarga).
     * 4. Envía el objeto al Repository para validar reglas R2/R3 y guardar en MySQL.
     */
    @FXML
    private void onGuardar() {
        try {
            // Construye el objeto Ciclista (su constructor ejecuta las validaciones de RUT, nombre y teléfono)
            Ciclista ciclista = new Ciclista(
                    txtRutCiclista.getText(),
                    txtNombreCiclista.getText(),
                    txtTelefonoCiclista.getText()
            );

            // Convierte las entradas de texto a números enteros controlando valores vacíos o no numéricos
            int anio = leerEntero(txtAnio.getText(), "Año de fabricación");
            int km = leerEntero(txtKilometros.getText(), "Kilómetros recorridos");
            String tipo = cmbTipo.getValue();
            String estadoDestino = cmbEstado.getValue();

            // Si estamos editando, valida primero que el cambio de estado respete el orden (RECIBIDO -> EN_AJUSTE -> LISTO -> ENTREGADO)
            if (cicloEnEdicion != null) {
                cicloEnEdicion.setEstado(estadoDestino);
            }

            // Instancia polimórficamente la subclase exacta según el tipo elegido en el formulario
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

            // Decide si debe insertar un nuevo registro o actualizar uno existente en el Repository y MySQL
            if (cicloEnEdicion == null) {
                repository.registrar(ciclo); // Valida código único, tope por tipo (R3) y máximo 5 por ciclista (R2)
                if (onMensajePrincipal != null) {
                    onMensajePrincipal.accept("Ficha " + ciclo.getCodigoFicha() + " registrada correctamente.");
                }
            } else {
                repository.actualizar(ciclo);
                if (onMensajePrincipal != null) {
                    onMensajePrincipal.accept("Ficha " + ciclo.getCodigoFicha() + " actualizada correctamente.");
                }
            }

            // Cierra la ventana modal tras guardar exitosamente
            cerrarVentana();
        } catch (IllegalArgumentException | IllegalStateException | PersistenciaException e) {
            // Captura cualquier regla de negocio, formato inválido o error SQL y lo muestra en rojo sin cerrar la ventana
            lblErrorFormulario.setText(e.getMessage());
        }
    }

    /**
     * Evento del botón "Cancelar": descarta los cambios y cierra la ventana modal.
     */
    @FXML
    private void onCancelar() {
        cerrarVentana();
    }

    /**
     * Método auxiliar que convierte un texto ingresado por el usuario en un número entero (int),
     * lanzando un mensaje claro con el nombre del campo si está vacío o contiene letras.
     */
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

    /**
     * Método auxiliar que convierte un texto en número decimal (double),
     * aceptando tanto punto como coma decimal (ej. 45.5 o 45,5 kg).
     */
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

    /**
     * Obtiene la referencia a la ventana actual (Stage) a partir de un control gráfico y la cierra.
     */
    private void cerrarVentana() {
        Stage stage = (Stage) txtCodigo.getScene().getWindow();
        stage.close();
    }
}