package com.resumen.nomina.admin.domain.model.dto;


import com.resumen.nomina.admin.domain.model.EstadoCarga;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * DTO de respuesta para operaciones de carga de Excel
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CargaExcelResponse {

    private Boolean success;
    private String mensaje;

    // Identificación
    private String codigoCarga;
    private String nombreArchivo;

    // Estado
    private EstadoCarga estado;
    private String estadoDescripcion;

    // Fechas
    private LocalDateTime fechaCarga;
    private LocalDateTime fechaInicioProceso;
    private LocalDateTime fechaFinProceso;
    private Long duracionSegundos;

    // Usuario
    private String usuarioCarga;

    // Metadata del archivo
    private Long tamañoBytes;
    private String tamañoLegible;
    private Integer totalFilas;
    private Integer totalHojas;
    private List<String> nombresHojas;

    // Períodos
    private List<String> periodosCargados;

    // Validación
    private Boolean validacionExitosa;
    private Integer registrosValidos;
    private Integer registrosConErrores;
    private Integer registrosConAdvertencias;
    private List<String> advertencias;
    private List<String> errores;

    // Resultados del procesamiento
    private Integer registrosInsertados;
    private Integer registrosActualizados;

    // Preview de datos (opcional)
    private List<Map<String, Object>> previewDatos;

    /**
     * Crea una respuesta de éxito
     */
    public static CargaExcelResponse exitoso(String codigoCarga, String mensaje) {
        return CargaExcelResponse.builder()
                .success(true)
                .codigoCarga(codigoCarga)
                .mensaje(mensaje)
                .build();
    }

    /**
     * Crea una respuesta de error
     */
    public static CargaExcelResponse error(String mensaje) {
        return CargaExcelResponse.builder()
                .success(false)
                .mensaje(mensaje)
                .build();
    }

    /**
     * Formatea el tamaño del archivo en formato legible
     */
    public static String formatearTamaño(Long bytes) {
        if (bytes == null || bytes == 0) return "0 B";

        String[] unidades = {"B", "KB", "MB", "GB"};
        int indice = 0;
        double tamaño = bytes;

        while (tamaño >= 1024 && indice < unidades.length - 1) {
            tamaño /= 1024;
            indice++;
        }

        return String.format("%.2f %s", tamaño, unidades[indice]);
    }
}