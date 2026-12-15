package org.example.taller_cicloruta.model;

import java.util.Objects;

/**
 * Representa al ciclista (dueño) asociado a una o más fichas de mantención.
 */
public class Ciclista {

    private String rut;
    private String nombreCompleto;
    private String telefono;

    public Ciclista() {
    }

    public Ciclista(String rut, String nombreCompleto, String telefono) {
        setRut(rut);
        setNombreCompleto(nombreCompleto);
        setTelefono(telefono);
    }

    public String getRut() {
        return rut;
    }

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

    public void setNombreCompleto(String nombreCompleto) {
        if (nombreCompleto == null || nombreCompleto.trim().length() < 3) {
            throw new IllegalArgumentException("El nombre del ciclista debe tener al menos 3 caracteres.");
        }
        this.nombreCompleto = nombreCompleto.trim();
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        if (telefono == null || !telefono.trim().matches("^\\d{9}$")) {
            throw new IllegalArgumentException("El teléfono debe tener exactamente 9 dígitos numéricos.");
        }
        this.telefono = telefono.trim();
    }

    @Override
    public String toString() {
        return nombreCompleto + " (" + rut + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Ciclista ciclista = (Ciclista) o;
        return Objects.equals(rut, ciclista.rut);
    }

    @Override
    public int hashCode() {
        return Objects.hash(rut);
    }
}