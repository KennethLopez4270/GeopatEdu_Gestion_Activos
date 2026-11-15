package bo.gob.lapaz.geopatedu.seguridad.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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
@Table(name = "bitacora_auditoria")
public class BitacoraAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_log")
    private Integer idLog;

    @Column(name = "id_usuario", nullable = false)
    private Integer idUsuario;

    @Column(name = "accion_realizada", length = 150, nullable = false)
    private String accionRealizada;

    @Column(name = "ip_origen", length = 50, nullable = false)
    private String ipOrigen;

    @Column(name = "coordenadas_gps", length = 100)
    private String coordenadasGps;

    @Column(name = "codigo_uuid_respaldo", length = 36)
    private String codigoUuidRespaldo;

    @Column(name = "tabla_afectada", length = 100)
    private String tablaAfectada;

    @Column(name = "id_registro_afectado")
    private Integer idRegistroAfectado;

    @Column(name = "detalle_cambio", columnDefinition = "TEXT")
    private String detalleCambio;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    public BitacoraAuditoria(Integer idLog, Integer idUsuario, String accionRealizada, String ipOrigen, String coordenadasGps, String codigoUuidRespaldo, LocalDateTime fechaHora) {
        this.idLog = idLog;
        this.idUsuario = idUsuario;
        this.accionRealizada = accionRealizada;
        this.ipOrigen = ipOrigen;
        this.coordenadasGps = coordenadasGps;
        this.codigoUuidRespaldo = codigoUuidRespaldo;
        this.fechaHora = fechaHora;
    }
}

