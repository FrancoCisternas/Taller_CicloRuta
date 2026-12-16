// Define el paquete del modelo de dominio donde reside la jerarquía principal del proyecto
package org.example.taller_cicloruta.model;

// Importa Year del paquete java.time para validar dinámicamente que el año de fabricación no supere el año actual
import java.time.Year;

/**
 * Superclase abstracta que representa cualquier vehículo atendido en el Taller CicloRuta.
 * Es 'abstract' porque no tiene sentido instanciar un "Ciclo genérico" en la vida real;
 * obliga a instanciar siempre una subclase concreta (Bicicleta, ScooterElectrico o BicicletaCarga).
 * Centraliza los atributos comunes, la asociación con Ciclista, el flujo de estados del taller
 * y define el contrato polimórfico mediante métodos abstractos.
 */
public abstract class Ciclo {

    // --- CONSTANTES DE ESTADOS DEL FLUJO DE TALLER ---
    // Evitan errores de escritura ("magic strings") y definen las 4 etapas secuenciales del servicio
    public static final String ESTADO_RECIBIDO = "RECIBIDO";
    public static final String ESTADO_EN_AJUSTE = "EN_AJUSTE";
    public static final String ESTADO_LISTO = "LISTO";
    public static final String ESTADO_ENTREGADO = "ENTREGADO";

    // --- ATRIBUTOS COMUNES ENCAPSULADOS (private) ---
    private String codigoFicha;        // Identificador único de la ficha (ej. BIC001, SCO001, CAR001)
    private String marca;              // Fabricante del vehículo (ej. Trek, Xiaomi, Tern)
    private String modelo;             // Modelo específico del vehículo
    private int anioFabricacion;       // Año de fabricación (validado entre 2000 y el año actual)
    private int kilometrosRecorridos;  // Kilometraje acumulado (no puede ser negativo)
    private String estado;             // Estado actual dentro del flujo del taller
    private Ciclista ciclista;         // Relación de asociación: dueño del vehículo atendido

    /**
     * Constructor protegido vacío: accesible solo para las subclases y herramientas de persistencia.
     */
    protected Ciclo() {
    }

    /**
     * Constructor parametrizado invocado por las subclases mediante super(...).
     * Ejecuta todas las validaciones de dominio desde el momento en que se crea el objeto en memoria.
     */
    public Ciclo(String codigoFicha, String marca, String modelo,
                 int anioFabricacion, int kilometrosRecorridos,
                 String estado, Ciclista ciclista) {
        setCodigoFicha(codigoFicha);
        setMarca(marca);
        setModelo(modelo);
        setAnioFabricacion(anioFabricacion);
        setKilometrosRecorridos(kilometrosRecorridos);
        // Se valida el estado inicial directo (permite cargar desde BD fichas que ya estén en LISTO o ENTREGADO)
        this.estado = validarEstado(estado);
        setCiclista(ciclista);
    }

    // --- GETTERS Y SETTERS CON REGLAS DE VALIDACIÓN ---

    public String getCodigoFicha() {
        return codigoFicha;
    }

    /**
     * Valida y normaliza el código de ficha.
     * Aplica el patrón Template Method: llama a validarFormatoCodigo(norm), que es un método
     * abstracto implementado por cada subclase (BIC\d{3}, SCO\d{3} o CAR\d{3}).
     */
    public void setCodigoFicha(String codigoFicha) {
        if (codigoFicha == null || codigoFicha.trim().isEmpty()) {
            throw new IllegalArgumentException("El código de ficha es obligatorio.");
        }
        String norm = codigoFicha.trim().toUpperCase();
        if (!validarFormatoCodigo(norm)) {
            throw new IllegalArgumentException("Código de ficha inválido para " + getTipo() + ": " + norm);
        }
        this.codigoFicha = norm;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        if (marca == null || marca.trim().isEmpty()) {
            throw new IllegalArgumentException("La marca no puede estar vacía.");
        }
        this.marca = marca.trim();
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        if (modelo == null || modelo.trim().isEmpty()) {
            throw new IllegalArgumentException("El modelo no puede estar vacío.");
        }
        this.modelo = modelo.trim();
    }

    public int getAnioFabricacion() {
        return anioFabricacion;
    }

    /**
     * Valida que el año de fabricación esté entre el año 2000 y el año calendario vigente.
     */
    public void setAnioFabricacion(int anioFabricacion) {
        int anioActual = Year.now().getValue();
        if (anioFabricacion < 2000 || anioFabricacion > anioActual) {
            throw new IllegalArgumentException("El año de fabricación debe estar entre 2000 y " + anioActual + ".");
        }
        this.anioFabricacion = anioFabricacion;
    }

    public int getKilometrosRecorridos() {
        return kilometrosRecorridos;
    }

    /**
     * Valida que el kilometraje sea mayor o igual a 0.
     */
    public void setKilometrosRecorridos(int kilometrosRecorridos) {
        if (kilometrosRecorridos < 0) {
            throw new IllegalArgumentException("Los kilómetros recorridos no pueden ser negativos.");
        }
        this.kilometrosRecorridos = kilometrosRecorridos;
    }

    public String getEstado() {
        return estado;
    }

    /**
     * Cambia el estado de la ficha asegurando que se respete estrictamente el orden secuencial:
     * RECIBIDO -> EN_AJUSTE -> LISTO -> ENTREGADO (no permite retroceder ni saltarse etapas).
     * Lanza IllegalStateException si se intenta una transición prohibida.
     */
    public void setEstado(String nuevoEstado) {
        String destino = validarEstado(nuevoEstado);
        if (this.estado != null && !esTransicionValida(this.estado, destino)) {
            throw new IllegalStateException("Transición inválida: no se puede pasar de " + this.estado + " a " + destino + ".");
        }
        this.estado = destino;
    }

    /**
     * Método auxiliar de consulta rápida usado por CicloRepository para saber si el ciclo
     * ya fue retirado por el cliente (si es true, deja de ocupar cupo activo en el taller).
     */
    public boolean estaEntregado() {
        return ESTADO_ENTREGADO.equals(this.estado);
    }

    /**
     * Verifica que el texto recibido corresponda a uno de los 4 estados oficiales del taller.
     */
    private String validarEstado(String estado) {
        if (estado == null || estado.trim().isEmpty()) {
            throw new IllegalArgumentException("El estado del servicio es obligatorio.");
        }
        String norm = estado.trim().toUpperCase();
        if (!norm.equals(ESTADO_RECIBIDO) && !norm.equals(ESTADO_EN_AJUSTE)
                && !norm.equals(ESTADO_LISTO) && !norm.equals(ESTADO_ENTREGADO)) {
            throw new IllegalArgumentException("Estado de servicio no reconocido: " + estado);
        }
        return norm;
    }

    /**
     * Máquina de estados: define las transiciones permitidas de una etapa a la siguiente.
     * Permite mantener el mismo estado (ej. al editar marca/km sin cambiar etapa) o avanzar un paso.
     */
    private boolean esTransicionValida(String actual, String destino) {
        if (actual.equals(destino)) {
            return true; // Mantenerse en el mismo estado es válido
        }
        if (ESTADO_RECIBIDO.equals(actual)) {
            return ESTADO_EN_AJUSTE.equals(destino); // De RECIBIDO solo pasa a EN_AJUSTE
        }
        if (ESTADO_EN_AJUSTE.equals(actual)) {
            return ESTADO_LISTO.equals(destino);     // De EN_AJUSTE solo pasa a LISTO
        }
        if (ESTADO_LISTO.equals(actual)) {
            return ESTADO_ENTREGADO.equals(destino); // De LISTO solo pasa a ENTREGADO
        }
        return false; // Si ya está en ENTREGADO o intenta saltar/retroceder, devuelve false
    }

    public Ciclista getCiclista() {
        return ciclista;
    }

    /**
     * Garantiza que toda ficha de atención tenga un cliente dueño asociado (no nulo).
     */
    public void setCiclista(Ciclista ciclista) {
        if (ciclista == null) {
            throw new IllegalArgumentException("Debe asociar un ciclista válido a la ficha.");
        }
        this.ciclista = ciclista;
    }

    // --- MÉTODOS ABSTRACTOS (CONTRATO POLIMÓRFICO PARA LAS SUBCLASES) ---

    /**
     * Cada subclase define la expresión regular válida para su código de ficha (BIC, SCO o CAR).
     */
    protected abstract boolean validarFormatoCodigo(String codigo);

    /**
     * Cada subclase calcula su propio costo de mantención según sus tarifas y recargos específicos.
     */
    public abstract int calcularCostoMantencion();

    /**
     * Cada subclase devuelve su nombre de categoría ("BICICLETA", "SCOOTER" o "CARGA").
     */
    public abstract String getTipo();

    /**
     * Cada subclase formatea sus atributos propios para mostrarlos en la columna detalle de la tabla.
     */
    public abstract String getDetalleEspecifico();

    /**
     * Representación textual legible del ciclo para depuración o listados simples.
     */
    @Override
    public String toString() {
        return codigoFicha + " - " + marca + " " + modelo;
    }
}