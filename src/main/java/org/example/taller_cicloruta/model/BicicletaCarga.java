package org.example.taller_cicloruta.model;

/**
 * Bicicleta de carga atendida en el taller. Implementa TransmisionMecanica.
 */
public class BicicletaCarga extends Ciclo implements TransmisionMecanica {

    private static final int COSTO_BASE = 40000;
    private static final int CARGO_POR_RUEDA = 8000;

    private double capacidadCarga;
    private int cantidadRuedas;
    private boolean requiereMantencionCadena;

    public BicicletaCarga() {
    }

    public BicicletaCarga(String codigoFicha, String marca, String modelo,
                          int anioFabricacion, int kilometrosRecorridos,
                          String estado, Ciclista ciclista,
                          double capacidadCarga, int cantidadRuedas,
                          boolean requiereMantencionCadena) {
        super(codigoFicha, marca, modelo, anioFabricacion, kilometrosRecorridos, estado, ciclista);
        setCapacidadCarga(capacidadCarga);
        setCantidadRuedas(cantidadRuedas);
        setRequiereMantencionCadena(requiereMantencionCadena);
    }

    public double getCapacidadCarga() {
        return capacidadCarga;
    }

    public void setCapacidadCarga(double capacidadCarga) {
        if (capacidadCarga < 0 || capacidadCarga > 150) {
            throw new IllegalArgumentException("La capacidad de carga debe estar entre 0 y 150 kg.");
        }
        this.capacidadCarga = capacidadCarga;
    }

    public int getCantidadRuedas() {
        return cantidadRuedas;
    }

    public void setCantidadRuedas(int cantidadRuedas) {
        if (cantidadRuedas < 2 || cantidadRuedas > 4) {
            throw new IllegalArgumentException("La cantidad de ruedas debe estar entre 2 y 4.");
        }
        this.cantidadRuedas = cantidadRuedas;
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
            return "Tensión y lubricación de cadena reforzada (" + capacidadCarga + " kg).";
        }
        return "Sin servicio adicional de cadena.";
    }

    @Override
    protected boolean validarFormatoCodigo(String codigo) {
        return codigo.matches("^CAR\\d{3}$");
    }

    @Override
    public int calcularCostoMantencion() {
        int costo = COSTO_BASE + (CARGO_POR_RUEDA * cantidadRuedas);
        if (requiereMantencionCadena) {
            costo += COSTO_LUBRICACION_CADENA;
        }
        return costo;
    }

    @Override
    public String getTipo() {
        return "CARGA";
    }

    @Override
    public String getDetalleEspecifico() {
        return capacidadCarga + " kg | " + cantidadRuedas + " ruedas" + (requiereMantencionCadena ? " + Cadena" : "");
    }
}