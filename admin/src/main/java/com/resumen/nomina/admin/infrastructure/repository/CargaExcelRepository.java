package com.resumen.nomina.admin.infrastructure.repository;


import com.resumen.nomina.admin.domain.model.CargaExcel;
import com.resumen.nomina.admin.domain.model.EstadoCarga;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio para la gestión de cargas de Excel
 */
@Repository
public interface CargaExcelRepository extends MongoRepository<CargaExcel, String> {

    /**
     * Busca una carga por su código único
     */
    Optional<CargaExcel> findByCodigoCarga(String codigoCarga);

    /**
     * Verifica si existe una carga con el mismo hash MD5
     */
    boolean existsByHashMD5(String hashMD5);

    /**
     * Busca cargas por estado
     */
    List<CargaExcel> findByEstado(EstadoCarga estado);

    /**
     * Busca cargas por usuario
     */
    List<CargaExcel> findByUsuarioCargaOrderByFechaCargaDesc(String usuarioCarga);

    /**
     * Busca cargas por período
     */
    @Query("{'periodosCargados': {$in: [?0]}}")
    List<CargaExcel> findByPeriodo(String periodo);

    /**
     * Busca cargas por rango de fechas
     */
    List<CargaExcel> findByFechaCargaBetweenOrderByFechaCargaDesc(
            LocalDateTime inicio, LocalDateTime fin);

    /**
     * Busca las últimas N cargas
     */
    List<CargaExcel> findTop10ByOrderByFechaCargaDesc();

    /**
     * Busca cargas con paginación
     */
    Page<CargaExcel> findAllByOrderByFechaCargaDesc(Pageable pageable);

    /**
     * Busca cargas por estado con paginación
     */
    Page<CargaExcel> findByEstadoOrderByFechaCargaDesc(EstadoCarga estado, Pageable pageable);

    /**
     * Cuenta cargas por estado
     */
    long countByEstado(EstadoCarga estado);

    /**
     * Obtiene el último código de carga para generar el siguiente
     */
    @Query(value = "{}", sort = "{'codigoCarga': -1}")
    Optional<CargaExcel> findTopByOrderByCodigoCargaDesc();

    /**
     * Busca cargas por nombre de archivo
     */
    @Query("{'nombreArchivoOriginal': {$regex: ?0, $options: 'i'}}")
    List<CargaExcel> findByNombreArchivoContaining(String nombreArchivo);

    /**
     * Elimina cargas antiguas
     */
    void deleteByFechaCargaBefore(LocalDateTime fecha);

    /**
     * Busca cargas completadas por período
     */
    @Query("{'estado': 'COMPLETADO', 'periodosCargados': {$in: [?0]}}")
    List<CargaExcel> findCargasCompletadasPorPeriodo(String periodo);
}