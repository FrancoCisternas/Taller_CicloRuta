// Define el paquete del modelo de dominio donde residen las entidades del taller
package org.example.taller_cicloruta.model;

// Utilidad estándar de Java para comparar objetos y generar códigos hash de forma segura contra nulos
import java.util.Objects;

/**
 * Entidad que representa al cliente (Ciclista) dueño de uno o más vehículos atendidos en el taller.
 * Se relaciona por asociación/agregación con la clase Ciclo (un Ciclista puede tener hasta 5 Ciclos activos).
 * Encapsula las validaciones de RUT, nombre y teléfono para garantizar la integridad de los datos
 * antes de llegar a la base de datos MySQL.
 */
public class Ciclista {

    // --- ATRIBUTOS PRIVADOS Y ENCAPSULADOS (private) ---
    private String rut;            // Clave natural y primaria en la tabla 'ciclista' (ej. "12345678-K")
    private String nombreCompleto; // Nombre y apellido del cliente (mínimo 3 caracteres)
    private String telefono;       // Número móvil de contacto en Chile (9 dígitos numéricos, ej. "912345678")

    /**
     * Constructor vacío estándar (JavaBeans).
     */
    public Ciclista() {
    }

    /**
     * Constructor parametrizado: recibe los datos del formulario o del ResultSet de MySQL
     * y delega cada asignación a su setter correspondiente para ejecutar todas las validaciones.
     */
    public Ciclista(String rut, String nombreCompleto, String telefono) {
        setRut(rut);
        setNombreCompleto(nombreCompleto);
        setTelefono(telefono);
    }

    // --- GETTERS Y SETTERS CON NORMALIZACIÓN Y VALIDACIÓN ---

    public String getRut() {
        return rut;
    }

    /**
     * Valida y normaliza el RUT chileno:
     * 1. Verifica que no sea nulo ni vacío.
     * 2. Elimina espacios en los extremos (.trim()), quita los puntos separadores (.replace(".", ""))
     *    y convierte el dígito verificador 'k' a mayúscula (.toUpperCase()). Así "12.345.678-k" pasa a "12345678-K".
     * 3. Comprueba con expresión regular que tenga 7 u 8 dígitos, un guion y un dígito o 'K'.
     */
    public void setRut(String rut) {
        if (rut == null || rut.trim().isEmpty()) {
            throw new IllegalArgumentException("El RUT del ciclista es obligatorio.");
        }
        String normalizado = rut.trim().replace(".", "").toUpperCase();
        if (!normalizado.matches("^\\d{7,8}-[\\dK]$")) {
            throw new IllegalArgumentException("Formato de RUT inválido (use 12345678-9 o 12345678-K).");
        }
        this.rut = normalizado;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    /**
     * Valida que el nombre completo no sea nulo y tenga al menos 3 caracteres reales (sin contar espacios).
     */
    public void setNombreCompleto(String nombreCompleto) {
        if (nombreCompleto == null || nombreCompleto.trim().length() < 3) {
            throw new IllegalArgumentException("El nombre del ciclista debe tener al menos 3 caracteres.");
        }
        this.nombreCompleto = nombreCompleto.trim();
    }

    public String getTelefono() {
        return telefono;
    }

    /**
     * Valida que el teléfono tenga exactamente 9 dígitos numéricos sin letras, espacios ni signos
     * (formato móvil estándar en Chile, ej. 987654321).
     */
    public void setTelefono(String telefono) {
        if (telefono == null || !telefono.trim().matches("^\\d{9}$")) {
            throw new IllegalArgumentException("El teléfono debe tener exactamente 9 dígitos numéricos.");
        }
        this.telefono = telefono.trim();
    }

    // --- MÉTODOS SOBRESCRITOS DE java.lang.Object ---

    /**
     * Define la representación textual del ciclista.
     * MainController lo utiliza directamente en la columna "Ciclista" de la TableView
     * para mostrar "Nombre Completo (RUT)" sin concatenar manualmente en la vista.
     */
    @Override
    public String toString() {
        return nombreCompleto + " (" + rut + ")";
    }

    /**
     * Define cuándo dos objetos Ciclista representan a la misma persona:
     * basta con que tengan el mismo RUT normalizado (ignorando diferencias de memoria o teléfono).
     * Es clave para la regla de negocio R2 en CicloRepository, donde filtramos todos los ciclos
     * activos de un mismo cliente usando c.getCiclista().equals(ciclista).
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;                                // Si apuntan al mismo espacio de memoria, son iguales
        if (o == null || getClass() != o.getClass()) return false; // Si el otro es nulo o de otra clase, no son iguales
        Ciclista ciclista = (Ciclista) o;
        return Objects.equals(rut, ciclista.rut);                  // Compara únicamente por la clave única RUT
    }

    /**
     * Genera el código hash basado exclusivamente en el RUT, cumpliendo el contrato oficial de Java
     * que exige que si dos objetos son iguales según equals(), deben devolver el mismo hashCode().
     */
    @Override
    public int hashCode() {
        return Objects.hash(rut);
    }
}