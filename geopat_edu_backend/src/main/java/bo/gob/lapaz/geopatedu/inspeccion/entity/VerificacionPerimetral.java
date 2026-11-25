package bo.gob.lapaz.geopatedu.inspeccion.entity;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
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
@Table(name = "verificaciones_perimetrales")
public class VerificacionPerimetral {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_verificacion")
    private Integer idVerificacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_activo", nullable = false)
    private ActivoFijo activo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_sie_infraestructura", nullable = false)
    private SieInfraestructura sieInfraestructura;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ue_contexto")
    private UnidadEducativa unidadEducativaContexto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ambiente_escaneado")
    private Ambiente ambienteEscaneado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ambiente_registrado")
    private Ambiente ambienteRegistrado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_verificador", nullable = false)
    private Usuario usuarioVerificador;

    @Column(name = "modo_escaneo", length = 20, nullable = false)
    private String modoEscaneo;

    @Column(name = "latitud")
    private Double latitud;

    @Column(name = "longitud")
    private Double longitud;

    @Column(name = "precision_gps_m")
    private Double precisionGpsM;

    @Column(name = "distancia_perimetro_m")
    private Double distanciaPerimetroM;

    @Column(name = "dentro_perimetro", nullable = false)
    private Boolean dentroPerimetro;

    @Column(name = "coincide_ambiente")
    private Boolean coincideAmbiente;

    @Builder.Default
    @Column(name = "pertenece_ue", nullable = false)
    private Boolean perteneceUe = true;

    @Column(name = "tipo_discrepancia", length = 60)
    private String tipoDiscrepancia;

    @Column(name = "lugar_hallazgo", columnDefinition = "TEXT")
    private String lugarHallazgo;

    @Column(name = "observacion", length = 300)
    private String observacion;

    @Column(name = "fecha_verificacion", nullable = false)
    private LocalDateTime fechaVerificacion;
}
