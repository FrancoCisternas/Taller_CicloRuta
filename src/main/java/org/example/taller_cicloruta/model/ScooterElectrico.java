// Define el paquete del modelo de dominio donde residen las entidades y reglas de negocio
package org.example.taller_cicloruta.model;

/**
 * Subclase concreta que representa un Scooter Eléctrico atendido en el taller.
 * - Hereda de 'Ciclo' reutilizando código, marca, modelo, año, kilometraje, estado y ciclista.
 * - A diferencia de Bicicleta y BicicletaCarga, NO implementa 'TransmisionMecanica' porque
 *   es impulsado por motor eléctrico directo y carece de cadena (cumple segregación de interfaces).
 */
public class ScooterElectrico extends Ciclo {

    // Tarifa base fija de mantención eléctrica para cualquier scooter ($30.000 CLP)
    private static final int COSTO_BASE = 30000;

    // --- ATRIBUTOS PROPIOS Y ENCAPSULADOS (private) DE SCOOTER ELÉCTRICO ---
    private int potenciaMotor;    // Potencia nominal del motor en Watts (validada entre 250 W y 3000 W)
    private String tipoNeumatico; // Tipo de rueda: SOLIDO, CAMARA o TUBELESS

    /**
     * Constructor vacío estándar (JavaBeans).
     */
    public ScooterElectrico() {
    }

    /**
     * Constructor completo: recibe los atributos generales de Ciclo y los específicos del scooter.
     * Delega las validaciones comunes a super(...) y las propias a sus setters encapsulados.
     */
    public ScooterElectrico(String codigoFicha, String marca, String modelo,
                            int anioFabricacion, int kilometrosRecorridos,
                            String estado, Ciclista ciclista,
                            int potenciaMotor, String tipoNeumatico) {
        // Inicializa y valida los datos comunes en la superclase abstracta Ciclo
        super(codigoFicha, marca, modelo, anioFabricacion, kilometrosRecorridos, estado, ciclista);
        // Valida y asigna los atributos exclusivos de ScooterElectrico
        setPotenciaMotor(potenciaMotor);
        setTipoNeumatico(tipoNeumatico);
    }

    // --- GETTERS Y SETTERS CON VALIDACIÓN DE DOMINIO ---

    public int getPotenciaMotor() {
        return potenciaMotor;
    }

    /**
     * Valida que la potencia del motor esté dentro del rango técnico permitido (250 W a 3000 W).
     * Lanza IllegalArgumentException si el valor ingresado es menor o mayor al rango.
     */
    public void setPotenciaMotor(int potenciaMotor) {
        if (potenciaMotor < 250 || potenciaMotor > 3000) {
            throw new IllegalArgumentException("La potencia del motor debe estar entre 250 y 3000 W.");
        }
        this.potenciaMotor = potenciaMotor;
    }

    public String getTipoNeumatico() {
        return tipoNeumatico;
    }

    /**
     * Valida y normaliza el tipo de neumático:
     * convierte a mayúsculas y quita tildes ("Sólido" -> "SOLIDO", "Cámara" -> "CAMARA")
     * para garantizar consistencia con los valores permitidos en MySQL y en la UI.
     */
    public void setTipoNeumatico(String tipoNeumatico) {
        if (tipoNeumatico == null || tipoNeumatico.trim().isEmpty()) {
            throw new IllegalArgumentException("El tipo de neumático es obligatorio.");
        }
        String norm = tipoNeumatico.trim().toUpperCase().replace("Ó", "O").replace("Á", "A");
        if (!norm.equals("SOLIDO") && !norm.equals("CAMARA") && !norm.equals("TUBELESS")) {
            throw new IllegalArgumentException("Tipo de neumático inválido (use SOLIDO, CAMARA o TUBELESS).");
        }
        this.tipoNeumatico = norm;
    }

    // --- MÉTODOS SOBRESCRITOS DE LA SUPERCLASE Ciclo (POLIMORFISMO) ---

    /**
     * Regla de formato de código exclusiva para scooters (invocada desde Ciclo.setCodigoFicha):
     * exige el prefijo "SCO" seguido exactamente de 3 dígitos (ej. SCO001).
     */
    @Override
    protected boolean validarFormatoCodigo(String codigo) {
        return codigo.matches("^SCO\\d{3}$");
    }

    /**
     * Calcula polimórficamente el costo total de mantención de un scooter eléctrico:
     * - Parte de $30.000 (COSTO_BASE).
     * - Si el motor supera los 800 W (alta potencia/alto voltaje), suma un recargo de $9.000 ($39.000 total).
     * - No aplica cargo de cadena porque este vehículo no implementa TransmisionMecanica.
     */
    @Override
    public int calcularCostoMantencion() {
        if (potenciaMotor > 800) {
            return COSTO_BASE + 9000;
        }
        return COSTO_BASE;
    }

    /**
     * Devuelve el identificador de tipo usado por la tabla principal, los filtros y el DAO.
     */
    @Override
    public String getTipo() {
        return "SCOOTER";
    }

    /**
     * Construye el texto resumido para la columna "Detalle Específico" de la TableView
     * (ej. "1000 W | Neumático TUBELESS").
     */
    @Override
    public String getDetalleEspecifico() {
        return potenciaMotor + " W | Neumático " + tipoNeumatico;
    }
}