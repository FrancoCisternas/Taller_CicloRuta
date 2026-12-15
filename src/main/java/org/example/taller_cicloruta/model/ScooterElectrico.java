package org.example.taller_cicloruta.model;


/**
 * Scooter eléctrico atendido en el taller. No posee transmisión por cadena.
 */
public class ScooterElectrico extends Ciclo {

    private static final int COSTO_BASE = 30000;

    private int potenciaMotor;
    private String tipoNeumatico;

    public ScooterElectrico() {
    }

    public ScooterElectrico(String codigoFicha, String marca, String modelo,
                            int anioFabricacion, int kilometrosRecorridos,
                            String estado, Ciclista ciclista,
                            int potenciaMotor, String tipoNeumatico) {
        super(codigoFicha, marca, modelo, anioFabricacion, kilometrosRecorridos, estado, ciclista);
        setPotenciaMotor(potenciaMotor);
        setTipoNeumatico(tipoNeumatico);
    }

    public int getPotenciaMotor() {
        return potenciaMotor;
    }

    public void setPotenciaMotor(int potenciaMotor) {
        if (potenciaMotor < 250 || potenciaMotor > 3000) {
            throw new IllegalArgumentException("La potencia del motor debe estar entre 250 y 3000 W.");
        }
        this.potenciaMotor = potenciaMotor;
    }

    public String getTipoNeumatico() {
        return tipoNeumatico;
    }

    public void setTipoNeumatico(String tipoNeumatico) {
        if (tipoNeumatico == null || tipoNeumatico.trim().isEmpty()) {
            throw new IllegalArgumentException("El tipo de neumático es obligatorio.");
        }
        String norm = tipoNeumatico.trim().toUpperCase().replace("Ó", "O").replace("Á", "A");
        if (!norm.equals("SOLIDO") && !norm.equals("CAMARA") && !norm.equals("TUBELESS")) {
            throw new IllegalArgumentException("Tipo de neumático inválido (use SOLIDO, CAMARA o TUBELESS).");
        }
        this.tipoNeumatico = norm;
    }

    @Override
    protected boolean validarFormatoCodigo(String codigo) {
        return codigo.matches("^SCO\\d{3}$");
    }

    @Override
    public int calcularCostoMantencion() {
        if (potenciaMotor > 800) {
            return COSTO_BASE + 9000;
        }
        return COSTO_BASE;
    }

    @Override
    public String getTipo() {
        return "SCOOTER";
    }

    @Override
    public String getDetalleEspecifico() {
        return potenciaMotor + " W | Neumático " + tipoNeumatico;
    }
}