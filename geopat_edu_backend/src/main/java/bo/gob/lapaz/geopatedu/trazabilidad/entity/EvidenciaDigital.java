package bo.gob.lapaz.geopatedu.trazabilidad.entity;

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
@Table(name = "evidencias_digitales")
public class EvidenciaDigital {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_evidencia")
    private Integer idEvidencia;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_movimiento", nullable = false)
    private HistorialMovimiento historialMovimiento;

    @Column(name = "archivo_fotografia", columnDefinition = "bytea", nullable = false)
    private byte[] archivoFotografia;

    @Column(name = "codigo_verificacion_uuid", length = 36, nullable = false)
    private String codigoVerificacionUuid;

    @Column(name = "fecha_subida", nullable = false)
    private LocalDateTime fechaSubida;
}

