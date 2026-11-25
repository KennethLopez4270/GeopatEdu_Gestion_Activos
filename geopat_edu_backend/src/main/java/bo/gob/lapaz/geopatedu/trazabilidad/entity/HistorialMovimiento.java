package bo.gob.lapaz.geopatedu.trazabilidad.entity;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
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
@Table(name = "historial_movimientos")
public class HistorialMovimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_movimiento")
    private Integer idMovimiento;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_activo", nullable = false)
    private ActivoFijo activoFijo;

    @Column(name = "tipo_movimiento", nullable = false)
    private Integer tipoMovimiento;

    @Column(name = "estado_movimiento", nullable = false)
    private Integer estadoMovimiento;

    @Column(name = "usuario_emisor", nullable = false)
    private Integer usuarioEmisor;

    @Column(name = "usuario_receptor")
    private Integer usuarioReceptor;

    @Column(name = "usuario_autorizador")
    private Integer usuarioAutorizador;

    @Column(name = "coordenadas_gps", length = 100)
    private String coordenadasGps;

    @Column(name = "observaciones", columnDefinition = "TEXT")
    private String observaciones;

    @Column(name = "codigo_verificacion_uuid", length = 36, nullable = false)
    private String codigoVerificacionUuid;

    @Column(name = "fecha_hora_movimiento", nullable = false)
    private LocalDateTime fechaHoraMovimiento;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ambiente_origen")
    private Ambiente ambienteOrigen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ambiente_destino")
    private Ambiente ambienteDestino;

    @Column(name = "fecha_autorizacion")
    private LocalDateTime fechaAutorizacion;

    @Column(name = "nro_resolucion_respaldo", length = 100)
    private String nroResolucionRespaldo;

    @Column(name = "esta_sellado", nullable = false)
    private Boolean estaSellado = false;

    @Column(name = "documento_respaldo_sellado", columnDefinition = "bytea")
    private byte[] documentoRespaldoSellado;

    @Column(name = "evidencia_foto", columnDefinition = "TEXT")
    private String evidenciaFoto;

    @Column(name = "dictamen_ubm", columnDefinition = "TEXT")
    private String dictamenUbm;

    @Column(name = "expediente_pdf", columnDefinition = "bytea")
    private byte[] expedientePdf;

    @Column(name = "expediente_nombre_archivo", length = 255)
    private String expedienteNombreArchivo;

    @Column(name = "expediente_tamano_bytes")
    private Long expedienteTamanoBytes;

    @Column(name = "expediente_hash_sha256", length = 64)
    private String expedienteHashSha256;

    @Column(name = "expediente_fecha_subida")
    private LocalDateTime expedienteFechaSubida;

    @Column(name = "expediente_usuario_subida")
    private Integer expedienteUsuarioSubida;

    @Column(name = "fecha_observacion_ubm")
    private LocalDateTime fechaObservacionUbm;

    @Column(name = "tipo_baja")
    private Integer tipoBaja;

    @Column(name = "id_transferencia")
    private Integer idTransferencia;
}

