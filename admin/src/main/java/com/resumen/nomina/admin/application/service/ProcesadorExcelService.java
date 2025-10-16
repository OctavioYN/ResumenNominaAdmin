package com.resumen.nomina.admin.application.service;


import com.resumen.nomina.admin.domain.model.DatosInteligencia;
import com.resumen.nomina.admin.domain.model.dto.PreviewExcelDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

/**
 * Servicio para procesamiento de archivos Excel con Apache POI
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProcesadorExcelService {

    // Mapeo de columnas Excel a campos de DatosInteligencia
    private static final Map<Integer, String> MAPEO_COLUMNAS = Map.ofEntries(
            Map.entry(0, "PkiPuesto"),
            Map.entry(1, "PkiSucursal"),
            Map.entry(2, "PkiEmpleado"),
            Map.entry(3, "PkiCDGenerico"),
            Map.entry(4, "PkiPais"),
            Map.entry(5, "PkiPeriodo"),
            Map.entry(6, "PkiGrupoNegocio"),
            Map.entry(7, "PkiCanal"),
            Map.entry(8, "PkiConceptoDetalle"),
            Map.entry(9, "FnValor"),
            Map.entry(10, "FnDetalle1"),
            Map.entry(11, "FnDetalle2"),
            Map.entry(12, "PkcDetalle3"),
            Map.entry(13, "FcDetalle4"),
            Map.entry(14, "FcDetalle5"),
            Map.entry(15, "FcDetalle6"),
            Map.entry(16, "FnDetalle7")
    );

    /**
     * Lee un archivo Excel y devuelve preview de datos
     */
    public PreviewExcelDTO leerPreviewExcel(MultipartFile file, int numeroFilas) throws IOException {
        log.info("Leyendo preview de archivo: {}", file.getOriginalFilename());

        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(inputStream)) {

            Sheet sheet = workbook.getSheetAt(0); // Primera hoja
            int totalFilas = sheet.getPhysicalNumberOfRows();

            List<String> columnas = obtenerNombresColumnas(sheet);
            List<Map<String, Object>> datos = leerFilas(sheet, numeroFilas);

            return PreviewExcelDTO.builder()
                    .nombreHoja(sheet.getSheetName())
                    .columnas(columnas)
                    .totalFilas(totalFilas - 1) // Excluir encabezados
                    .filasPreview(datos.size())
                    .datos(datos)
                    .build();
        }
    }

    /**
     * Lee completamente un archivo Excel y convierte a lista de DatosInteligencia
     */
    public List<DatosInteligencia> leerArchivoCompleto(MultipartFile file) throws IOException {
        log.info("Leyendo archivo completo: {}", file.getOriginalFilename());

        List<DatosInteligencia> listaDatos = new ArrayList<>();

        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(inputStream)) {

            Sheet sheet = workbook.getSheetAt(0);
            int totalFilas = sheet.getPhysicalNumberOfRows();

            // Saltar la primera fila (encabezados)
            for (int i = 1; i < totalFilas; i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                try {
                    DatosInteligencia dato = convertirFilaADato(row, i);
                    if (dato != null && dato.esValido()) {
                        dato.limpiarEspacios();
                        listaDatos.add(dato);
                    }
                } catch (Exception e) {
                    log.warn("Error procesando fila {}: {}", i, e.getMessage());
                }
            }
        }

        log.info("Total de registros leídos: {}", listaDatos.size());
        return listaDatos;
    }

    /**
     * Obtiene información básica del archivo sin procesarlo completamente
     */
    public Map<String, Object> obtenerMetadataArchivo(MultipartFile file) throws IOException {
        Map<String, Object> metadata = new HashMap<>();

        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(inputStream)) {

            Sheet sheet = workbook.getSheetAt(0);

            metadata.put("totalHojas", workbook.getNumberOfSheets());
            metadata.put("nombrePrimeraHoja", sheet.getSheetName());
            metadata.put("totalFilas", sheet.getPhysicalNumberOfRows() - 1); // Sin encabezados
            metadata.put("totalColumnas", sheet.getRow(0).getPhysicalNumberOfCells());
            metadata.put("columnas", obtenerNombresColumnas(sheet));

            // Detectar períodos únicos
            Set<String> periodos = new HashSet<>();
            for (int i = 1; i < Math.min(sheet.getPhysicalNumberOfRows(), 100); i++) {
                Row row = sheet.getRow(i);
                if (row != null) {
                    Cell cell = row.getCell(5); // Columna PkiPeriodo
                    if (cell != null) {
                        String periodo = obtenerValorCelda(cell).toString();
                        if (!periodo.isEmpty()) periodos.add(periodo);
                    }
                }
            }
            metadata.put("periodosDetectados", new ArrayList<>(periodos));
        }

        return metadata;
    }

    // ========== MÉTODOS PRIVADOS ==========

    /**
     * Obtiene los nombres de las columnas desde la primera fila
     */
    private List<String> obtenerNombresColumnas(Sheet sheet) {
        List<String> columnas = new ArrayList<>();
        Row headerRow = sheet.getRow(0);

        if (headerRow != null) {
            for (int i = 0; i < headerRow.getPhysicalNumberOfCells(); i++) {
                Cell cell = headerRow.getCell(i);
                String nombre = cell != null ? cell.getStringCellValue() : "Col_" + i;
                columnas.add(nombre);
            }
        }

        return columnas;
    }

    /**
     * Lee N filas del Excel para preview
     */
    private List<Map<String, Object>> leerFilas(Sheet sheet, int numeroFilas) {
        List<Map<String, Object>> datos = new ArrayList<>();
        int filasTotales = sheet.getPhysicalNumberOfRows();
        int filasALeer = Math.min(numeroFilas, filasTotales - 1); // Excluir encabezados

        for (int i = 1; i <= filasALeer; i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            Map<String, Object> fila = new HashMap<>();
            fila.put("fila", i);

            for (int j = 0; j < row.getPhysicalNumberOfCells(); j++) {
                Cell cell = row.getCell(j);
                String nombreCampo = MAPEO_COLUMNAS.getOrDefault(j, "Col_" + j);
                fila.put(nombreCampo, obtenerValorCelda(cell));
            }

            datos.add(fila);
        }

        return datos;
    }

    /**
     * Convierte una fila del Excel en un objeto DatosInteligencia
     */
    private DatosInteligencia convertirFilaADato(Row row, int numeroFila) {
        try {
            return DatosInteligencia.builder()
                    .pkiPuesto(obtenerValorEntero(row.getCell(0)))
                    .pkiSucursal(obtenerValorEntero(row.getCell(1)))
                    .pkiEmpleado(obtenerValorEntero(row.getCell(2)))
                    .pkiCDGenerico(obtenerValorEntero(row.getCell(3)))
                    .pkiPais(obtenerValorEntero(row.getCell(4)))
                    .pkiPeriodo(obtenerValorTexto(row.getCell(5)))
                    .pkiGrupoNegocio(obtenerValorEntero(row.getCell(6)))
                    .pkiCanal(obtenerValorEntero(row.getCell(7)))
                    .pkiConceptoDetalle(obtenerValorEntero(row.getCell(8)))
                    .fnValor(obtenerValorDouble(row.getCell(9)))
                    .fnDetalle1(obtenerValorDouble(row.getCell(10)))
                    .fnDetalle2(obtenerValorDouble(row.getCell(11)))
                    .pkcDetalle3(obtenerValorEntero(row.getCell(12)))
                    .fcDetalle4(obtenerValorTexto(row.getCell(13)))
                    .fcDetalle5(obtenerValorTexto(row.getCell(14)))
                    .fcDetalle6(obtenerValorTexto(row.getCell(15)))
                    .fnDetalle7(obtenerValorDouble(row.getCell(16)))
                    .build();
        } catch (Exception e) {
            log.error("Error convirtiendo fila {}: {}", numeroFila, e.getMessage());
            return null;
        }
    }

    /**
     * Obtiene el valor de una celda como Object
     */
    private Object obtenerValorCelda(Cell cell) {
        if (cell == null) return "";

        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue();
                }
                return cell.getNumericCellValue();
            case BOOLEAN:
                return cell.getBooleanCellValue();
            case FORMULA:
                return cell.getCellFormula();
            default:
                return "";
        }
    }

    /**
     * Obtiene el valor de una celda como Integer
     */
    private Integer obtenerValorEntero(Cell cell) {
        if (cell == null) return 0;

        try {
            if (cell.getCellType() == CellType.NUMERIC) {
                return (int) cell.getNumericCellValue();
            } else if (cell.getCellType() == CellType.STRING) {
                String valor = cell.getStringCellValue().trim();
                return valor.isEmpty() ? 0 : Integer.parseInt(valor);
            }
        } catch (Exception e) {
            log.debug("Error convirtiendo celda a entero: {}", e.getMessage());
        }
        return 0;
    }

    /**
     * Obtiene el valor de una celda como Double
     */
    private Double obtenerValorDouble(Cell cell) {
        if (cell == null) return 0.0;

        try {
            if (cell.getCellType() == CellType.NUMERIC) {
                return cell.getNumericCellValue();
            } else if (cell.getCellType() == CellType.STRING) {
                String valor = cell.getStringCellValue().trim();
                return valor.isEmpty() ? 0.0 : Double.parseDouble(valor);
            }
        } catch (Exception e) {
            log.debug("Error convirtiendo celda a double: {}", e.getMessage());
        }
        return 0.0;
    }

    /**
     * Obtiene el valor de una celda como String
     */
    private String obtenerValorTexto(Cell cell) {
        if (cell == null) return "";

        try {
            if (cell.getCellType() == CellType.STRING) {
                return cell.getStringCellValue();
            } else if (cell.getCellType() == CellType.NUMERIC) {
                return String.valueOf((int) cell.getNumericCellValue());
            }
        } catch (Exception e) {
            log.debug("Error convirtiendo celda a texto: {}", e.getMessage());
        }
        return "";
    }
}