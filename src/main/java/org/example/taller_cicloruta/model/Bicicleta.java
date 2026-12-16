// Define el paquete del modelo de dominio donde viven las entidades y reglas de negocio puras
package org.example.taller_cicloruta.model;

/**
 * Subclase concreta que representa una Bicicleta tradicional atendida en el taller.
 * - Hereda de 'Ciclo' (herencia simple) reutilizando los atributos y validaciones comunes.
 * - Implementa 'TransmisionMecanica' (contrato de interfaz) porque posee cadena y cambios.
 */
public class Bicicleta extends Ciclo implements TransmisionMecanica {

    // Tarifa base fija de mantención para cualquier bicicleta ($20.000 CLP)
    private static final int COSTO_BASE = 20000;

    // --- ATRIBUTOS PROPIOS Y ENCAPSULADOS (private) DE BICICLETA ---
    private int cantidadVelocidades;          // Número de cambios (validado entre 1 y 24)
    private String modalidad;                 // Tipo de uso: URBANA, RUTA o MONTANA
    private boolean requiereMantencionCadena; // Indica si el cliente solicitó limpieza/lubricación de cadena

    /**
     * Constructor vacío requerido por buenas prácticas de JavaBeans y serialización/reflexión.
     */
    public Bicicleta() {
    }

    /**
     * Constructor completo: inicializa tanto los datos heredados de Ciclo como los propios de Bicicleta.
     * Delega las validaciones a super(...) y a los setters propios para no repetir lógica (DRY).
     */
    public Bicicleta(String codigoFicha, String marca, String modelo,
                     int anioFabricacion, int kilometrosRecorridos,
                     String estado, Ciclista ciclista,
                     int cantidadVelocidades, String modalidad,
                     boolean requiereMantencionCadena) {
        // Llama al constructor de la superclase Ciclo (valida código, marca, modelo, año, km, estado y ciclista)
        super(codigoFicha, marca, modelo, anioFabricacion, kilometrosRecorridos, estado, ciclista);
        // Valida y asigna los atributos específicos de esta subclase
        setCantidadVelocidades(cantidadVelocidades);
        setModalidad(modalidad);
        setRequiereMantencionCadena(requiereMantencionCadena);
    }

    // --- GETTERS Y SETTERS CON VALIDACIÓN DE REGLAS DE NEGOCIO ---

    public int getCantidadVelocidades() {
        return cantidadVelocidades;
    }

    /**
     * Valida que la bicicleta tenga entre 1 (piñón fijo/single speed) y 24 velocidades.
     * Si el valor está fuera de rango, lanza IllegalArgumentException que captura el formulario.
     */
    public void setCantidadVelocidades(int cantidadVelocidades) {
        if (cantidadVelocidades < 1 || cantidadVelocidades > 24) {
            throw new IllegalArgumentException("La cantidad de velocidades debe estar entre 1 y 24.");
        }
        this.cantidadVelocidades = cantidadVelocidades;
    }

    public String getModalidad() {
        return modalidad;
    }

    /**
     * Valida y normaliza la modalidad de la bicicleta.
     * Convierte a mayúsculas y reemplaza "Ñ" por "N" (ej. "Montaña" -> "MONTANA") para evitar
     * problemas de codificación y asegurar coincidencia exacta con las reglas de tarifas y MySQL.
     */
    public void setModalidad(String modalidad) {
        if (modalidad == null || modalidad.trim().isEmpty()) {
            throw new IllegalArgumentException("La modalidad de la bicicleta es obligatoria.");
        }
        String norm = modalidad.trim().toUpperCase().replace("Ñ", "N");
        if (!norm.equals("URBANA") && !norm.equals("RUTA") && !norm.equals("MONTANA")) {
            throw new IllegalArgumentException("Modalidad inválida (use URBANA, RUTA o MONTANA).");
        }
        this.modalidad = norm;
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
     * Implementación del método de la interfaz TransmisionMecanica:
     * describe la pauta técnica aplicable a la cadena según las velocidades de la bicicleta.
     */
    @Override
    public String obtenerPautaTransmision() {
        if (requiereMantencionCadena) {
            return "Limpieza y lubricación de cadena (" + cantidadVelocidades + " velocidades).";
        }
        return "Sin servicio adicional de cadena.";
    }

    // --- MÉTODOS SOBRESCRITOS DE LA SUPERCLASE Ciclo (POLIMORFISMO) ---

    /**
     * Implementa la regla de formato de código exclusiva para bicicletas (Template Method desde Ciclo):
     * debe comenzar con "BIC" seguido exactamente de 3 dígitos numéricos (ej. BIC001).
     */
    @Override
    protected boolean validarFormatoCodigo(String codigo) {
        return codigo.matches("^BIC\\d{3}$");
    }

    /**
     * Calcula polimórficamente el costo total de mantención de una bicicleta:
     * - Parte de $20.000 (COSTO_BASE).
     * - Suma $6.000 si es de MONTANA (suspensión/barro) o resta $4.000 si es URBANA (mecánica simple);
     *   RUTA mantiene los $20.000 base.
     * - Si requiere mantención de cadena, suma la constante COSTO_LUBRICACION_CADENA ($4.500) de la interfaz.
     */
    @Override
    public int calcularCostoMantencion() {
        int costo = COSTO_BASE;
        if ("MONTANA".equals(modalidad)) {
            costo += 6000;
        } else if ("URBANA".equals(modalidad)) {
            costo -= 4000;
        }
        if (requiereMantencionCadena) {
            costo += COSTO_LUBRICACION_CADENA;
        }
        return costo;
    }

    /**
     * Identificador textual del tipo de vehículo usado por la tabla principal y los filtros.
     */
    @Override
    public String getTipo() {
        return "BICICLETA";
    }

    /**
     * Devuelve un resumen legible con los datos propios de la bicicleta para mostrar en la columna
     * "Detalle Específico" de la TableView (ej. "MONTANA | 21 vel. + Cadena").
     */
    @Override
    public String getDetalleEspecifico() {
        return modalidad + " | " + cantidadVelocidades + " vel." + (requiereMantencionCadena ? " + Cadena" : "");
    }
}