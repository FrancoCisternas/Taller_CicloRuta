package org.example.taller_cicloruta.model;

/**
 * Bicicleta tradicional atendida en el taller. Implementa TransmisionMecanica.
 */
public class Bicicleta extends Ciclo implements TransmisionMecanica {

    private static final int COSTO_BASE = 20000;

    private int cantidadVelocidades;
    private String modalidad;
    private boolean requiereMantencionCadena;

    public Bicicleta() {
    }

    public Bicicleta(String codigoFicha, String marca, String modelo,
                     int anioFabricacion, int kilometrosRecorridos,
                     String estado, Ciclista ciclista,
                     int cantidadVelocidades, String modalidad,
                     boolean requiereMantencionCadena) {
        super(codigoFicha, marca, modelo, anioFabricacion, kilometrosRecorridos, estado, ciclista);
        setCantidadVelocidades(cantidadVelocidades);
        setModalidad(modalidad);
        setRequiereMantencionCadena(requiereMantencionCadena);
    }

    public int getCantidadVelocidades() {
        return cantidadVelocidades;
    }

    public void setCantidadVelocidades(int cantidadVelocidades) {
        if (cantidadVelocidades < 1 || cantidadVelocidades > 24) {
            throw new IllegalArgumentException("La cantidad de velocidades debe estar entre 1 y 24.");
        }
        this.cantidadVelocidades = cantidadVelocidades;
    }

    public String getModalidad() {
        return modalidad;
    }

    public void setModalidad(String modalidad) {
        if (modalidad == null || modalidad.trim().isEmpty()) {
            throw new IllegalArgumentException("La modalidad de la bicicleta es obligatoria.");
        }
        String norm = modalidad.trim().toUpperCase().replace("Ñ", "N");
        if (!norm.equals("URBANA") && !norm.equals("RUTA") && !norm.equals("MONTANA")) {
            throw new IllegalArgumentException("Modalidad inválida (use URBANA, RUTA o MONTANA).");
        }
        this.modalidad = norm;
    }

    @Override
    public boolean isRequiereMantencionCadena() {
        return requiereMantencionCadena;
    }

    @Override
    public void setRequiereMantencionCadena(boolean requiereMantencionCadena) {
        this.requiereMantencionCadena = requiereMantencionCadena;
    }

    @Override
    public String obtenerPautaTransmision() {
        if (requiereMantencionCadena) {
            return "Limpieza y lubricación de cadena (" + cantidadVelocidades + " velocidades).";
        }
        return "Sin servicio adicional de cadena.";
    }

    @Override
    protected boolean validarFormatoCodigo(String codigo) {
        return codigo.matches("^BIC\\d{3}$");
    }

    @Override
    public int calcularCostoMantencion() {
        int costo = COSTO_BASE;
        if ("MONTANA".equals(modalidad)) {
            costo += 6000;
        } else if ("URBANA".equals(modalidad)) {
            costo -= 4000;
        }
        if (requiereMantencionCadena) {
            costo += COSTO_LUBRICACION_CADENA;
        }
        return costo;
    }

    @Override
    public String getTipo() {
        return "BICICLETA";
    }

    @Override
    public String getDetalleEspecifico() {
        return modalidad + " | " + cantidadVelocidades + " vel." + (requiereMantencionCadena ? " + Cadena" : "");
    }
}