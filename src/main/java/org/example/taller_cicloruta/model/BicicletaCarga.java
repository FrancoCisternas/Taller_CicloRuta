// Define el paquete del modelo de dominio donde se implementan las entidades y reglas de negocio
package org.example.taller_cicloruta.model;

/**
 * Subclase concreta que representa una Bicicleta de Carga (cargo bike / triciclo de reparto)
 * atendida en el taller.
 * - Hereda de 'Ciclo' compartiendo código, marca, modelo, año, kilometraje, estado y ciclista.
 * - Implementa 'TransmisionMecanica' porque utiliza cadena reforzada para traccionar peso.
 */
public class BicicletaCarga extends Ciclo implements TransmisionMecanica {

    // Constantes tarifarias propias de este tipo de vehículo
    private static final int COSTO_BASE = 40000;      // Tarifa base fija por estructura de carga ($40.000 CLP)
    private static final int CARGO_POR_RUEDA = 8000;  // Recargo adicional por cada rueda alineada/revisada ($8.000 CLP)

    // --- ATRIBUTOS PROPIOS Y ENCAPSULADOS (private) DE BICICLETA DE CARGA ---
    private double capacidadCarga;            // Peso máximo soportado en kilogramos (validado entre 0 y 150 kg)
    private int cantidadRuedas;               // Número de ruedas del vehículo (validado entre 2 y 4 ruedas)
    private boolean requiereMantencionCadena; // Indica si se incluye servicio adicional de cadena reforzada

    /**
     * Constructor vacío estándar (JavaBeans).
     */
    public BicicletaCarga() {
    }

    /**
     * Constructor completo: recibe los datos generales y los específicos de carga.
     * Reutiliza la lógica de validación de la superclase mediante super(...) y delega
     * las validaciones propias a sus setters encapsulados.
     */
    public BicicletaCarga(String codigoFicha, String marca, String modelo,
                          int anioFabricacion, int kilometrosRecorridos,
                          String estado, Ciclista ciclista,
                          double capacidadCarga, int cantidadRuedas,
                          boolean requiereMantencionCadena) {
        // Inicializa y valida los atributos comunes en la superclase abstracta Ciclo
        super(codigoFicha, marca, modelo, anioFabricacion, kilometrosRecorridos, estado, ciclista);
        // Valida y asigna los atributos exclusivos de BicicletaCarga
        setCapacidadCarga(capacidadCarga);
        setCantidadRuedas(cantidadRuedas);
        setRequiereMantencionCadena(requiereMantencionCadena);
    }

    // --- GETTERS Y SETTERS CON VALIDACIÓN DE DOMINIO ---

    public double getCapacidadCarga() {
        return capacidadCarga;
    }

    /**
     * Valida que la capacidad máxima de carga esté dentro del rango físico permitido (0 a 150 kg).
     * Lanza IllegalArgumentException si el usuario ingresa un peso negativo o excesivo.
     */
    public void setCapacidadCarga(double capacidadCarga) {
        if (capacidadCarga < 0 || capacidadCarga > 150) {
            throw new IllegalArgumentException("La capacidad de carga debe estar entre 0 y 150 kg.");
        }
        this.capacidadCarga = capacidadCarga;
    }

    public int getCantidadRuedas() {
        return cantidadRuedas;
    }

    /**
     * Valida que la bicicleta de carga tenga entre 2 ruedas (cargo larga) y 4 ruedas (cuadriciclo de reparto).
     */
    public void setCantidadRuedas(int cantidadRuedas) {
        if (cantidadRuedas < 2 || cantidadRuedas > 4) {
            throw new IllegalArgumentException("La cantidad de ruedas debe estar entre 2 y 4.");
        }
        this.cantidadRuedas = cantidadRuedas;
    }

    // --- MÉTODOS OBLIGATORIOS DE LA INTERFAZ TransmisionMecanica ---

    @Override
    public boolean isRequiereMantencionCadena() {
        return requiereMantencionCadena;
    }

    @Override
    public void setRequiereMantencionCadena(boolean requiereMantencionCadena) {
        this.requiereMantencionCadena = requiereMantencionCadena;
    }

    /**
     * Implementación del contrato TransmisionMecanica:
     * detalla la pauta de mantenimiento adaptada a la capacidad de carga del vehículo.
     */
    @Override
    public String obtenerPautaTransmision() {
        if (requiereMantencionCadena) {
            return "Tensión y lubricación de cadena reforzada (" + capacidadCarga + " kg).";
        }
        return "Sin servicio adicional de cadena.";
    }

    // --- MÉTODOS SOBRESCRITOS DE LA SUPERCLASE Ciclo (POLIMORFISMO) ---

    /**
     * Regla de formato de código exclusiva para bicicletas de carga (invocada desde Ciclo.setCodigoFicha):
     * exige el prefijo "CAR" seguido exactamente de 3 dígitos (ej. CAR001).
     */
    @Override
    protected boolean validarFormatoCodigo(String codigo) {
        return codigo.matches("^CAR\\d{3}$");
    }

    /**
     * Calcula polimórficamente el costo total de mantención de una bicicleta de carga:
     * - Parte de $40.000 (COSTO_BASE).
     * - Suma $8.000 multiplicado por la cantidad de ruedas (ej. 3 ruedas = +$24.000).
     * - Si requiere mantención de cadena, suma $4.500 (constante COSTO_LUBRICACION_CADENA de la interfaz).
     */
    @Override
    public int calcularCostoMantencion() {
        int costo = COSTO_BASE + (CARGO_POR_RUEDA * cantidadRuedas);
        if (requiereMantencionCadena) {
            costo += COSTO_LUBRICACION_CADENA;
        }
        return costo;
    }

    /**
     * Devuelve el identificador de tipo usado por la tabla principal, los filtros y el DAO.
     */
    @Override
    public String getTipo() {
        return "CARGA";
    }

    /**
     * Construye el texto resumido para la columna "Detalle Específico" de la TableView
     * (ej. "120.0 kg | 3 ruedas + Cadena").
     */
    @Override
    public String getDetalleEspecifico() {
        return capacidadCarga + " kg | " + cantidadRuedas + " ruedas" + (requiereMantencionCadena ? " + Cadena" : "");
    }
}