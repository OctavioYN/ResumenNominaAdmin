package com.resumen.nomina.admin.presentation.controller;

import com.resumen.nomina.admin.application.service.CargaExcelService;
import com.resumen.nomina.admin.domain.model.CargaExcel;
import com.resumen.nomina.admin.domain.model.dto.CargaExcelResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
        import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * 📊 CONTROLLER DE ADMINISTRACIÓN - CARGA DE EXCEL
 *
 * Endpoints para gestionar la carga de archivos Excel a DatosInteligencia
 *
 * Fase 1 - MVP:
 * - Upload de archivos
 * - Validación de datos
 * - Procesamiento e inserción
 * - Historial de cargas
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/cargas")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class AdminCargaExcelController {

    private final CargaExcelService cargaExcelService;

    /**
     * POST /api/admin/cargas/upload
     * Paso 1: Subir archivo Excel
     *
     * Recibe el archivo, lo valida inicialmente y crea un registro de carga
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CargaExcelResponse> subirArchivo(
            @RequestPart("file") MultipartFile file,
            @RequestParam(defaultValue = "admin") String usuario) {

        log.info("📤 POST /api/admin/cargas/upload - Archivo: {}, Usuario: {}",
                file.getOriginalFilename(), usuario);

        try {
            CargaExcelResponse response = cargaExcelService.subirArchivo(file, usuario);

            if (response.getSuccess()) {
                return ResponseEntity.status(HttpStatus.CREATED).body(response);
            } else {
                return ResponseEntity.badRequest().body(response);
            }

        } catch (Exception e) {
            log.error("❌ Error subiendo archivo: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(CargaExcelResponse.error("Error interno: " + e.getMessage()));
        }
    }

    /**
     * POST /api/admin/cargas/{codigoCarga}/validar
     * Paso 2: Validar datos del Excel
     *
     * Valida la estructura y contenido del archivo
     */
    @PostMapping(value = "/{codigoCarga}/validar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CargaExcelResponse> validarArchivo(
            @PathVariable String codigoCarga,
            @RequestPart("file") MultipartFile file) {

        log.info("🔍 POST /api/admin/cargas/{}/validar", codigoCarga);

        try {
            CargaExcelResponse response = cargaExcelService.validarArchivo(codigoCarga, file);

            if (response.getSuccess()) {
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.badRequest().body(response);
            }

        } catch (Exception e) {
            log.error("❌ Error validando archivo: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(CargaExcelResponse.error("Error validando archivo: " + e.getMessage()));
        }
    }

    /**
     * POST /api/admin/cargas/{codigoCarga}/procesar
     * Paso 3: Procesar y cargar datos
     *
     * Inserta los datos del Excel en DatosInteligencia
     */
    @PostMapping(value = "/{codigoCarga}/procesar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CargaExcelResponse> procesarCarga(
            @PathVariable String codigoCarga,
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false, defaultValue = "true") Boolean reemplazarDatos,
            @RequestParam(required = false, defaultValue = "false") Boolean crearBackup,
            @RequestParam(required = false, defaultValue = "false") Boolean recalcularIndicadores,
            @RequestParam(required = false, defaultValue = "false") Boolean sincronizarCompensaciones) {

        log.info("⚙️ POST /api/admin/cargas/{}/procesar", codigoCarga);
        log.info("   Opciones: reemplazar={}, backup={}, recalcular={}, sincronizar={}",
                reemplazarDatos, crearBackup, recalcularIndicadores, sincronizarCompensaciones);

        try {
            // Preparar opciones
            Map<String, Object> opciones = new HashMap<>();
            opciones.put("reemplazarDatosExistentes", reemplazarDatos);
            opciones.put("crearBackup", crearBackup);
            opciones.put("recalcularIndicadores", recalcularIndicadores);
            opciones.put("sincronizarCompensaciones", sincronizarCompensaciones);

            CargaExcelResponse response = cargaExcelService.procesarCarga(
                    codigoCarga, file, opciones);

            if (response.getSuccess()) {
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.badRequest().body(response);
            }

        } catch (Exception e) {
            log.error("❌ Error procesando carga: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(CargaExcelResponse.error("Error procesando carga: " + e.getMessage()));
        }
    }

    /**
     * POST /api/admin/cargas/completa
     * Endpoint todo-en-uno: Upload + Validación + Procesamiento
     *
     * Simplifica el proceso en un solo endpoint (para casos simples)
     */
    @PostMapping(value = "/completa", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> cargaCompleta(
            @RequestPart("file") MultipartFile file,
            @RequestParam(defaultValue = "admin") String usuario,
            @RequestParam(required = false, defaultValue = "true") Boolean reemplazarDatos) {

        log.info("🚀 POST /api/admin/cargas/completa - Proceso completo");

        Map<String, Object> resultado = new HashMap<>();

        try {
            // Paso 1: Upload
            CargaExcelResponse uploadResponse = cargaExcelService.subirArchivo(file, usuario);
            if (!uploadResponse.getSuccess()) {
                resultado.put("success", false);
                resultado.put("etapaFallida", "UPLOAD");
                resultado.put("error", uploadResponse.getMensaje());
                return ResponseEntity.badRequest().body(resultado);
            }

            String codigoCarga = uploadResponse.getCodigoCarga();
            resultado.put("codigoCarga", codigoCarga);
            resultado.put("paso1_upload", "✅ Completado");

            // Paso 2: Validación
            CargaExcelResponse validacionResponse = cargaExcelService.validarArchivo(
                    codigoCarga, file);

            if (!validacionResponse.getValidacionExitosa()) {
                resultado.put("success", false);
                resultado.put("etapaFallida", "VALIDACION");
                resultado.put("paso2_validacion", "❌ Fallido");
                resultado.put("errores", validacionResponse.getAdvertencias());
                return ResponseEntity.badRequest().body(resultado);
            }

            resultado.put("paso2_validacion", "✅ Completado");
            resultado.put("registrosValidos", validacionResponse.getRegistrosValidos());

            // Paso 3: Procesamiento
            Map<String, Object> opciones = Map.of("reemplazarDatosExistentes", reemplazarDatos);
            CargaExcelResponse procesamientoResponse = cargaExcelService.procesarCarga(
                    codigoCarga, file, opciones);

            if (!procesamientoResponse.getSuccess()) {
                resultado.put("success", false);
                resultado.put("etapaFallida", "PROCESAMIENTO");
                resultado.put("paso3_procesamiento", "❌ Fallido");
                resultado.put("error", procesamientoResponse.getMensaje());
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(resultado);
            }

            resultado.put("paso3_procesamiento", "✅ Completado");
            resultado.put("registrosInsertados", procesamientoResponse.getRegistrosInsertados());
            resultado.put("duracionSegundos", procesamientoResponse.getDuracionSegundos());
            resultado.put("periodosCargados", procesamientoResponse.getPeriodosCargados());

            resultado.put("success", true);
            resultado.put("mensaje", "Carga completa exitosa");

            log.info("✅ Carga completa exitosa: {} registros en {} segundos",
                    procesamientoResponse.getRegistrosInsertados(),
                    procesamientoResponse.getDuracionSegundos());

            return ResponseEntity.ok(resultado);

        } catch (Exception e) {
            log.error("❌ Error en carga completa: {}", e.getMessage(), e);
            resultado.put("success", false);
            resultado.put("error", "Error inesperado: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(resultado);
        }
    }

    /**
     * GET /api/admin/cargas
     * Listar historial de cargas con paginación
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> listarCargas(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamaño) {

        log.info("📋 GET /api/admin/cargas - Página: {}, Tamaño: {}", pagina, tamaño);

        try {
            Page<CargaExcel> cargas = cargaExcelService.obtenerHistorialCargas(pagina, tamaño);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("cargas", cargas.getContent());
            response.put("paginaActual", cargas.getNumber());
            response.put("totalPaginas", cargas.getTotalPages());
            response.put("totalElementos", cargas.getTotalElements());
            response.put("tamanoPagina", cargas.getSize());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error listando cargas: {}", e.getMessage(), e);
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * GET /api/admin/cargas/{codigoCarga}
     * Obtener detalle de una carga específica
     */
    @GetMapping("/{codigoCarga}")
    public ResponseEntity<Map<String, Object>> obtenerDetalleCarga(
            @PathVariable String codigoCarga) {

        log.info("🔍 GET /api/admin/cargas/{}", codigoCarga);

        try {
            CargaExcel carga = cargaExcelService.obtenerDetalleCarga(codigoCarga);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("carga", carga);

            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            log.error("❌ Carga no encontrada: {}", codigoCarga);
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", "Carga no encontrada: " + codigoCarga);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);

        } catch (Exception e) {
            log.error("❌ Error obteniendo detalle: {}", e.getMessage(), e);
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * GET /api/admin/cargas/estadisticas
     * Obtener estadísticas generales de cargas
     */
    @GetMapping("/estadisticas")
    public ResponseEntity<Map<String, Object>> obtenerEstadisticas() {
        log.info("📊 GET /api/admin/cargas/estadisticas");

        try {
            Map<String, Object> stats = cargaExcelService.obtenerEstadisticasCargas();
            stats.put("success", true);

            return ResponseEntity.ok(stats);

        } catch (Exception e) {
            log.error("❌ Error obteniendo estadísticas: {}", e.getMessage(), e);
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * GET /api/admin/cargas/health
     * Health check del módulo de administración
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("modulo", "Administración - Carga Excel");
        health.put("timestamp", System.currentTimeMillis());
        health.put("version", "1.0.0 - Fase 1 MVP");

        return ResponseEntity.ok(health);
    }
}