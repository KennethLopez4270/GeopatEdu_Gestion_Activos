package bo.gob.lapaz.geopatedu.migracion.entity;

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
@Table(name = "registro_historico_custodio")
public class RegistroHistoricoCustodio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_historico_custodio")
    private Integer idHistoricoCustodio;

    @Column(name = "usuario_registro", nullable = false)
    private Integer usuarioRegistro;

    @Column(name = "macrodistrito", length = 50, nullable = false)
    private String macrodistrito;

    @Column(name = "codigo_sie", length = 50, nullable = false)
    private String codigoSie;

    @Column(name = "centro_educativo", length = 150, nullable = false)
    private String centroEducativo;

    @Column(name = "turno", length = 50, nullable = false)
    private String turno;

    @Column(name = "nombre_director", length = 150, nullable = false)
    private String nombreDirector;

    @Column(name = "ci_director", length = 50, nullable = false)
    private String ciDirector;

    @Column(name = "fecha_documento_original", nullable = false)
    private LocalDateTime fechaDocumentoOriginal;

    @Column(name = "fecha_carga_sistema", nullable = false)
    private LocalDateTime fechaCargaSistema;

    @Column(name = "estado_lote")
    private Integer estadoLote = 1; // 1: EN_REVISION_DIRECTOR, 3: PENDIENTE_APROBACION_UBM, 4: HOMOLOGADO_UBM
}

