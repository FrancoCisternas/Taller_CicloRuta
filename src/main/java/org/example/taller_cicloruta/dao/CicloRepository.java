// Define el paquete de la capa de acceso a datos y reglas de negocio
package org.example.taller_cicloruta.dao;

// Importaciones de JavaFX para manejar listas observables que notifican cambios automáticamente a la UI
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

// Importaciones de las entidades del modelo
import org.example.taller_cicloruta.model.Ciclista;
import org.example.taller_cicloruta.model.Ciclo;

// Utilidad estándar de Java para manejar búsquedas sin retornar null
import java.util.Optional;

/**
 * Capa de Repositorio (Patrón Repository).
 * Actúa como único punto de contacto para los controladores (MainController y FormularioController),
 * ocultando el acceso directo a SQL/DAO (Indicador IE 2.7.1).
 * Sus dos responsabilidades principales son:
 * 1) Mantener la ObservableList en memoria sincronizada con la base de datos MySQL.
 * 2) Garantizar las reglas de negocio antes de insertar en BD:
 *    - R1: Código de ficha único.
 *    - R2: Máximo 5 ciclos activos (no entregados) por ciclista.
 *    - R3: Capacidad máxima simultánea en taller por tipo (10 bicis, 6 scooters, 3 carga).
 */
public class CicloRepository {

    // Constantes de negocio definidas por el enunciado del taller CicloRuta
    private static final int MAX_CICLOS_POR_CICLISTA = 5; // Límite R2 por cliente
    private static final int MAX_BICICLETAS_TALLER = 10;  // Tope R3 para Bicicletas activas
    private static final int MAX_SCOOTERS_TALLER = 6;     // Tope R3 para Scooters activos
    private static final int MAX_CARGA_TALLER = 3;        // Tope R3 para Bicicletas de Carga activas

    // Referencia a la interfaz CicloDAO (permite cambiar de MySQL a otra fuente sin tocar este código)
    private final CicloDAO dao;

    // Lista reactiva en memoria: cuando se agrega, actualiza o elimina aquí, la TableView de JavaFX se entera sola
    private final ObservableList<Ciclo> ciclos = FXCollections.observableArrayList();

    /**
     * Constructor por defecto: conecta el repositorio con la implementación real de MySQL.
     */
    public CicloRepository() {
        this(new CicloMySQLDAO());
    }

    /**
     * Constructor con inyección de dependencias: recibe cualquier implementación de CicloDAO.
     * Facilita pruebas unitarias o cambios de motor de base de datos sin modificar el repositorio.
     */
    public CicloRepository(CicloDAO dao) {
        if (dao == null) {
            throw new IllegalArgumentException("El DAO no puede ser nulo.");
        }
        this.dao = dao;
    }

    /**
     * Expone la ObservableList hacia la interfaz gráfica para enlazarla con TableView y FilteredList.
     */
    public ObservableList<Ciclo> getCiclos() {
        return ciclos;
    }

    /**
     * Sincroniza la lista en memoria trayendo todos los registros actualizados desde MySQL.
     * setAll() reemplaza el contenido completo de la lista disparando una sola notificación a la UI.
     */
    public void cargarTodos() {
        ciclos.setAll(dao.obtenerTodos());
    }

    /**
     * Orquesta el alta de una nueva ficha en el sistema:
     * 1. Verifica que el código de ficha no esté duplicado en MySQL (R1).
     * 2. Valida que haya cupo disponible en el taller para ese tipo de vehículo (R3).
     * 3. Valida que el cliente no supere los 5 vehículos activos en reparación (R2).
     * 4. Si todo cumple, inserta en MySQL y luego agrega el objeto a la lista en memoria.
     */
    public void registrar(Ciclo nuevoCiclo) {
        // Verifica unicidad del código consultando directamente la clave primaria en BD
        if (dao.buscarPorCodigo(nuevoCiclo.getCodigoFicha()).isPresent()) {
            throw new PersistenciaException("Ya existe una ficha con el código " + nuevoCiclo.getCodigoFicha() + ".");
        }
        // Ejecuta las validaciones de reglas de negocio R3 y R2 antes de tocar la base de datos
        validarCapacidadPorTipo(nuevoCiclo);
        validarLimitePorCiclista(nuevoCiclo.getCiclista());

        // Persiste en MySQL (transacción en 3 tablas) y actualiza la lista observable en memoria
        dao.insertar(nuevoCiclo);
        ciclos.add(nuevoCiclo);
    }

    /**
     * Actualiza una ficha existente en MySQL y recarga la lista en memoria para reflejar
     * los cambios (por ejemplo, si pasó a ENTREGADO y liberó un cupo activo).
     */
    public void actualizar(Ciclo cicloEditado) {
        dao.actualizar(cicloEditado);
        cargarTodos();
    }

    /**
     * Elimina la ficha de la base de datos por su código y la quita de la lista observable en memoria.
     */
    public void eliminar(Ciclo ciclo) {
        dao.eliminar(ciclo.getCodigoFicha());
        ciclos.remove(ciclo);
    }

    /**
     * Delega al DAO la búsqueda de un ciclista por RUT para autocompletar sus datos en el formulario.
     */
    public Optional<Ciclista> buscarCiclistaPorRut(String rut) {
        return dao.buscarCiclistaPorRut(rut);
    }

    /**
     * Regla de Negocio R3 (Capacidad máxima del taller por tipo de ciclo):
     * Cuenta cuántos vehículos del mismo tipo están actualmente en el taller (excluyendo los ENTREGADOS)
     * y bloquea el ingreso si se alcanzó el tope físico (10 bicis, 6 scooters o 3 de carga).
     */
    private void validarCapacidadPorTipo(Ciclo nuevo) {
        String tipo = nuevo.getTipo();

        // Usa Java Streams para filtrar solo las fichas activas (!estaEntregado()) del mismo tipo
        long activos = ciclos.stream()
                .filter(c -> !c.estaEntregado())
                .filter(c -> c.getTipo().equals(tipo))
                .count();

        // Determina el límite máximo permitido según el tipo de vehículo
        int tope = switch (tipo) {
            case "BICICLETA" -> MAX_BICICLETAS_TALLER;
            case "SCOOTER" -> MAX_SCOOTERS_TALLER;
            case "CARGA" -> MAX_CARGA_TALLER;
            default -> throw new PersistenciaException("Tipo de ciclo no soportado: " + tipo);
        };

        // Si los activos iguales o superan el tope, lanza PersistenciaException para detener el registro
        if (activos >= tope) {
            throw new PersistenciaException("Capacidad máxima alcanzada en taller para " + tipo + " (" + tope + " activos).");
        }
    }

    /**
     * Regla de Negocio R2 (Máximo 5 ciclos activos por ciclista):
     * Cuenta cuántos vehículos no entregados tiene actualmente ese mismo cliente (comparando por RUT via equals)
     * y bloquea el ingreso si ya tiene 5 en el taller. Al entregarse uno, se libera automáticamente el cupo.
     */
    private void validarLimitePorCiclista(Ciclista ciclista) {
        // Filtra las fichas no entregadas cuyo dueño coincida con el ciclista (usa Ciclista.equals() por RUT)
        long activosCiclista = ciclos.stream()
                .filter(c -> !c.estaEntregado())
                .filter(c -> c.getCiclista().equals(ciclista))
                .count();

        if (activosCiclista >= MAX_CICLOS_POR_CICLISTA) {
            throw new PersistenciaException("El ciclista " + ciclista.getNombreCompleto() + " ya alcanzó el límite de 5 ciclos activos.");
        }
    }
}