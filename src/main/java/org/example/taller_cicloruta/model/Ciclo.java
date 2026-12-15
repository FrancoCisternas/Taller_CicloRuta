package org.example.taller_cicloruta.model;

import java.time.Year;

/**
 * Representa cualquier vehículo atendido en el Taller CicloRuta.
 * Define los atributos comunes, las transiciones de estado y delega en cada
 * subclase el cálculo polimórfico del costo de mantención.
 */
public abstract class Ciclo {

    public static final String ESTADO_RECIBIDO = "RECIBIDO";
    public static final String ESTADO_EN_AJUSTE = "EN_AJUSTE";
    public static final String ESTADO_LISTO = "LISTO";
    public static final String ESTADO_ENTREGADO = "ENTREGADO";

    private String codigoFicha;
    private String marca;
    private String modelo;
    private int anioFabricacion;
    private int kilometrosRecorridos;
    private String estado;
    private Ciclista ciclista;

    protected Ciclo() {
    }

    public Ciclo(String codigoFicha, String marca, String modelo,
                 int anioFabricacion, int kilometrosRecorridos,
                 String estado, Ciclista ciclista) {
        setCodigoFicha(codigoFicha);
        setMarca(marca);
        setModelo(modelo);
        setAnioFabricacion(anioFabricacion);
        setKilometrosRecorridos(kilometrosRecorridos);
        this.estado = validarEstado(estado);
        setCiclista(ciclista);
    }

    public String getCodigoFicha() {
        return codigoFicha;
    }

    public void setCodigoFicha(String codigoFicha) {
        if (codigoFicha == null || codigoFicha.trim().isEmpty()) {
            throw new IllegalArgumentException("El código de ficha es obligatorio.");
        }
        String norm = codigoFicha.trim().toUpperCase();
        if (!validarFormatoCodigo(norm)) {
            throw new IllegalArgumentException("Código de ficha inválido para " + getTipo() + ": " + norm);
        }
        this.codigoFicha = norm;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        if (marca == null || marca.trim().isEmpty()) {
            throw new IllegalArgumentException("La marca no puede estar vacía.");
        }
        this.marca = marca.trim();
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        if (modelo == null || modelo.trim().isEmpty()) {
            throw new IllegalArgumentException("El modelo no puede estar vacío.");
        }
        this.modelo = modelo.trim();
    }

    public int getAnioFabricacion() {
        return anioFabricacion;
    }

    public void setAnioFabricacion(int anioFabricacion) {
        int anioActual = Year.now().getValue();
        if (anioFabricacion < 2000 || anioFabricacion > anioActual) {
            throw new IllegalArgumentException("El año de fabricación debe estar entre 2000 y " + anioActual + ".");
        }
        this.anioFabricacion = anioFabricacion;
    }

    public int getKilometrosRecorridos() {
        return kilometrosRecorridos;
    }

    public void setKilometrosRecorridos(int kilometrosRecorridos) {
        if (kilometrosRecorridos < 0) {
            throw new IllegalArgumentException("Los kilómetros recorridos no pueden ser negativos.");
        }
        this.kilometrosRecorridos = kilometrosRecorridos;
    }

    public String getEstado() {
        return estado;
    }

    /**
     * Valida y aplica el avance secuencial del estado de servicio:
     * RECIBIDO -> EN_AJUSTE -> LISTO -> ENTREGADO.
     */
    public void setEstado(String nuevoEstado) {
        String destino = validarEstado(nuevoEstado);
        if (this.estado != null && !esTransicionValida(this.estado, destino)) {
            throw new IllegalStateException("Transición inválida: no se puede pasar de " + this.estado + " a " + destino + ".");
        }
        this.estado = destino;
    }

    public boolean estaEntregado() {
        return ESTADO_ENTREGADO.equals(this.estado);
    }

    private String validarEstado(String estado) {
        if (estado == null || estado.trim().isEmpty()) {
            throw new IllegalArgumentException("El estado del servicio es obligatorio.");
        }
        String norm = estado.trim().toUpperCase();
        if (!norm.equals(ESTADO_RECIBIDO) && !norm.equals(ESTADO_EN_AJUSTE)
                && !norm.equals(ESTADO_LISTO) && !norm.equals(ESTADO_ENTREGADO)) {
            throw new IllegalArgumentException("Estado de servicio no reconocido: " + estado);
        }
        return norm;
    }

    private boolean esTransicionValida(String actual, String destino) {
        if (actual.equals(destino)) {
            return true;
        }
        if (ESTADO_RECIBIDO.equals(actual)) {
            return ESTADO_EN_AJUSTE.equals(destino);
        }
        if (ESTADO_EN_AJUSTE.equals(actual)) {
            return ESTADO_LISTO.equals(destino);
        }
        if (ESTADO_LISTO.equals(actual)) {
            return ESTADO_ENTREGADO.equals(destino);
        }
        return false;
    }

    public Ciclista getCiclista() {
        return ciclista;
    }

    public void setCiclista(Ciclista ciclista) {
        if (ciclista == null) {
            throw new IllegalArgumentException("Debe asociar un ciclista válido a la ficha.");
        }
        this.ciclista = ciclista;
    }

    protected abstract boolean validarFormatoCodigo(String codigo);

    public abstract int calcularCostoMantencion();

    public abstract String getTipo();

    public abstract String getDetalleEspecifico();

    @Override
    public String toString() {
        return codigoFicha + " - " + marca + " " + modelo;
    }
}