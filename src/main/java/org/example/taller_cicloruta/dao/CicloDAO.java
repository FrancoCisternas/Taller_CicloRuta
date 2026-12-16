// Define el paquete de la capa de acceso a datos (DAO) dentro de la arquitectura del proyecto
package org.example.taller_cicloruta.dao;

// Importaciones de las entidades del modelo que viajan entre la aplicación y la base de datos
import org.example.taller_cicloruta.model.Ciclista;
import org.example.taller_cicloruta.model.Ciclo;

// Importaciones estándar de Java: List para colecciones de registros y Optional para evitar retornos nulos (null)
import java.util.List;
import java.util.Optional;

/**
 * Interfaz del Patrón DAO para la gestión de persistencia de Ciclos y Ciclistas.
 * Define el "contrato" (qué operaciones de base de datos existen) sin revelar cómo se implementan
 * internamente (si es MySQL, otro motor SQL o memoria). Esto desacopla el modelo y la vista de JDBC.
 */
public interface CicloDAO {

    /**
     * Recupera desde la fuente de datos la lista completa de fichas de atención registradas,
     * reconstruyendo cada objeto según su subclase real (Bicicleta, ScooterElectrico o BicicletaCarga)
     * junto con su Ciclista asociado.
     */
    List<Ciclo> obtenerTodos();

    /**
     * Persiste una nueva ficha de ciclo en la base de datos (incluyendo el registro o actualización
     * de los datos del Ciclista dueño y las tablas correspondientes en 3FN dentro de una transacción).
     */
    void insertar(Ciclo ciclo);

    /**
     * Actualiza en la base de datos la información modificada de una ficha existente
     * (datos del ciclista, atributos comunes del ciclo, estado y atributos específicos de su subclase).
     */
    void actualizar(Ciclo ciclo);

    /**
     * Elimina permanentemente de la base de datos la ficha identificada por su código único (clave primaria).
     */
    void eliminar(String codigoFicha);

    /**
     * Busca una ficha específica por su código único.
     * Devuelve un Optional<Ciclo>: contendrá el objeto si existe en la BD, o Optional.empty() si no existe,
     * evitando errores de tipo NullPointerException.
     */
    Optional<Ciclo> buscarPorCodigo(String codigoFicha);

    /**
     * Busca un cliente (Ciclista) registrado previamente en la base de datos utilizando su RUT.
     * Permite reutilizar clientes existentes y autocompletar sus datos en el formulario de ingreso.
     */
    Optional<Ciclista> buscarCiclistaPorRut(String rut);
}