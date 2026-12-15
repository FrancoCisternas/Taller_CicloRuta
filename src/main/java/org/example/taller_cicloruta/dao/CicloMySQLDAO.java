package org.example.taller_cicloruta.dao;

import org.example.taller_cicloruta.model.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CicloMySQLDAO implements CicloDAO {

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

    private static final String SQL_BUSCAR_CICLISTA = """
            SELECT rut, nombre_completo, telefono
            FROM ciclista
            WHERE rut = ?
            """;

    private static final String SQL_GUARDAR_CICLISTA = """
            INSERT INTO ciclista (rut, nombre_completo, telefono)
            VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE nombre_completo = VALUES(nombre_completo), telefono = VALUES(telefono)
            """;

    private static final String SQL_ACTUALIZAR_CICLISTA = """
            UPDATE ciclista
            SET nombre_completo = ?, telefono = ?
            WHERE rut = ?
            """;

    private static final String SQL_INSERTAR_CICLO = """
            INSERT INTO ciclo (codigo_ficha, id_tipo, rut_ciclista, marca, modelo, anio_fabricacion, kilometros_recorridos, estado, costo_estimado)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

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

    private static final String SQL_ACTUALIZAR_CICLO = """
            UPDATE ciclo
            SET marca = ?, modelo = ?, anio_fabricacion = ?, kilometros_recorridos = ?, estado = ?, costo_estimado = ?
            WHERE codigo_ficha = ?
            """;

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

    private static final String SQL_ELIMINAR_CICLO = """
            DELETE FROM ciclo
            WHERE codigo_ficha = ?
            """;

    private final ConexionBD conexionBD;

    public CicloMySQLDAO() {
        this.conexionBD = new ConexionBD();
    }

    public CicloMySQLDAO(ConexionBD conexionBD) {
        this.conexionBD = conexionBD;
    }

    @Override
    public List<Ciclo> obtenerTodos() {
        List<Ciclo> ciclos = new ArrayList<>();

        try (Connection conexion = conexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_OBTENER_TODOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                ciclos.add(mapearCiclo(rs));
            }
            return ciclos;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al obtener las fichas desde la base de datos.", e);
        }
    }

    @Override
    public Optional<Ciclo> buscarPorCodigo(String codigoFicha) {
        try (Connection conexion = conexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_POR_CODIGO)) {

            ps.setString(1, codigoFicha.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearCiclo(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar la ficha " + codigoFicha + ".", e);
        }
    }

    @Override
    public Optional<Ciclista> buscarCiclistaPorRut(String rut) {
        try (Connection conexion = conexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_CICLISTA)) {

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

    @Override
    public void insertar(Ciclo ciclo) {
        if (ciclo == null) {
            throw new PersistenciaException("No se pudo insertar la ficha: los datos son nulos.");
        }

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
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                try (PreparedStatement psCiclista = conexion.prepareStatement(SQL_GUARDAR_CICLISTA)) {
                    psCiclista.setString(1, ciclo.getCiclista().getRut());
                    psCiclista.setString(2, ciclo.getCiclista().getNombreCompleto());
                    psCiclista.setString(3, ciclo.getCiclista().getTelefono());
                    psCiclista.executeUpdate();
                }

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

                conexion.commit();
            } catch (SQLException | PersistenciaException e) {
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
                try {
                    conexion.setAutoCommit(autoCommitOriginal);
                } catch (SQLException ignored) {
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo insertar la ficha: no fue posible conectarse a la base de datos.", e);
        }
    }

    @Override
    public void actualizar(Ciclo ciclo) {
        if (ciclo == null) {
            throw new PersistenciaException("No se pudo actualizar la ficha: los datos son nulos.");
        }

        try (Connection conexion = conexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                try (PreparedStatement psCiclista = conexion.prepareStatement(SQL_ACTUALIZAR_CICLISTA)) {
                    psCiclista.setString(1, ciclo.getCiclista().getNombreCompleto());
                    psCiclista.setString(2, ciclo.getCiclista().getTelefono());
                    psCiclista.setString(3, ciclo.getCiclista().getRut());
                    psCiclista.executeUpdate();
                }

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

                conexion.commit();
            } catch (SQLException | PersistenciaException e) {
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

    private Ciclo mapearCiclo(ResultSet rs) throws SQLException {
        Ciclista ciclista = new Ciclista(
                rs.getString("rut_ciclista"),
                rs.getString("nombre_completo"),
                rs.getString("telefono")
        );

        String codigo = rs.getString("codigo_ficha");
        String tipo = rs.getString("tipo");
        String marca = rs.getString("marca");
        String modelo = rs.getString("modelo");
        int anio = rs.getInt("anio_fabricacion");
        int km = rs.getInt("kilometros_recorridos");
        String estado = rs.getString("estado");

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