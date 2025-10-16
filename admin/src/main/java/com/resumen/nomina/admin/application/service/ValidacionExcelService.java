package com.resumen.nomina.admin.application.service;


import com.resumen.nomina.admin.domain.model.DatosInteligencia;
import com.resumen.nomina.admin.domain.model.ResultadoValidacion;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Servicio para validar datos de archivos Excel
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ValidacionExcelService {

    // Patrón para validar formato de período (YYYYWW)
    private static final Pattern PATRON_PERIODO = Pattern.compile("^\\d{6}$");

    // Campos requeridos en DatosInteligencia
    private static final Set<String> CAMPOS_REQUERIDOS = Set.of(
            "PkiPeriodo", "PkiPuesto", "PkiGrupoNegocio",
            "PkiConceptoDetalle", "FnValor"
    );

    /**
     * Valida una lista completa de DatosInteligencia
     */
    public ResultadoValidacion validarDatos(List<DatosInteligencia> datos) {
        log.info("Iniciando validación de {} registros", datos.size());

        ResultadoValidacion resultado = ResultadoValidacion.builder()
                .totalRegistrosValidados(datos.size())
                .estructuraValida(true)
                .build();

        int fila = 1; // La fila 1 del Excel son encabezados, empezamos en 2
        for (DatosInteligencia dato : datos) {
            fila++;
            validarRegistro(dato, fila, resultado);
        }

        // Calcular registros válidos
        resultado.setRegistrosValidos(
                resultado.getTotalRegistrosValidados() - resultado.getRegistrosConErrores()
        );

        resultado.setDatosValidos(resultado.getRegistrosConErrores() == 0);

        log.info("Validación completada: {} válidos, {} con errores, {} advertencias",
                resultado.getRegistrosValidos(),
                resultado.getRegistrosConErrores(),
                resultado.getRegistrosConAdvertencias());

        return resultado;
    }

    /**
     * Valida un registro individual
     */
    private void validarRegistro(DatosInteligencia dato, int fila, ResultadoValidacion resultado) {
        boolean tieneErrores = false;

        // Validar campos requeridos
        if (dato.getPkiPeriodo() == null || dato.getPkiPeriodo().isEmpty()) {
            resultado.agregarErrorDatos(fila, "PkiPeriodo", "El período es requerido");
            tieneErrores = true;
        } else if (!PATRON_PERIODO.matcher(dato.getPkiPeriodo()).matches()) {
            resultado.agregarErrorDatos(fila, "PkiPeriodo",
                    "Formato de período inválido (debe ser YYYYWW): " + dato.getPkiPeriodo());
            tieneErrores = true;
        }

        if (dato.getPkiPuesto() == null || dato.getPkiPuesto() == 0) {
            resultado.agregarErrorDatos(fila, "PkiPuesto", "El puesto es requerido");
            tieneErrores = true;
        }

        if (dato.getPkiGrupoNegocio() == null || dato.getPkiGrupoNegocio() == 0) {
            resultado.agregarErrorDatos(fila, "PkiGrupoNegocio", "El grupo de negocio es requerido");
            tieneErrores = true;
        }

        if (dato.getPkiConceptoDetalle() == null || dato.getPkiConceptoDetalle() == 0) {
            resultado.agregarErrorDatos(fila, "PkiConceptoDetalle", "El concepto detalle es requerido");
            tieneErrores = true;
        }

        if (dato.getFnValor() == null) {
            resultado.agregarErrorDatos(fila, "FnValor", "El valor es requerido");
            tieneErrores = true;
        }

        // Validaciones de rango
        if (dato.getFnValor() != null && dato.getFnValor() < 0) {
            resultado.agregarAdvertencia(
                    "Fila " + fila + ": Valor negativo detectado (" + dato.getFnValor() + ")");
            resultado.setRegistrosConAdvertencias(resultado.getRegistrosConAdvertencias() + 1);
        }

        // Validar que los campos de texto no estén vacíos
        if (dato.getFcDetalle5() == null || dato.getFcDetalle5().trim().isEmpty()) {
            resultado.agregarAdvertencia(
                    "Fila " + fila + ": FcDetalle5 (Puesto) está vacío");
            resultado.setRegistrosConAdvertencias(resultado.getRegistrosConAdvertencias() + 1);
        }

        if (dato.getFcDetalle6() == null || dato.getFcDetalle6().trim().isEmpty()) {
            resultado.agregarAdvertencia(
                    "Fila " + fila + ": FcDetalle6 (Indicador) está vacío");
            resultado.setRegistrosConAdvertencias(resultado.getRegistrosConAdvertencias() + 1);
        }

        // Validar rangos lógicos
        if (dato.getPkiPuesto() != null && (dato.getPkiPuesto() < 1000 || dato.getPkiPuesto() > 9999)) {
            resultado.agregarAdvertencia(
                    "Fila " + fila + ": PkiPuesto fuera del rango esperado (1000-9999): " + dato.getPkiPuesto());
            resultado.setRegistrosConAdvertencias(resultado.getRegistrosConAdvertencias() + 1);
        }

        if (dato.getPkiGrupoNegocio() != null && (dato.getPkiGrupoNegocio() < 1 || dato.getPkiGrupoNegocio() > 10)) {
            resultado.agregarAdvertencia(
                    "Fila " + fila + ": PkiGrupoNegocio fuera del rango esperado (1-10): " + dato.getPkiGrupoNegocio());
            resultado.setRegistrosConAdvertencias(resultado.getRegistrosConAdvertencias() + 1);
        }
    }

    /**
     * Valida que no existan duplicados en la lista
     */
    public void validarDuplicados(List<DatosInteligencia> datos, ResultadoValidacion resultado) {
        log.info("Validando duplicados en {} registros", datos.size());

        Map<String, Integer> registrosVistos = new HashMap<>();
        int fila = 1;

        for (DatosInteligencia dato : datos) {
            fila++;
            String clave = generarClaveDuplicado(dato);

            if (registrosVistos.containsKey(clave)) {
                resultado.agregarAdvertencia(
                        "Fila " + fila + ": Registro duplicado (ya existe en fila " +
                                registrosVistos.get(clave) + ")");
                resultado.setRegistrosConAdvertencias(resultado.getRegistrosConAdvertencias() + 1);
            } else {
                registrosVistos.put(clave, fila);
            }
        }

        log.info("Validación de duplicados completada");
    }

    /**
     * Genera una clave única para detectar duplicados
     */
    private String generarClaveDuplicado(DatosInteligencia dato) {
        return String.format("%s_%d_%d_%d",
                dato.getPkiPeriodo(),
                dato.getPkiPuesto(),
                dato.getPkiGrupoNegocio(),
                dato.getPkiConceptoDetalle());
    }

    /**
     * Valida la estructura de columnas del Excel
     */
    public ResultadoValidacion validarEstructura(List<String> columnasDetectadas) {
        log.info("Validando estructura de Excel con {} columnas", columnasDetectadas.size());

        ResultadoValidacion resultado = ResultadoValidacion.builder()
                .columnasDetectadas(columnasDetectadas)
                .build();

        // Columnas esperadas (en orden)
        List<String> columnasEsperadas = Arrays.asList(
                "PkiPuesto", "PkiSucursal", "PkiEmpleado", "PkiCDGenerico",
                "PkiPais", "PkiPeriodo", "PkiGrupoNegocio", "PkiCanal",
                "PkiConceptoDetalle", "FnValor", "FnDetalle1", "FnDetalle2",
                "PkcDetalle3", "FcDetalle4", "FcDetalle5", "FcDetalle6", "FnDetalle7"
        );

        // Validar que tenga al menos el número mínimo de columnas
        if (columnasDetectadas.size() < 17) {
            resultado.setEstructuraValida(false);
            resultado.getErroresEstructura().add(
                    "El archivo debe tener al menos 17 columnas (tiene " + columnasDetectadas.size() + ")");
        } else {
            resultado.setEstructuraValida(true);
        }

        // Detectar columnas faltantes (básicas)
        for (int i = 0; i < Math.min(columnasEsperadas.size(), columnasDetectadas.size()); i++) {
            String esperada = columnasEsperadas.get(i);
            String detectada = columnasDetectadas.get(i);

            // Si las columnas no coinciden, es una advertencia
            if (!esperada.equalsIgnoreCase(detectada)) {
                resultado.agregarAdvertencia(
                        "Columna " + (i + 1) + ": Se esperaba '" + esperada +
                                "' pero se encontró '" + detectada + "'");
            }
        }

        log.info("Validación de estructura: {}",
                resultado.getEstructuraValida() ? "EXITOSA" : "FALLIDA");

        return resultado;
    }

    /**
     * Analiza los períodos presentes en los datos
     */
    public Set<String> analizarPeriodos(List<DatosInteligencia> datos) {
        Set<String> periodos = new HashSet<>();

        for (DatosInteligencia dato : datos) {
            if (dato.getPkiPeriodo() != null && !dato.getPkiPeriodo().isEmpty()) {
                periodos.add(dato.getPkiPeriodo());
            }
        }

        log.info("Períodos detectados: {}", periodos);
        return periodos;
    }

    /**
     * Valida que un período tenga el formato correcto
     */
    public boolean validarFormatoPeriodo(String periodo) {
        if (periodo == null || periodo.isEmpty()) {
            return false;
        }

        if (!PATRON_PERIODO.matcher(periodo).matches()) {
            return false;
        }

        try {
            int anio = Integer.parseInt(periodo.substring(0, 4));
            int semana = Integer.parseInt(periodo.substring(4, 6));

            return anio >= 2020 && anio <= 2030 && semana >= 1 && semana <= 53;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Genera un resumen de validación para mostrar al usuario
     */
    public String generarResumenValidacion(ResultadoValidacion validacion) {
        StringBuilder resumen = new StringBuilder();

        resumen.append("=== RESUMEN DE VALIDACIÓN ===\n");
        resumen.append("Total de registros: ").append(validacion.getTotalRegistrosValidados()).append("\n");
        resumen.append("Registros válidos: ").append(validacion.getRegistrosValidos()).append("\n");
        resumen.append("Registros con errores: ").append(validacion.getRegistrosConErrores()).append("\n");
        resumen.append("Registros con advertencias: ").append(validacion.getRegistrosConAdvertencias()).append("\n");

        if (validacion.esExitosa()) {
            resumen.append("\n✅ VALIDACIÓN EXITOSA - El archivo puede ser procesado\n");
        } else {
            resumen.append("\n❌ VALIDACIÓN FALLIDA - Corrija los errores antes de procesar\n");
        }

        return resumen.toString();
    }
}