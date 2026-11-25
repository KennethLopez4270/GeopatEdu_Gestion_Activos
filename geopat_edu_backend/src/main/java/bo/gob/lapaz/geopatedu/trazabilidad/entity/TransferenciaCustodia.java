package bo.gob.lapaz.geopatedu.trazabilidad.entity;

import bo.gob.lapaz.geopatedu.common.audit.AuditoriaBaseEntity;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "transferencias_custodia")
public class TransferenciaCustodia extends AuditoriaBaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_transferencia")
    private Integer idTransferencia;

    @Column(name = "codigo_acta", length = 40, nullable = false, unique = true)
    private String codigoActa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ue_origen", nullable = false)
    private UnidadEducativa ueOrigen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ue_destino", nullable = false)
    private UnidadEducativa ueDestino;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ambiente_destino", nullable = false)
    private Ambiente ambienteDestino;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_director_origen")
    private Usuario directorOrigen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_director_destino", nullable = false)
    private Usuario directorDestino;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario_ubm", nullable = false)
    private Usuario usuarioUbm;

    @Column(name = "motivo", columnDefinition = "TEXT", nullable = false)
    private String motivo;

    @Column(name = "total_activos", nullable = false)
    private Integer totalActivos;

    @Column(name = "estado_acta", length = 30, nullable = false)
    private String estadoActa = "PENDIENTE_FIRMA"; // PENDIENTE_FIRMA | RESPALDADA

    @Column(name = "acta_firmada_pdf", columnDefinition = "bytea")
    private byte[] actaFirmadaPdf;

    @Column(name = "nombre_archivo_pdf", length = 255)
    private String nombreArchivoPdf;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario_subio_acta")
    private Usuario usuarioSubioActa;

    @Column(name = "fecha_subida_acta")
    private LocalDateTime fechaSubidaActa;
}
