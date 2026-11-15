package bo.gob.lapaz.geopatedu.inventario.entity;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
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

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "solicitudes_incorporacion")
public class SolicitudIncorporacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_solicitud_inc")
    private Integer idSolicitudInc;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ue", nullable = false)
    private UnidadEducativa unidadEducativa;

    @Column(name = "usuario_director", nullable = false)
    private Integer usuarioDirector;

    @Column(name = "usuario_evaluador_ubm")
    private Integer usuarioEvaluadorUbm;

    @Column(name = "origen_incorporacion", nullable = false)
    private Integer origenIncorporacion;

    @Column(name = "documento_acta", columnDefinition = "bytea", nullable = false)
    private byte[] documentoActa;

    @Column(name = "estado_tramite", nullable = false)
    private Integer estadoTramite;

    @Column(name = "observacion", columnDefinition = "TEXT")
    private String observacion;

    @Column(name = "estado_fisico")
    private Integer estadoFisico = 1;

    @Column(name = "costo_estimado", precision = 12, scale = 2)
    private java.math.BigDecimal costoEstimado = java.math.BigDecimal.ZERO;

    @Column(name = "evidencia_foto", columnDefinition = "TEXT")
    private String evidenciaFoto;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;
}

