// Define el paquete de la capa de acceso a datos (DAO) donde reside la infraestructura de conexión
package org.example.taller_cicloruta.dao;

// Importaciones estándar de JDBC (Java Database Connectivity) para gestionar sesiones SQL y excepciones
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Clase encargada de centralizar la configuración y apertura de conexiones JDBC hacia MySQL.
 * Al aislar aquí la URL, el usuario y la contraseña, evitamos repetir credenciales en cada consulta
 * del DAO y facilitamos cambiar de servidor o base de datos en un único lugar.
 */
public class ConexionBD {

    // Cadena de conexión (JDBC URL) que indica:
    // - jdbc:mysql:// -> Protocolo y driver MySQL Connector/J a utilizar.
    // - localhost:3306 -> Servidor local y puerto estándar donde escucha MySQL.
    // - /cicloruta -> Nombre exacto del esquema/base de datos del proyecto.
    // - useSSL=false -> Desactiva cifrado SSL para entorno de desarrollo local.
    // - serverTimezone=UTC -> Evita errores de diferencia horaria entre Java y el servidor MySQL.
    // - allowPublicKeyRetrieval=true -> Permite la autenticación moderna caching_sha2_password de MySQL 8/9 sin SSL.
    private static final String URL =
            "jdbc:mysql://localhost:3306/cicloruta"
                    + "?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";

    // Credenciales de acceso al servidor MySQL local
    private static final String USUARIO = "root";
    private static final String CONTRASENA = "18865021k";

    /**
     * Abre y devuelve una nueva conexión activa (Connection) con la base de datos MySQL.
     * Lanza SQLException si el servicio MySQL está detenido, la base 'cicloruta' no existe
     * o las credenciales son incorrectas, para que el DAO la capture y la convierta en PersistenciaException.
     */
    public Connection obtenerConexion() throws SQLException {
        return DriverManager.getConnection(
                URL,
                USUARIO,
                CONTRASENA
        );
    }

    /**
     * Método utilitario de respaldo para cerrar manualmente una conexión JDBC de forma segura.
     * Verifica que no sea nula y que siga abierta antes de cerrarla, evitando fugas de memoria
     * o conexiones colgadas en MySQL (aunque en el DAO también usamos try-with-resources).
     */
    public void cerrarConexion(Connection conexion) {
        if (conexion != null) {
            try {
                if (!conexion.isClosed()) {
                    conexion.close();
                }
            } catch (SQLException ignored) {
                // Se ignora cualquier error secundario al cerrar para no ocultar la excepción principal
            }
        }
    }
}