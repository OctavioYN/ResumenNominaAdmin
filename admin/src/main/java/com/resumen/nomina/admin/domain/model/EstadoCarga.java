package com.resumen.nomina.admin.domain.model;


import lombok.Getter;

/**
 * Estados posibles de una carga de Excel
 */
@Getter
public enum EstadoCarga {
    PENDIENTE("Pendiente", "Archivo recibido, esperando validación"),
    VALIDANDO("Validando", "Validando estructura y datos del archivo"),
    VALIDACION_EXITOSA("Validación Exitosa", "Archivo validado correctamente"),
    VALIDACION_FALLIDA("Validación Fallida", "Errores encontrados en la validación"),
    PROCESANDO("Procesando", "Insertando datos en base de datos"),
    COMPLETADO("Completado", "Carga completada exitosamente"),
    ERROR("Error", "Error durante el procesamiento"),
    CANCELADO("Cancelado", "Carga cancelada por el usuario");

    private final String nombre;
    private final String descripcion;

    EstadoCarga(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    /**
     * Verifica si el estado es final (no se puede cambiar)
     */
    public boolean esFinal() {
        return this == COMPLETADO || this == ERROR || this == CANCELADO;
    }

    /**
     * Verifica si el estado permite procesamiento
     */
    public boolean permiteProcesamient() {
        return this == VALIDACION_EXITOSA;
    }
}