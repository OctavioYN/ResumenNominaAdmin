package com.resumen.nomina.admin.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;

/**
 * Modelo de dominio para la colección DatosInteligencia
 * Representa los datos raw de nómina cargados desde Excel
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "DatosInteligencia")
@CompoundIndexes({
        @CompoundIndex(name = "periodo_idx", def = "{'PkiPeriodo': 1}"),
        @CompoundIndex(name = "puesto_negocio_idx", def = "{'PkiPuesto': 1, 'PkiGrupoNegocio': 1}"),
        @CompoundIndex(name = "periodo_puesto_idx", def = "{'PkiPeriodo': 1, 'PkiPuesto': 1}")
})
public class DatosInteligencia {

    @Id
    private String id;

    // ==================== CLAVES PRIMARIAS ====================

    @Field("PkiPuesto")
    private Integer pkiPuesto;

    @Field("PkiSucursal")
    private Integer pkiSucursal;

    @Field("PkiEmpleado")
    private Integer pkiEmpleado;

    @Field("PkiCDGenerico")
    private Integer pkiCDGenerico;

    @Field("PkiPais")
    private Integer pkiPais;

    @Field("PkiPeriodo")
    private String pkiPeriodo;              // Formato: "YYYYWW" ejemplo: "202540"

    @Field("PkiGrupoNegocio")
    private Integer pkiGrupoNegocio;

    @Field("PkiCanal")
    private Integer pkiCanal;

    @Field("PkiConceptoDetalle")
    private Integer pkiConceptoDetalle;

    // ==================== VALORES NUMÉRICOS ====================

    @Field("FnValor")
    private Double fnValor;                 // Valor principal del indicador

    @Field("FnDetalle1")
    private Double fnDetalle1;

    @Field("FnDetalle2")
    private Double fnDetalle2;

    @Field("PkcDetalle3")
    private Integer pkcDetalle3;

    @Field("FnDetalle7")
    private Double fnDetalle7;

    // ==================== CAMPOS DE TEXTO ====================

    @Field("FcDetalle4")
    private String fcDetalle4;              // Sucursal

    @Field("FcDetalle5")
    private String fcDetalle5;              // Nombre del puesto

    @Field("FcDetalle6")
    private String fcDetalle6;              // Nombre del indicador

    // ==================== CAMPOS DE AUDITORÍA ====================

    @Indexed
    @Field("fechaCarga")
    private LocalDateTime fechaCarga;

    @Indexed
    @Field("codigaCarga")
    private String codigoCarga;

    @Field("usuarioCarga")
    private String usuarioCarga;

    /**
     * Limpia los espacios en blanco de los campos de texto
     */
    public void limpiarEspacios() {
        if (fcDetalle4 != null) fcDetalle4 = fcDetalle4.trim();
        if (fcDetalle5 != null) fcDetalle5 = fcDetalle5.trim();
        if (fcDetalle6 != null) fcDetalle6 = fcDetalle6.trim();
    }

    /**
     * Valida que los campos requeridos estén presentes
     */
    public boolean esValido() {
        return pkiPeriodo != null && !pkiPeriodo.isEmpty()
                && pkiPuesto != null
                && pkiGrupoNegocio != null
                && pkiConceptoDetalle != null
                && fnValor != null;
    }

    @Override
    public String toString() {
        return "DatosInteligencia{" +
                "pkiPeriodo='" + pkiPeriodo + '\'' +
                ", pkiPuesto=" + pkiPuesto +
                ", pkiGrupoNegocio=" + pkiGrupoNegocio +
                ", pkiConceptoDetalle=" + pkiConceptoDetalle +
                ", fnValor=" + fnValor +
                ", fcDetalle5='" + (fcDetalle5 != null ? fcDetalle5.trim() : null) + '\'' +
                ", fcDetalle6='" + (fcDetalle6 != null ? fcDetalle6.trim() : null) + '\'' +
                ", codigoCarga='" + codigoCarga + '\'' +
                '}';
    }
}