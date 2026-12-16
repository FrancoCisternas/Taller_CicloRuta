// Define el paquete de la capa de acceso a datos (DAO) dentro de la arquitectura del proyecto
package org.example.taller_cicloruta.dao;

/**
 * Excepción personalizada de dominio para la capa de persistencia y reglas del taller.
 * Hereda de RuntimeException (excepción no verificada / unchecked), lo que permite:
 * 1) Evitar llenar las firmas de la interfaz CicloDAO con "throws SQLException", manteniendo
 *    desacoplada la interfaz de la tecnología específica de base de datos (JDBC).
 * 2) Traducir errores técnicos complejos de MySQL (como claves foráneas o fallos de conexión)
 *    y reglas de negocio (como topes de taller R2/R3) en mensajes claros que los controladores
 *    capturan para mostrar directamente al usuario en la interfaz gráfica sin que la app se caiga.
 */
public class PersistenciaException extends RuntimeException {

    /**
     * Constructor utilizado cuando el error nace directamente en nuestra lógica de negocio
     * o validación (por ejemplo: código de ficha duplicado, límite de 5 ciclos por ciclista
     * o capacidad máxima alcanzada en el taller), sin que exista una excepción técnica previa.
     */
    public PersistenciaException(String mensaje) {
        super(mensaje); // Envía el mensaje legible a la superclase RuntimeException
    }

    /**
     * Constructor de encadenamiento de excepciones (Exception Chaining).
     * Se usa en CicloMySQLDAO cuando ocurre un fallo técnico de JDBC (SQLException):
     * guarda un mensaje amigable para la pantalla del usuario y conserva dentro de 'causa'
     * la SQLException original para no perder el rastro técnico (stack trace) del problema.
     */
    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa); // Envía tanto el mensaje amigable como la excepción original a RuntimeException
    }
}