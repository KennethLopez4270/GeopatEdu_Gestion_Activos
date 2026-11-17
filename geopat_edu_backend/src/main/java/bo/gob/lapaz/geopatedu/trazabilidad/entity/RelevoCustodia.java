package bo.gob.lapaz.geopatedu.trazabilidad.entity;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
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
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "relevos_custodia")
public class RelevoCustodia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_relevo")
    private Integer idRelevo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ue", nullable = false)
    private UnidadEducativa unidadEducativa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_director_saliente", nullable = false)
    private Usuario directorSaliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_director_entrante", nullable = false)
    private Usuario directorEntrante;

    @Column(name = "estado_relevo", length = 50, nullable = false)
    private String estadoRelevo; // PENDIENTE_FIRMA, EN_VALIDACION_UBM, APROBADO_FINAL, OBSERVADO_RECHAZADO

    @Builder.Default
    @Column(name = "tipo_alcance", nullable = false)
    private Integer tipoAlcance = 1;

    @Column(name = "fecha_inicio_proceso", nullable = false)
    private LocalDateTime fechaInicioProceso;

    @Column(name = "fecha_limite_estimada")
    private LocalDateTime fechaLimiteEstimada;

    @Column(name = "fecha_resolucion_aprobacion")
    private LocalDateTime fechaResolucionAprobacion;

    @Column(name = "documento_acta", columnDefinition = "bytea")
    private byte[] documentoActa;
}
