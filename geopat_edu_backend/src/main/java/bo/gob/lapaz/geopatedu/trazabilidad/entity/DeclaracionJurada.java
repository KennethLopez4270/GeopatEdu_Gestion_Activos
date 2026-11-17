package bo.gob.lapaz.geopatedu.trazabilidad.entity;

import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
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
@Table(name = "declaraciones_juradas")
public class DeclaracionJurada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_declaracion")
    private Integer idDeclaracion;

    @Column(name = "codigo_verificacion_uuid", length = 36, nullable = false)
    private String codigoVerificacionUuid;

    @Column(name = "tipo_acta", nullable = false)
    private Integer tipoActa;

    @Column(name = "tipo_alcance", nullable = false)
    private Integer tipoAlcance = 1;

    @Column(name = "esta_sellado", nullable = false)
    private Boolean estaSellado = false;

    @Column(name = "documento_pdf", columnDefinition = "bytea", nullable = false)
    private byte[] documentoPdf;

    @Column(name = "documento_sellado", columnDefinition = "bytea")
    private byte[] documentoSellado;

    @Column(name = "fecha_sellado")
    private LocalDateTime fechaSellado;

    @Column(name = "total_activos_validados", nullable = false)
    private Integer totalActivosValidados;

    @Column(name = "fecha_firma_digital", nullable = false)
    private LocalDateTime fechaFirmaDigital;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_sie_infraestructura", nullable = false)
    private SieInfraestructura sieInfraestructura;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ue")
    private bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa unidadEducativa;

    @Column(name = "usuario_director", nullable = false)
    private Integer usuarioDirector;

    @Column(name = "gestion")
    private Integer gestion = 2026;

    @Column(name = "estado_declaracion")
    private Integer estadoDeclaracion = 1;

    @Column(name = "observacion", columnDefinition = "TEXT")
    private String observacion;

    @Column(name = "dictamen_ubm", columnDefinition = "TEXT")
    private String dictamenUbm;

    @Column(name = "total_operativos")
    private Integer totalOperativos = 0;

    @Column(name = "total_no_operativos")
    private Integer totalNoOperativos = 0;

    @Column(name = "total_bajas")
    private Integer totalBajas = 0;
}

