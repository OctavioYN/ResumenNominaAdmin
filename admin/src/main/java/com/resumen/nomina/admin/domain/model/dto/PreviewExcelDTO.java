package com.resumen.nomina.admin.domain.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * DTO para mostrar preview de datos del Excel
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PreviewExcelDTO {

    private String nombreHoja;
    private List<String> columnas;
    private Integer totalFilas;
    private Integer filasPreview;  // Cantidad de filas en el preview
    private List<Map<String, Object>> datos;  // Primeras N filas

    /**
     * Información de una columna detectada
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ColumnaInfo {
        private String nombreExcel;      // Nombre en el Excel (A, B, C...)
        private String nombreDetectado;  // Nombre en la primera fila
        private String campoMapeado;     // Campo en DatosInteligencia
        private String tipoDato;         // String, Integer, Double
        private Boolean requerido;
        private Integer valoresNulos;
        private Integer valoresUnicos;
    }
}
