package org.example.taller_cicloruta.model;


/**
 * Contrato que cumplen los vehículos con transmisión mecánica por cadena
 * (Bicicleta y BicicletaCarga).
 */
public interface TransmisionMecanica {

    int COSTO_LUBRICACION_CADENA = 4500;

    boolean isRequiereMantencionCadena();

    void setRequiereMantencionCadena(boolean requiereMantencionCadena);

    String obtenerPautaTransmision();
}