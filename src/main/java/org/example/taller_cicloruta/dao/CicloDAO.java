package org.example.taller_cicloruta.dao;


import org.example.taller_cicloruta.model.Ciclista;
import org.example.taller_cicloruta.model.Ciclo;

import java.util.List;
import java.util.Optional;

public interface CicloDAO {

    List<Ciclo> obtenerTodos();

    void insertar(Ciclo ciclo);

    void actualizar(Ciclo ciclo);

    void eliminar(String codigoFicha);

    Optional<Ciclo> buscarPorCodigo(String codigoFicha);

    Optional<Ciclista> buscarCiclistaPorRut(String rut);
}