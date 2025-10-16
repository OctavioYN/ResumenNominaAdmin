package com.resumen.nomina.admin.domain.model;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Modelo de dominio para registrar las cargas de archivos Excel
 * Almacena el historial completo de cada carga realizada
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "CargasExcel")
public class CargaExcel {

    @Id
    private String _id;

    // Identificación única de la carga
    @Indexed(unique = true)
    private String codigoCarga;             // Ejemplo: "CARGA-202540-001"

    // Información del archivo
    private String nombreArchivo;
    private String nombreArchivoOriginal;
    private Long tamañoBytes;
    private String hashMD5;                 // Para evitar cargas duplicadas
    private String rutaArchivo;             // Ruta temporal del archivo

    // Metadata del Excel
    private Integer totalFilas;
    private Integer totalHojas;
    private List<String> nombresHojas;

    // Períodos detectados/cargados
    private List<String> periodosCargados;

    // Información temporal
    private LocalDateTime fechaCarga;
    private LocalDateTime fechaInicioProceso;
    private LocalDateTime fechaFinProceso;
    private String usuarioCarga;

    // Estado del proceso
    private EstadoCarga estado;

    // Progreso del procesamiento
    @Builder.Default
    private ProgresoProcesamientoDTO progreso = new ProgresoProcesamientoDTO();

    // Resultados de validación
    @Builder.Default
    private ResultadoValidacion validacion = new ResultadoValidacion();

    // Resultados del procesamiento
    @Builder.Default
    private ResultadoProcesamientoDTO resultado = new ResultadoProcesamientoDTO();

    // Errores y logs
    @Builder.Default
    private List<ErrorCargaDTO> errores = new ArrayList<>();

    @Builder.Default
    private List<LogCargaDTO> logs = new ArrayList<>();

    // Opciones de procesamiento
    @Builder.Default
    private OpcionesCargaDTO opciones = new OpcionesCargaDTO();

    /**
     * Agrega un log a la carga
     */
    public void agregarLog(String nivel, String mensaje) {
        if (logs == null) logs = new ArrayList<>();
        logs.add(new LogCargaDTO(LocalDateTime.now(), nivel, mensaje));
    }

    /**
     * Agrega un error a la carga
     */
    public void agregarError(int fila, String campo, String mensaje) {
        if (errores == null) errores = new ArrayList<>();
        errores.add(new ErrorCargaDTO(fila, campo, mensaje));
    }

    /**
     * Actualiza el estado y agrega log
     */
    public void cambiarEstado(EstadoCarga nuevoEstado, String mensaje) {
        this.estado = nuevoEstado;
        agregarLog("INFO", "Estado cambiado a " + nuevoEstado + ": " + mensaje);
    }

    /**
     * Calcula la duración del proceso en segundos
     */
    public Long getDuracionSegundos() {
        if (fechaInicioProceso != null && fechaFinProceso != null) {
            return java.time.Duration.between(fechaInicioProceso, fechaFinProceso).getSeconds();
        }
        return null;
    }

    // ========== CLASES INTERNAS PARA DTOs ==========

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ProgresoProcesamientoDTO {
        private String etapaActual;
        private Integer porcentaje;
        private Integer registrosProcesados;
        private Integer registrosTotales;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ResultadoProcesamientoDTO {
        private Integer registrosInsertados;
        private Integer registrosActualizados;
        private Integer registrosConErrores;
        private Long tiempoProcesamientoSegundos;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OpcionesCargaDTO {
        @Builder.Default
        private Boolean reemplazarDatosExistentes = true;
        @Builder.Default
        private Boolean crearBackup = false;
        @Builder.Default
        private Boolean recalcularIndicadores = false;
        @Builder.Default
        private Boolean sincronizarCompensaciones = false;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorCargaDTO {
        private Integer fila;
        private String campo;
        private String mensaje;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LogCargaDTO {
        private LocalDateTime timestamp;
        private String nivel;  // INFO, WARN, ERROR
        private String mensaje;
    }
}