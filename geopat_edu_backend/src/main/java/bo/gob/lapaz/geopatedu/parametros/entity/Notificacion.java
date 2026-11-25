package bo.gob.lapaz.geopatedu.parametros.entity;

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
@Table(name = "notificaciones")
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_notificacion")
    private Integer idNotificacion;

    @Column(name = "usuario_destino")
    private Integer usuarioDestino;

    @Column(name = "rol_destino")
    private Integer rolDestino;

    @Column(name = "tipo_notificacion", nullable = false)
    private Integer tipoNotificacion;

    @Column(name = "titulo_alerta", length = 255, nullable = false)
    private String tituloAlerta;

    @Column(name = "mensaje_alerta", columnDefinition = "TEXT", nullable = false)
    private String mensajeAlerta;

    @Column(name = "leido", nullable = false)
    private Boolean leido;

    @Column(name = "fecha_emision", nullable = false)
    private LocalDateTime fechaEmision;

    @Column(name = "fecha_leido")
    private LocalDateTime fechaLeido;
}

