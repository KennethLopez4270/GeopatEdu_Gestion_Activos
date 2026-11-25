package bo.gob.lapaz.geopatedu.inventario.entity;

import bo.gob.lapaz.geopatedu.common.audit.AuditoriaBaseEntity;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "activos_fijos")
public class ActivoFijo extends AuditoriaBaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_activo")
    private Integer idActivo;

    @Column(name = "codigo_patrimonial", length = 50, nullable = false)
    private String codigoPatrimonial;

    @Column(name = "origen_adquisicion", nullable = false)
    private Integer origenAdquisicion;

    @Column(name = "estado_fisico", nullable = false)
    private Integer estadoFisico;

    @Column(name = "es_operativo", nullable = false)
    private Boolean esOperativo = true;

    @Column(name = "usuario_custodio", nullable = false)
    private Integer usuarioCustodio;

    @Column(name = "estado_legal", nullable = false)
    private Integer estadoLegal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ambiente", nullable = false)
    private Ambiente ambiente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_catalogo", nullable = false)
    private CatalogoBien catalogoBien;

    @Column(name = "evidencia_foto", columnDefinition = "text")
    private String evidenciaFoto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_solicitud_dotacion")
    private SolicitudDotacion solicitudDotacion;

    @Column(name = "tipo_baja")
    private Integer tipoBaja;
}
