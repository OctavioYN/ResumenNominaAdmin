package com.resumen.nomina.admin.domain.model;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Resultado de la validación de un archivo Excel
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoValidacion {

    @Builder.Default
    private Boolean estructuraValida = false;

    @Builder.Default
    private Boolean datosValidos = false;

    @Builder.Default
    private Integer totalRegistrosValidados = 0;

    @Builder.Default
    private Integer registrosValidos = 0;

    @Builder.Default
    private Integer registrosConErrores = 0;

    @Builder.Default
    private Integer registrosConAdvertencias = 0;

    @Builder.Default
    private List<String> columnasDetectadas = new ArrayList<>();

    @Builder.Default
    private List<String> columnasFaltantes = new ArrayList<>();

    @Builder.Default
    private List<String> columnasExtra = new ArrayList<>();

    @Builder.Default
    private List<String> erroresEstructura = new ArrayList<>();

    @Builder.Default
    private List<String> advertencias = new ArrayList<>();

    @Builder.Default
    private List<ErrorValidacionDTO> erroresDatos = new ArrayList<>();

    /**
     * Verifica si la validación fue exitosa
     */
    public boolean esExitosa() {
        return estructuraValida && registrosConErrores == 0;
    }

    /**
     * Verifica si hay advertencias pero es procesable
     */
    public boolean esProcesable() {
        return estructuraValida && registrosConErrores == 0;
    }

    /**
     * Agrega un error de validación de datos
     */
    public void agregarErrorDatos(int fila, String campo, String mensaje) {
        if (erroresDatos == null) erroresDatos = new ArrayList<>();
        erroresDatos.add(new ErrorValidacionDTO(fila, campo, mensaje));
        registrosConErrores++;
    }

    /**
     * Agrega una advertencia
     */
    public void agregarAdvertencia(String mensaje) {
        if (advertencias == null) advertencias = new ArrayList<>();
        advertencias.add(mensaje);
    }

    // ========== CLASE INTERNA ==========

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorValidacionDTO {
        private Integer fila;
        private String campo;
        private String mensaje;
    }
}