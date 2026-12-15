package org.example.taller_cicloruta.dao;


import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.example.taller_cicloruta.model.Ciclista;
import org.example.taller_cicloruta.model.Ciclo;

import java.util.Optional;

/**
 * Centraliza las operaciones sobre la colección observable y las reglas de negocio
 * del taller (R2: máximo 5 ciclos por ciclista; R3: topes de capacidad por tipo).
 * El controlador interactúa únicamente con esta clase (IE 2.7.1).
 */
public class CicloRepository {

    private static final int MAX_CICLOS_POR_CICLISTA = 5;
    private static final int MAX_BICICLETAS_TALLER = 10;
    private static final int MAX_SCOOTERS_TALLER = 6;
    private static final int MAX_CARGA_TALLER = 3;

    private final CicloDAO dao;
    private final ObservableList<Ciclo> ciclos = FXCollections.observableArrayList();

    public CicloRepository() {
        this(new CicloMySQLDAO());
    }

    public CicloRepository(CicloDAO dao) {
        if (dao == null) {
            throw new IllegalArgumentException("El DAO no puede ser nulo.");
        }
        this.dao = dao;
    }

    public ObservableList<Ciclo> getCiclos() {
        return ciclos;
    }

    public void cargarTodos() {
        ciclos.setAll(dao.obtenerTodos());
    }

    public void registrar(Ciclo nuevoCiclo) {
        if (dao.buscarPorCodigo(nuevoCiclo.getCodigoFicha()).isPresent()) {
            throw new PersistenciaException("Ya existe una ficha con el código " + nuevoCiclo.getCodigoFicha() + ".");
        }
        validarCapacidadPorTipo(nuevoCiclo);
        validarLimitePorCiclista(nuevoCiclo.getCiclista());

        dao.insertar(nuevoCiclo);
        ciclos.add(nuevoCiclo);
    }

    public void actualizar(Ciclo cicloEditado) {
        dao.actualizar(cicloEditado);
        cargarTodos();
    }

    public void eliminar(Ciclo ciclo) {
        dao.eliminar(ciclo.getCodigoFicha());
        ciclos.remove(ciclo);
    }

    public Optional<Ciclista> buscarCiclistaPorRut(String rut) {
        return dao.buscarCiclistaPorRut(rut);
    }

    private void validarCapacidadPorTipo(Ciclo nuevo) {
        String tipo = nuevo.getTipo();
        long activos = ciclos.stream()
                .filter(c -> !c.estaEntregado())
                .filter(c -> c.getTipo().equals(tipo))
                .count();

        int tope = switch (tipo) {
            case "BICICLETA" -> MAX_BICICLETAS_TALLER;
            case "SCOOTER" -> MAX_SCOOTERS_TALLER;
            case "CARGA" -> MAX_CARGA_TALLER;
            default -> throw new PersistenciaException("Tipo de ciclo no soportado: " + tipo);
        };

        if (activos >= tope) {
            throw new PersistenciaException("Capacidad máxima alcanzada en taller para " + tipo + " (" + tope + " activos).");
        }
    }

    private void validarLimitePorCiclista(Ciclista ciclista) {
        long activosCiclista = ciclos.stream()
                .filter(c -> !c.estaEntregado())
                .filter(c -> c.getCiclista().equals(ciclista))
                .count();

        if (activosCiclista >= MAX_CICLOS_POR_CICLISTA) {
            throw new PersistenciaException("El ciclista " + ciclista.getNombreCompleto() + " ya alcanzó el límite de 5 ciclos activos.");
        }
    }
}