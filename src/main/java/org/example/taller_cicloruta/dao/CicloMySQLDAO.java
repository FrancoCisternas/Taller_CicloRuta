// Define el paquete de la capa de persistencia (DAO) dentro de la arquitectura del proyecto
package org.example.taller_cicloruta.dao;

// Importaciones de las entidades del modelo (Ciclo, Ciclista, Bicicleta, ScooterElectrico, BicicletaCarga)
import org.example.taller_cicloruta.model.*;

// Importaciones de JDBC (Java Database Connectivity) para gestionar conexiones, consultas parametrizadas y resultados SQL
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// Utilidades estándar de Java para listas dinámicas y retornos seguros sin nulos (Optional)
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementación concreta del patrón DAO para MySQL usando JDBC puro.
 * Traduce las operaciones CRUD de objetos Java hacia el esquema relacional normalizado (3FN)
 * compuesto por las tablas: ciclista, tipo_ciclo, ciclo, bicicleta, scooter_electrico y bicicleta_carga.
 */
public class CicloMySQLDAO implements CicloDAO {

    // Consulta SELECT principal con JOINs para reconstruir cualquier ficha completa desde las 6 tablas de la BD:
    // - INNER JOIN con tipo_ciclo y ciclista porque toda ficha tiene obligatoriamente un tipo y un dueño.
    // - LEFT JOIN con las 3 tablas hijas (bicicleta, scooter_electrico, bicicleta_carga) porque una ficha
    //   pertenece solo a una de ellas y las columnas de las otras dos vendrán como NULL.
    private static final String SQL_OBTENER_TODOS = """
            SELECT c.codigo_ficha,
                   c.marca,
                   c.modelo,
                   c.anio_fabricacion,
                   c.kilometros_recorridos,
                   c.estado,
                   t.nombre AS tipo,
                   p.rut AS rut_ciclista,
                   p.nombre_completo,
                   p.telefono,
                   b.cantidad_velocidades,
                   b.modalidad,
                   b.requiere_mantencion_cadena AS cadena_bici,
                   s.potencia_motor,
                   s.tipo_neumatico,
                   bc.capacidad_carga,
                   bc.cantidad_ruedas,
                   bc.requiere_mantencion_cadena AS cadena_carga
            FROM ciclo c
            INNER JOIN tipo_ciclo t ON c.id_tipo = t.id_tipo
            INNER JOIN ciclista p ON c.rut_ciclista = p.rut
            LEFT JOIN bicicleta b ON c.codigo_ficha = b.codigo_ficha
            LEFT JOIN scooter_electrico s ON c.codigo_ficha = s.codigo_ficha
            LEFT JOIN bicicleta_carga bc ON c.codigo_ficha = bc.codigo_ficha
            ORDER BY c.codigo_ficha
            """;

    // Misma consulta multitabla anterior, filtrada por la clave primaria 'codigo_ficha' mediante parámetro (?)
    private static final String SQL_BUSCAR_POR_CODIGO = """
            SELECT c.codigo_ficha,
                   c.marca,
                   c.modelo,
                   c.anio_fabricacion,
                   c.kilometros_recorridos,
                   c.estado,
                   t.nombre AS tipo,
                   p.rut AS rut_ciclista,
                   p.nombre_completo,
                   p.telefono,
                   b.cantidad_velocidades,
                   b.modalidad,
                   b.requiere_mantencion_cadena AS cadena_bici,
                   s.potencia_motor,
                   s.tipo_neumatico,
                   bc.capacidad_carga,
                   bc.cantidad_ruedas,
                   bc.requiere_mantencion_cadena AS cadena_carga
            FROM ciclo c
            INNER JOIN tipo_ciclo t ON c.id_tipo = t.id_tipo
            INNER JOIN ciclista p ON c.rut_ciclista = p.rut
            LEFT JOIN bicicleta b ON c.codigo_ficha = b.codigo_ficha
            LEFT JOIN scooter_electrico s ON c.codigo_ficha = s.codigo_ficha
            LEFT JOIN bicicleta_carga bc ON c.codigo_ficha = bc.codigo_ficha
            WHERE c.codigo_ficha = ?
            """;

    // Consulta para verificar si un cliente (Ciclista) ya existe en la tabla 'ciclista' por su RUT
    private static final String SQL_BUSCAR_CICLISTA = """
            SELECT rut, nombre_completo, telefono
            FROM ciclista
            WHERE rut = ?
            """;

    // Inserta un nuevo ciclista o, si su RUT ya existe (ON DUPLICATE KEY), actualiza su nombre y teléfono
    // evitando duplicar clientes en la tabla maestra 'ciclista' (cumple 3FN).
    private static final String SQL_GUARDAR_CICLISTA = """
            INSERT INTO ciclista (rut, nombre_completo, telefono)
            VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE nombre_completo = VALUES(nombre_completo), telefono = VALUES(telefono)
            """;

    // Actualiza los datos de contacto de un ciclista existente durante la edición de una ficha
    private static final String SQL_ACTUALIZAR_CICLISTA = """
            UPDATE ciclista
            SET nombre_completo = ?, telefono = ?
            WHERE rut = ?
            """;

    // Inserta los atributos comunes de cualquier vehículo en la tabla padre 'ciclo'
    private static final String SQL_INSERTAR_CICLO = """
            INSERT INTO ciclo (codigo_ficha, id_tipo, rut_ciclista, marca, modelo, anio_fabricacion, kilometros_recorridos, estado, costo_estimado)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    // Sentencias INSERT para cada una de las 3 tablas hijas (herencia representada en modelo relacional)
    private static final String SQL_INSERTAR_BICICLETA = """
            INSERT INTO bicicleta (codigo_ficha, cantidad_velocidades, modalidad, requiere_mantencion_cadena)
            VALUES (?, ?, ?, ?)
            """;

    private static final String SQL_INSERTAR_SCOOTER = """
            INSERT INTO scooter_electrico (codigo_ficha, potencia_motor, tipo_neumatico)
            VALUES (?, ?, ?)
            """;

    private static final String SQL_INSERTAR_CARGA = """
            INSERT INTO bicicleta_carga (codigo_ficha, capacidad_carga, cantidad_ruedas, requiere_mantencion_cadena)
            VALUES (?, ?, ?, ?)
            """;

    // Actualiza los datos comunes y el costo recalculado en la tabla padre 'ciclo'
    private static final String SQL_ACTUALIZAR_CICLO = """
            UPDATE ciclo
            SET marca = ?, modelo = ?, anio_fabricacion = ?, kilometros_recorridos = ?, estado = ?, costo_estimado = ?
            WHERE codigo_ficha = ?
            """;

    // Sentencias UPDATE específicas para cada tabla hija según la subclase del ciclo
    private static final String SQL_ACTUALIZAR_BICICLETA = """
            UPDATE bicicleta
            SET cantidad_velocidades = ?, modalidad = ?, requiere_mantencion_cadena = ?
            WHERE codigo_ficha = ?
            """;

    private static final String SQL_ACTUALIZAR_SCOOTER = """
            UPDATE scooter_electrico
            SET potencia_motor = ?, tipo_neumatico = ?
            WHERE codigo_ficha = ?
            """;

    private static final String SQL_ACTUALIZAR_CARGA = """
            UPDATE bicicleta_carga
            SET capacidad_carga = ?, cantidad_ruedas = ?, requiere_mantencion_cadena = ?
            WHERE codigo_ficha = ?
            """;

    // Elimina la fila en la tabla padre 'ciclo'; gracias a ON DELETE CASCADE en MySQL,
    // se borra automáticamente también su fila asociada en bicicleta, scooter_electrico o bicicleta_carga.
    private static final String SQL_ELIMINAR_CICLO = """
            DELETE FROM ciclo
            WHERE codigo_ficha = ?
            """;

    // Fábrica de conexiones JDBC hacia la base de datos MySQL
    private final ConexionBD conexionBD;

    // Constructor por defecto que instancia ConexionBD con la configuración estándar
    public CicloMySQLDAO() {
        this.conexionBD = new ConexionBD();
    }

    // Constructor sobrecargado que permite inyectar una ConexionBD personalizada (útil para pruebas)
    public CicloMySQLDAO(ConexionBD conexionBD) {
        this.conexionBD = conexionBD;
    }

    /**
     * Consulta todas las fichas almacenadas en MySQL y las convierte en una lista de objetos Ciclo.
     * Utiliza try-with-resources para garantizar el cierre automático de Connection, PreparedStatement y ResultSet.
     */
    @Override
    public List<Ciclo> obtenerTodos() {
        List<Ciclo> ciclos = new ArrayList<>();

        try (Connection conexion = conexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_OBTENER_TODOS);
             ResultSet rs = ps.executeQuery()) {

            // Recorre fila por fila el resultado SQL y reconstruye el objeto Java correspondiente
            while (rs.next()) {
                ciclos.add(mapearCiclo(rs));
            }
            return ciclos;
        } catch (SQLException e) {
            // Traduce el error técnico de SQL en una excepción de dominio clara para la interfaz
            throw new PersistenciaException("Error al obtener las fichas desde la base de datos.", e);
        }
    }

    /**
     * Busca una ficha puntual por su código usando un parámetro preparado (?) para evitar SQL Injection.
     */
    @Override
    public Optional<Ciclo> buscarPorCodigo(String codigoFicha) {
        try (Connection conexion = conexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_POR_CODIGO)) {

            // Normaliza el código antes de asignarlo al primer signo de interrogación (?)
            ps.setString(1, codigoFicha.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearCiclo(rs)); // Retorna la ficha envuelta en Optional
                }
            }
            return Optional.empty(); // No se encontró ninguna ficha con ese código
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar la ficha " + codigoFicha + ".", e);
        }
    }

    /**
     * Busca un ciclista por RUT en la tabla 'ciclista' para autocompletar el formulario si es cliente recurrente.
     */
    @Override
    public Optional<Ciclista> buscarCiclistaPorRut(String rut) {
        try (Connection conexion = conexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_CICLISTA)) {

            // Limpia puntos y espacios y estandariza la 'K' en mayúscula para coincidir con el formato guardado
            String normalizado = rut.trim().replace(".", "").toUpperCase();
            ps.setString(1, normalizado);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Ciclista(
                            rs.getString("rut"),
                            rs.getString("nombre_completo"),
                            rs.getString("telefono")
                    ));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al consultar el ciclista en la base de datos.", e);
        }
    }

    /**
     * Inserta una nueva ficha en MySQL envolviendo 3 operaciones en una TRANSACCIÓN ATÓMICA:
     * 1) Guardar/actualizar ciclista -> 2) Insertar en 'ciclo' -> 3) Insertar en tabla hija específica.
     * Si cualquiera de los 3 pasos falla, hace rollback() completo para no dejar datos huérfanos.
     */
    @Override
    public void insertar(Ciclo ciclo) {
        if (ciclo == null) {
            throw new PersistenciaException("No se pudo insertar la ficha: los datos son nulos.");
        }

        // Determina la clave foránea 'id_tipo' según la subclase real del objeto (1=BICICLETA, 2=SCOOTER, 3=CARGA)
        int tipoId;
        if (ciclo instanceof Bicicleta) {
            tipoId = 1;
        } else if (ciclo instanceof ScooterElectrico) {
            tipoId = 2;
        } else if (ciclo instanceof BicicletaCarga) {
            tipoId = 3;
        } else {
            throw new PersistenciaException("No se pudo insertar la ficha: tipo de ciclo no soportado.");
        }

        try (Connection conexion = conexionBD.obtenerConexion()) {
            // Guarda el modo autoCommit original y lo desactiva para iniciar la transacción manual
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                // Paso 1: Inserta o actualiza al dueño en la tabla maestra 'ciclista'
                try (PreparedStatement psCiclista = conexion.prepareStatement(SQL_GUARDAR_CICLISTA)) {
                    psCiclista.setString(1, ciclo.getCiclista().getRut());
                    psCiclista.setString(2, ciclo.getCiclista().getNombreCompleto());
                    psCiclista.setString(3, ciclo.getCiclista().getTelefono());
                    psCiclista.executeUpdate();
                }

                // Paso 2: Inserta los datos generales y el costo calculado en la tabla padre 'ciclo'
                try (PreparedStatement psCiclo = conexion.prepareStatement(SQL_INSERTAR_CICLO)) {
                    psCiclo.setString(1, ciclo.getCodigoFicha());
                    psCiclo.setInt(2, tipoId);
                    psCiclo.setString(3, ciclo.getCiclista().getRut());
                    psCiclo.setString(4, ciclo.getMarca());
                    psCiclo.setString(5, ciclo.getModelo());
                    psCiclo.setInt(6, ciclo.getAnioFabricacion());
                    psCiclo.setInt(7, ciclo.getKilometrosRecorridos());
                    psCiclo.setString(8, ciclo.getEstado());
                    psCiclo.setInt(9, ciclo.calcularCostoMantencion());

                    int filas = psCiclo.executeUpdate();
                    if (filas == 0) {
                        throw new PersistenciaException("No se pudo insertar la ficha " + ciclo.getCodigoFicha() + ".");
                    }
                }

                // Paso 3: Inserta los atributos exclusivos en la tabla hija correspondiente (3FN)
                if (ciclo instanceof Bicicleta bici) {
                    try (PreparedStatement psBici = conexion.prepareStatement(SQL_INSERTAR_BICICLETA)) {
                        psBici.setString(1, bici.getCodigoFicha());
                        psBici.setInt(2, bici.getCantidadVelocidades());
                        psBici.setString(3, bici.getModalidad());
                        psBici.setBoolean(4, bici.isRequiereMantencionCadena());
                        psBici.executeUpdate();
                    }
                } else if (ciclo instanceof ScooterElectrico scooter) {
                    try (PreparedStatement psScooter = conexion.prepareStatement(SQL_INSERTAR_SCOOTER)) {
                        psScooter.setString(1, scooter.getCodigoFicha());
                        psScooter.setInt(2, scooter.getPotenciaMotor());
                        psScooter.setString(3, scooter.getTipoNeumatico());
                        psScooter.executeUpdate();
                    }
                } else if (ciclo instanceof BicicletaCarga carga) {
                    try (PreparedStatement psCarga = conexion.prepareStatement(SQL_INSERTAR_CARGA)) {
                        psCarga.setString(1, carga.getCodigoFicha());
                        psCarga.setDouble(2, carga.getCapacidadCarga());
                        psCarga.setInt(3, carga.getCantidadRuedas());
                        psCarga.setBoolean(4, carga.isRequiereMantencionCadena());
                        psCarga.executeUpdate();
                    }
                }

                // Si los 3 pasos tuvieron éxito, confirma permanentemente todos los cambios en MySQL
                conexion.commit();
            } catch (SQLException | PersistenciaException e) {
                // Ante cualquier error en alguno de los pasos, revierte toda la transacción (atomicidad)
                try {
                    conexion.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                if (e instanceof PersistenciaException pe) {
                    throw pe;
                }
                throw new PersistenciaException("No se pudo insertar la ficha en la base de datos.", e);
            } finally {
                // Restaura el estado autoCommit original antes de devolver/cerrar la conexión
                try {
                    conexion.setAutoCommit(autoCommitOriginal);
                } catch (SQLException ignored) {
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo insertar la ficha: no fue posible conectarse a la base de datos.", e);
        }
    }

    /**
     * Actualiza una ficha existente dentro de una TRANSACCIÓN ATÓMICA:
     * actualiza los datos del ciclista, los datos comunes de 'ciclo' y los de su tabla hija.
     */
    @Override
    public void actualizar(Ciclo ciclo) {
        if (ciclo == null) {
            throw new PersistenciaException("No se pudo actualizar la ficha: los datos son nulos.");
        }

        try (Connection conexion = conexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                // Paso 1: Actualiza nombre y teléfono del dueño en 'ciclista'
                try (PreparedStatement psCiclista = conexion.prepareStatement(SQL_ACTUALIZAR_CICLISTA)) {
                    psCiclista.setString(1, ciclo.getCiclista().getNombreCompleto());
                    psCiclista.setString(2, ciclo.getCiclista().getTelefono());
                    psCiclista.setString(3, ciclo.getCiclista().getRut());
                    psCiclista.executeUpdate();
                }

                // Paso 2: Actualiza marca, modelo, año, km, estado y costo en 'ciclo'
                try (PreparedStatement psCiclo = conexion.prepareStatement(SQL_ACTUALIZAR_CICLO)) {
                    psCiclo.setString(1, ciclo.getMarca());
                    psCiclo.setString(2, ciclo.getModelo());
                    psCiclo.setInt(3, ciclo.getAnioFabricacion());
                    psCiclo.setInt(4, ciclo.getKilometrosRecorridos());
                    psCiclo.setString(5, ciclo.getEstado());
                    psCiclo.setInt(6, ciclo.calcularCostoMantencion());
                    psCiclo.setString(7, ciclo.getCodigoFicha());

                    int filasAfectadas = psCiclo.executeUpdate();
                    if (filasAfectadas == 0) {
                        throw new PersistenciaException("No se pudo actualizar la ficha " + ciclo.getCodigoFicha() + ".");
                    }
                }

                // Paso 3: Actualiza los campos específicos en la tabla hija correspondiente
                if (ciclo instanceof Bicicleta bici) {
                    try (PreparedStatement psBici = conexion.prepareStatement(SQL_ACTUALIZAR_BICICLETA)) {
                        psBici.setInt(1, bici.getCantidadVelocidades());
                        psBici.setString(2, bici.getModalidad());
                        psBici.setBoolean(3, bici.isRequiereMantencionCadena());
                        psBici.setString(4, bici.getCodigoFicha());
                        psBici.executeUpdate();
                    }
                } else if (ciclo instanceof ScooterElectrico scooter) {
                    try (PreparedStatement psScooter = conexion.prepareStatement(SQL_ACTUALIZAR_SCOOTER)) {
                        psScooter.setInt(1, scooter.getPotenciaMotor());
                        psScooter.setString(2, scooter.getTipoNeumatico());
                        psScooter.setString(3, scooter.getCodigoFicha());
                        psScooter.executeUpdate();
                    }
                } else if (ciclo instanceof BicicletaCarga carga) {
                    try (PreparedStatement psCarga = conexion.prepareStatement(SQL_ACTUALIZAR_CARGA)) {
                        psCarga.setDouble(1, carga.getCapacidadCarga());
                        psCarga.setInt(2, carga.getCantidadRuedas());
                        psCarga.setBoolean(3, carga.isRequiereMantencionCadena());
                        psCarga.setString(4, carga.getCodigoFicha());
                        psCarga.executeUpdate();
                    }
                }

                // Confirma los cambios de las 3 tablas en conjunto
                conexion.commit();
            } catch (SQLException | PersistenciaException e) {
                // Revierte todo si ocurre un fallo
                try {
                    conexion.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                if (e instanceof PersistenciaException pe) {
                    throw pe;
                }
                throw new PersistenciaException("No se pudo actualizar la ficha en la base de datos.", e);
            } finally {
                try {
                    conexion.setAutoCommit(autoCommitOriginal);
                } catch (SQLException ignored) {
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo actualizar la ficha: no fue posible conectarse a la base de datos.", e);
        }
    }

    /**
     * Elimina una ficha de la tabla 'ciclo' por su código único.
     */
    @Override
    public void eliminar(String codigoFicha) {
        try (Connection conexion = conexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_ELIMINAR_CICLO)) {

            ps.setString(1, codigoFicha);
            int filas = ps.executeUpdate();
            if (filas == 0) {
                throw new PersistenciaException("No se encontró la ficha " + codigoFicha + " para eliminar.");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo eliminar la ficha " + codigoFicha + ".", e);
        }
    }

    /**
     * Método fábrica privado (Mapper): convierte una fila relacional del ResultSet SQL
     * en una instancia polimórfica concreta (Bicicleta, ScooterElectrico o BicicletaCarga)
     * con su respectivo objeto Ciclista asociado.
     */
    private Ciclo mapearCiclo(ResultSet rs) throws SQLException {
        // Primero reconstruye el objeto Ciclista con las columnas de la tabla 'ciclista'
        Ciclista ciclista = new Ciclista(
                rs.getString("rut_ciclista"),
                rs.getString("nombre_completo"),
                rs.getString("telefono")
        );

        // Extrae los atributos comunes de la tabla 'ciclo' y el nombre del tipo desde 'tipo_ciclo'
        String codigo = rs.getString("codigo_ficha");
        String tipo = rs.getString("tipo");
        String marca = rs.getString("marca");
        String modelo = rs.getString("modelo");
        int anio = rs.getInt("anio_fabricacion");
        int km = rs.getInt("kilometros_recorridos");
        String estado = rs.getString("estado");

        // Instancia la subclase exacta según el valor de la columna 'tipo'
        if ("BICICLETA".equalsIgnoreCase(tipo)) {
            return new Bicicleta(
                    codigo, marca, modelo, anio, km, estado, ciclista,
                    rs.getInt("cantidad_velocidades"),
                    rs.getString("modalidad"),
                    rs.getBoolean("cadena_bici")
            );
        } else if ("SCOOTER".equalsIgnoreCase(tipo)) {
            return new ScooterElectrico(
                    codigo, marca, modelo, anio, km, estado, ciclista,
                    rs.getInt("potencia_motor"),
                    rs.getString("tipo_neumatico")
            );
        } else if ("CARGA".equalsIgnoreCase(tipo)) {
            return new BicicletaCarga(
                    codigo, marca, modelo, anio, km, estado, ciclista,
                    rs.getDouble("capacidad_carga"),
                    rs.getInt("cantidad_ruedas"),
                    rs.getBoolean("cadena_carga")
            );
        }
        throw new SQLException("Tipo de ciclo no soportado en base de datos: " + tipo);
    }
}