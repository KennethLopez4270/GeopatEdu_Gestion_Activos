package bo.gob.lapaz.geopatedu.inventario.entity;

import bo.gob.lapaz.geopatedu.common.audit.AuditoriaBaseEntity;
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

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "catalogo_bienes")
public class CatalogoBien extends AuditoriaBaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_catalogo")
    private Integer idCatalogo;

    @Column(name = "codigo_clasificador", length = 20, nullable = false)
    private String codigoClasificador;

    @Column(name = "nombre_bien", length = 100, nullable = false)
    private String nombreBien;

    @Column(name = "categoria", nullable = false)
    private Integer categoria;

    @Column(name = "nivel_recomendado")
    private Integer nivelRecomendado;

    @Column(name = "descripcion", length = 255, nullable = false)
    private String descripcion;
}

