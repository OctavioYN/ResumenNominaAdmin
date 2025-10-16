package com.resumen.nomina.admin.infrastructure.repository;


import com.resumen.nomina.admin.domain.model.DatosInteligencia;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio para la gestión de DatosInteligencia
 */
@Repository
public interface DatosInteligenciaRepository extends MongoRepository<DatosInteligencia, String> {

    /**
     * Busca registros por período
     */
    List<DatosInteligencia> findByPkiPeriodo(String periodo);

    /**
     * Cuenta registros por período
     */
    long countByPkiPeriodo(String periodo);

    /**
     * Elimina registros por período
     */
    void deleteByPkiPeriodo(String periodo);

    /**
     * Busca registros por período y negocio
     */
    List<DatosInteligencia> findByPkiPeriodoAndPkiGrupoNegocio(String periodo, Integer negocio);

    /**
     * Busca registros por período y puesto
     */
    List<DatosInteligencia> findByPkiPeriodoAndPkiPuesto(String periodo, Integer puesto);

    /**
     * Verifica si existe al menos un registro para un período
     */
    boolean existsByPkiPeriodo(String periodo);

    /**
     * Obtiene períodos únicos disponibles
     */
    @Query(value = "{}", fields = "{'PkiPeriodo': 1}")
    List<String> findDistinctPeriodos();

    /**
     * Obtiene puestos únicos de un período
     */
    @Query("{'PkiPeriodo': ?0}")
    List<Integer> findDistinctPuestosByPeriodo(String periodo);

    /**
     * Obtiene negocios únicos de un período
     */
    @Query("{'PkiPeriodo': ?0}")
    List<Integer> findDistinctNegociosByPeriodo(String periodo);

    /**
     * Busca registros con errores potenciales (valores nulos)
     */
    @Query("{'PkiPeriodo': ?0, 'FnValor': null}")
    List<DatosInteligencia> findRegistrosConValorNulo(String periodo);

    /**
     * Busca registros por rango de períodos
     */
    @Query("{'PkiPeriodo': {$gte: ?0, $lte: ?1}}")
    List<DatosInteligencia> findByPeriodoRange(String periodoInicio, String periodoFin);
}