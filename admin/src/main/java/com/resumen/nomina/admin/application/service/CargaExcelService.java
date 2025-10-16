package com.resumen.nomina.admin.application.service;


import com.resumen.nomina.admin.infrastructure.repository.CargaExcelRepository;
import com.resumen.nomina.admin.infrastructure.repository.DatosInteligenciaRepository;
import com.resumen.nomina.admin.domain.model.*;
import com.resumen.nomina.admin.domain.model.dto.CargaExcelResponse;
import com.resumen.nomina.admin.domain.model.dto.PreviewExcelDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
        import java.util.stream.Collectors;

/**
 * Servicio principal para la gestión de cargas de archivos Excel
 * Orquesta todo el proceso: upload, validación y procesamiento
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CargaExcelService {

    private final CargaExcelRepository cargaExcelRepository;
    private final DatosInteligenciaRepository datosInteligenciaRepository;
    private final ProcesadorExcelService procesadorExcelService;
    private final ValidacionExcelService validacionExcelService;

    // Configuración
    private static final long TAMAÑO_MAXIMO_ARCHIVO = 52428800L; // 50 MB
    private static final List<String> EXTENSIONES_PERMITIDAS = List.of(".xlsx", ".xls");

    /**
     * Paso 1: Subir archivo y crear registro de carga
     */
    @Transactional
    public CargaExcelResponse subirArchivo(MultipartFile file, String usuario) {
        log.info("📤 Iniciando carga de archivo: {} por usuario: {}", file.getOriginalFilename(), usuario);

        try {
            // Validaciones iniciales
            validarArchivo(file);

            // Calcular hash MD5
            String hashMD5 = calcularHashMD5(file);
            /*if (cargaExcelRepository.existsByHashMD5(hashMD5)) {
                log.warn("⚠️ Archivo duplicado detectado (MD5: {})", hashMD5);
                return CargaExcelResponse.error("Este archivo ya fue cargado anteriormente");
            }*/

            // Generar código único de carga
            String codigoCarga = generarCodigoCarga();

            // Obtener metadata del archivo
            Map<String, Object> metadata = procesadorExcelService.obtenerMetadataArchivo(file);

            // Crear registro de carga
            CargaExcel carga = CargaExcel.builder()
                    .codigoCarga(codigoCarga)
                    .nombreArchivo(codigoCarga + "_" + file.getOriginalFilename())
                    .nombreArchivoOriginal(file.getOriginalFilename())
                    .tamañoBytes(file.getSize())
                    .hashMD5(hashMD5)
                    .totalFilas((Integer) metadata.get("totalFilas"))
                    .totalHojas((Integer) metadata.get("totalHojas"))
                    .nombresHojas(List.of((String) metadata.get("nombrePrimeraHoja")))
                    .periodosCargados((List<String>) metadata.get("periodosDetectados"))
                    .fechaCarga(LocalDateTime.now())
                    .usuarioCarga(usuario)
                    .estado(EstadoCarga.PENDIENTE)
                    .build();

            carga.agregarLog("INFO", "Archivo recibido y guardado exitosamente");

            cargaExcelRepository.save(carga);

            log.info("✅ Archivo subido exitosamente: {}", codigoCarga);

            // Preparar respuesta
            CargaExcelResponse response = CargaExcelResponse.exitoso(codigoCarga,
                    "Archivo subido exitosamente");
            response.setNombreArchivo(file.getOriginalFilename());
            response.setEstado(EstadoCarga.PENDIENTE);
            response.setTamañoBytes(file.getSize());
            response.setTamañoLegible(CargaExcelResponse.formatearTamaño(file.getSize()));
            response.setTotalFilas((Integer) metadata.get("totalFilas"));
            response.setTotalHojas((Integer) metadata.get("totalHojas"));
            response.setPeriodosCargados((List<String>) metadata.get("periodosDetectados"));

            return response;

        } catch (Exception e) {
            log.error("❌ Error subiendo archivo: {}", e.getMessage(), e);
            return CargaExcelResponse.error("Error subiendo archivo: " + e.getMessage());
        }
    }

    /**
     * Paso 2: Validar archivo Excel y preview de datos
     */
    @Transactional
    public CargaExcelResponse validarArchivo(String codigoCarga, MultipartFile file) {
        log.info("🔍 Validando archivo: {}", codigoCarga);

        try {
            CargaExcel carga = obtenerCargaPorCodigo(codigoCarga);
            carga.cambiarEstado(EstadoCarga.VALIDANDO, "Iniciando validación del archivo");

            // Leer datos completos del Excel
            List<DatosInteligencia> datos = procesadorExcelService.leerArchivoCompleto(file);

            if (datos.isEmpty()) {
                throw new RuntimeException("El archivo no contiene datos válidos");
            }

            // Validar datos
            ResultadoValidacion validacion = validacionExcelService.validarDatos(datos);

            // Validar duplicados
            validacionExcelService.validarDuplicados(datos, validacion);

            // Analizar períodos
            Set<String> periodos = validacionExcelService.analizarPeriodos(datos);
            carga.setPeriodosCargados(new ArrayList<>(periodos));

            // Guardar resultado de validación
            carga.setValidacion(validacion);

            // Cambiar estado según resultado
            if (validacion.esExitosa()) {
                carga.cambiarEstado(EstadoCarga.VALIDACION_EXITOSA,
                        "Validación completada exitosamente");
            } else {
                carga.cambiarEstado(EstadoCarga.VALIDACION_FALLIDA,
                        "Validación completada con errores");
            }

            cargaExcelRepository.save(carga);

            // Preparar respuesta con preview
            PreviewExcelDTO preview = procesadorExcelService.leerPreviewExcel(file, 10);

            CargaExcelResponse response = CargaExcelResponse.exitoso(codigoCarga,
                    "Validación completada");
            response.setEstado(carga.getEstado());
            response.setValidacionExitosa(validacion.esExitosa());
            response.setRegistrosValidos(validacion.getRegistrosValidos());
            response.setRegistrosConErrores(validacion.getRegistrosConErrores());
            response.setRegistrosConAdvertencias(validacion.getRegistrosConAdvertencias());
            response.setAdvertencias(validacion.getAdvertencias());
            response.setPreviewDatos(preview.getDatos());
            response.setPeriodosCargados(new ArrayList<>(periodos));

            log.info("✅ Validación completada: {} válidos, {} errores",
                    validacion.getRegistrosValidos(), validacion.getRegistrosConErrores());

            return response;

        } catch (Exception e) {
            log.error("❌ Error validando archivo: {}", e.getMessage(), e);

            CargaExcel carga = obtenerCargaPorCodigo(codigoCarga);
            carga.cambiarEstado(EstadoCarga.ERROR, "Error en validación: " + e.getMessage());
            cargaExcelRepository.save(carga);

            return CargaExcelResponse.error("Error validando archivo: " + e.getMessage());
        }
    }

    /**
     * Paso 3: Procesar archivo y cargar datos en DatosInteligencia
     */
    @Transactional
    public CargaExcelResponse procesarCarga(String codigoCarga, MultipartFile file,
                                            Map<String, Object> opciones) {
        log.info("⚙️ Procesando carga: {}", codigoCarga);

        CargaExcel carga = obtenerCargaPorCodigo(codigoCarga);

        // Validar que el estado permita procesamiento
        if (!carga.getEstado().permiteProcesamient()) {
            return CargaExcelResponse.error(
                    "La carga no puede ser procesada en estado: " + carga.getEstado());
        }

        try {
            carga.cambiarEstado(EstadoCarga.PROCESANDO, "Iniciando procesamiento de datos");
            carga.setFechaInicioProceso(LocalDateTime.now());

            // Aplicar opciones de procesamiento
            aplicarOpciones(carga, opciones);

            // Leer datos del Excel
            List<DatosInteligencia> datos = procesadorExcelService.leerArchivoCompleto(file);
            log.info("📊 Total de registros leídos: {}", datos.size());

            // Si se debe reemplazar datos existentes, eliminar períodos previos
            if (carga.getOpciones().getReemplazarDatosExistentes()) {
                eliminarDatosPeriodos(carga.getPeriodosCargados());
            }

            // Insertar datos en lotes
            int registrosInsertados = insertarDatosEnLotes(datos, carga);

            // Actualizar resultados
            carga.getResultado().setRegistrosInsertados(registrosInsertados);
            carga.setFechaFinProceso(LocalDateTime.now());
            carga.getResultado().setTiempoProcesamientoSegundos(carga.getDuracionSegundos());

            carga.cambiarEstado(EstadoCarga.COMPLETADO,
                    "Procesamiento completado exitosamente");

            cargaExcelRepository.save(carga);

            log.info("✅ Carga completada exitosamente: {} registros insertados en {} segundos",
                    registrosInsertados, carga.getDuracionSegundos());

            // Preparar respuesta
            CargaExcelResponse response = CargaExcelResponse.exitoso(codigoCarga,
                    "Carga procesada exitosamente");
            response.setEstado(carga.getEstado());
            response.setRegistrosInsertados(registrosInsertados);
            response.setFechaInicioProceso(carga.getFechaInicioProceso());
            response.setFechaFinProceso(carga.getFechaFinProceso());
            response.setDuracionSegundos(carga.getDuracionSegundos());
            response.setPeriodosCargados(carga.getPeriodosCargados());

            return response;

        } catch (Exception e) {
            log.error("❌ Error procesando carga: {}", e.getMessage(), e);

            carga.cambiarEstado(EstadoCarga.ERROR, "Error en procesamiento: " + e.getMessage());
            carga.setFechaFinProceso(LocalDateTime.now());
            carga.agregarError(0, "PROCESAMIENTO", e.getMessage());
            cargaExcelRepository.save(carga);

            return CargaExcelResponse.error("Error procesando carga: " + e.getMessage());
        }
    }

    /**
     * Obtiene el historial de cargas con paginación
     */
    public Page<CargaExcel> obtenerHistorialCargas(int pagina, int tamañoPagina) {
        Pageable pageable = PageRequest.of(pagina, tamañoPagina);
        return cargaExcelRepository.findAllByOrderByFechaCargaDesc(pageable);
    }

    /**
     * Obtiene detalle de una carga específica
     */
    public CargaExcel obtenerDetalleCarga(String codigoCarga) {
        return obtenerCargaPorCodigo(codigoCarga);
    }

    /**
     * Obtiene estadísticas de cargas
     */
    public Map<String, Object> obtenerEstadisticasCargas() {
        Map<String, Object> stats = new HashMap<>();

        stats.put("totalCargas", cargaExcelRepository.count());
        stats.put("cargasCompletadas", cargaExcelRepository.countByEstado(EstadoCarga.COMPLETADO));
        stats.put("cargasConErrores", cargaExcelRepository.countByEstado(EstadoCarga.ERROR));
        stats.put("cargasPendientes", cargaExcelRepository.countByEstado(EstadoCarga.PENDIENTE));

        List<CargaExcel> ultimasCargas = cargaExcelRepository.findTop10ByOrderByFechaCargaDesc();
        stats.put("ultimasCargas", ultimasCargas);

        return stats;
    }

    // ========== MÉTODOS PRIVADOS ==========

    /**
     * Valida el archivo antes de procesarlo
     */
    private void validarArchivo(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("El archivo está vacío");
        }

        // Validar extensión
        String nombreArchivo = file.getOriginalFilename();
        if (nombreArchivo == null ||
                !EXTENSIONES_PERMITIDAS.stream().anyMatch(nombreArchivo::endsWith)) {
            throw new IllegalArgumentException(
                    "Formato de archivo no permitido. Use: " + EXTENSIONES_PERMITIDAS);
        }

        // Validar tamaño
        if (file.getSize() > TAMAÑO_MAXIMO_ARCHIVO) {
            throw new IllegalArgumentException(
                    "El archivo excede el tamaño máximo permitido (50 MB)");
        }
    }

    /**
     * Calcula el hash MD5 del archivo
     */
    private String calcularHashMD5(MultipartFile file) throws IOException {
        return DigestUtils.md5Hex(file.getInputStream());
    }

    /**
     * Genera un código único para la carga
     */
    private String generarCodigoCarga() {
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int random = (int) (Math.random() * 1000);
        return String.format("CARGA-%s-%03d", fecha, random);
    }

    /**
     * Obtiene una carga por código o lanza excepción
     */
    private CargaExcel obtenerCargaPorCodigo(String codigoCarga) {
        return cargaExcelRepository.findByCodigoCarga(codigoCarga)
                .orElseThrow(() -> new RuntimeException("Carga no encontrada: " + codigoCarga));
    }

    /**
     * Aplica opciones de procesamiento a la carga
     */
    private void aplicarOpciones(CargaExcel carga, Map<String, Object> opciones) {
        if (opciones == null || opciones.isEmpty()) return;

        CargaExcel.OpcionesCargaDTO opcionesDTO = carga.getOpciones();

        if (opciones.containsKey("reemplazarDatosExistentes")) {
            opcionesDTO.setReemplazarDatosExistentes((Boolean) opciones.get("reemplazarDatosExistentes"));
        }
        if (opciones.containsKey("crearBackup")) {
            opcionesDTO.setCrearBackup((Boolean) opciones.get("crearBackup"));
        }
        if (opciones.containsKey("recalcularIndicadores")) {
            opcionesDTO.setRecalcularIndicadores((Boolean) opciones.get("recalcularIndicadores"));
        }
        if (opciones.containsKey("sincronizarCompensaciones")) {
            opcionesDTO.setSincronizarCompensaciones((Boolean) opciones.get("sincronizarCompensaciones"));
        }

        carga.agregarLog("INFO", "Opciones aplicadas: " + opciones);
    }

    /**
     * Elimina datos de períodos específicos
     */
    @Transactional
    private void eliminarDatosPeriodos(List<String> periodos) {
        log.info("🗑️ Eliminando datos de períodos: {}", periodos);

        for (String periodo : periodos) {
            long registrosEliminados = datosInteligenciaRepository.countByPkiPeriodo(periodo);
            datosInteligenciaRepository.deleteByPkiPeriodo(periodo);
            log.info("   Eliminados {} registros del período {}", registrosEliminados, periodo);
        }
    }

    /**
     * Inserta datos en lotes para mejor rendimiento
     */
    private int insertarDatosEnLotes(List<DatosInteligencia> datos, CargaExcel carga) {
        int TAMAÑO_LOTE = 1000;
        int registrosInsertados = 0;
        int totalRegistros = datos.size();

        log.info("📥 Insertando {} registros en lotes de {}", totalRegistros, TAMAÑO_LOTE);

        for (int i = 0; i < totalRegistros; i += TAMAÑO_LOTE) {
            int fin = Math.min(i + TAMAÑO_LOTE, totalRegistros);
            List<DatosInteligencia> lote = datos.subList(i, fin);

            try {
                datosInteligenciaRepository.saveAll(lote);
                registrosInsertados += lote.size();

                // Actualizar progreso
                int porcentaje = (registrosInsertados * 100) / totalRegistros;
                carga.getProgreso().setPorcentaje(porcentaje);
                carga.getProgreso().setRegistrosProcesados(registrosInsertados);
                carga.getProgreso().setRegistrosTotales(totalRegistros);
                carga.getProgreso().setEtapaActual("Insertando registros...");

                if (i % (TAMAÑO_LOTE * 5) == 0) {
                    cargaExcelRepository.save(carga); // Guardar progreso cada 5 lotes
                    log.info("   Progreso: {}% ({}/{})", porcentaje, registrosInsertados, totalRegistros);
                }

            } catch (Exception e) {
                log.error("Error insertando lote {}-{}: {}", i, fin, e.getMessage());
                carga.agregarError(i, "LOTE", "Error insertando lote: " + e.getMessage());
            }
        }

        log.info("✅ Inserción completada: {} registros", registrosInsertados);
        return registrosInsertados;
    }
}