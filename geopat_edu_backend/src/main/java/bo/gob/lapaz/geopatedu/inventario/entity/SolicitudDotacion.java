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
@Table(name = "solicitudes_dotacion")
public class SolicitudDotacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_solicitud_dotacion")
    private Integer idSolicitudDotacion;

    @Column(name = "descripcion_pedido", columnDefinition = "TEXT", nullable = false)
    private String descripcionPedido;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    @Column(name = "estado_flujo", nullable = false)
    private Integer estadoFlujo;

    @Column(name = "fecha_solicitud", nullable = false)
    private LocalDateTime fechaSolicitud;

    @Column(name = "usuario_director", nullable = false)
    private Integer usuarioDirector;

    @Column(name = "usuario_dir_educacion")
    private Integer usuarioDirEducacion;

    @Column(name = "usuario_ubm")
    private Integer usuarioUbm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ue", nullable = false)
    private UnidadEducativa unidadEducativa;

    @Column(name = "motivo_rechazo", columnDefinition = "TEXT")
    private String motivoRechazo;

    @Column(name = "id_ambiente_destino")
    private Integer idAmbienteDestino;

    @Column(name = "numero_acta_asignacion", length = 50)
    private String numeroActaAsignacion;

    @Column(name = "codigos_generados", columnDefinition = "TEXT")
    private String codigosGenerados;

    @Column(name = "acta_firmada_base64", columnDefinition = "TEXT")
    private String actaFirmadaBase64;

    @Column(name = "fecha_recepcion_director")
    private LocalDateTime fechaRecepcionDirector;
}

