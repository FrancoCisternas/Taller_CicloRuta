// Define el paquete del modelo de dominio donde reside la jerarquía y contratos del proyecto
package org.example.taller_cicloruta.model;

/**
 * Interfaz que define el contrato técnico para aquellos ciclos que poseen transmisión mecánica
 * mediante cadena (en este dominio: Bicicleta y BicicletaCarga).
 *
 * ¿Por qué es una interfaz y no está dentro de la clase abstracta Ciclo?
 * Porque 'ScooterElectrico' también es un 'Ciclo', pero NO tiene cadena. Al extraer este
 * comportamiento a una interfaz independiente (Principio de Segregación de Interfaces),
 * evitamos obligar a ScooterElectrico a implementar métodos o atributos que no le corresponden,
 * mientras permitimos que Bicicleta y BicicletaCarga compartan la misma tarifa y comportamiento.
 */
public interface TransmisionMecanica {

    // Constante pública, estática y final (en las interfaces de Java todo atributo es 'public static final' por defecto).
    // Centraliza el recargo único ($4.500 CLP) por limpieza y lubricación de cadena para todas las clases que la implementen.
    int COSTO_LUBRICACION_CADENA = 4500;

    /**
     * Consulta si el cliente solicitó el servicio adicional de mantención de cadena.
     */
    boolean isRequiereMantencionCadena();

    /**
     * Define si el vehículo requiere o no el servicio adicional de mantención de cadena.
     */
    void setRequiereMantencionCadena(boolean requiereMantencionCadena);

    /**
     * Método polimórfico: obliga a cada clase que implementa la interfaz a entregar su propia
     * descripción técnica de mantenimiento (pauta según velocidades en Bicicleta o según carga en BicicletaCarga).
     */
    String obtenerPautaTransmision();
}