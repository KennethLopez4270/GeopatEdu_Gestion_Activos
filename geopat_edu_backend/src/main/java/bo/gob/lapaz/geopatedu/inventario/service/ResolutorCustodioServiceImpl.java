package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResolutorCustodioServiceImpl implements ResolutorCustodioService {

    private final UsuarioRepository usuarioRepository;
    private final RelevoCustodiaRepository relevoCustodiaRepository;

    @Override
    @Transactional(readOnly = true)
    public Integer resolverCustodioPorAmbiente(Ambiente ambiente, Integer custodioFallback) {
        if (ambiente == null) {
            return custodioFallback;
        }

        boolean esCompartido = (ambiente.getTipoUso() != null && ambiente.getTipoUso() == 2)
                || ambiente.getUnidadEducativa() == null;

        if (esCompartido) {
            // Regla 3: compartido = director titular de la unidad responsable del edificio
            // Si no hay responsable designada, conserva el comportamiento actual
            SieInfraestructura infra = ambiente.getSieInfraestructura();
            if (infra != null && infra.getUeResponsable() != null) {
                UnidadEducativa ueResp = infra.getUeResponsable();
                // Si el custodio actual está en un relevo abierto como saliente en la UE responsable,
                // sigue a su nombre hasta que la UBM apruebe el relevo
                if (custodioFallback != null && relevoCustodiaRepository != null && ueResp.getIdUe() != null) {
                    boolean enRelevoSaliente = relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                            ueResp.getIdUe(), custodioFallback, List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM")
                    );
                    if (enRelevoSaliente) {
                        log.info("Conservando custodio saliente ID {} por existir relevo abierto en UE responsable {}", custodioFallback, ueResp.getIdUe());
                        return custodioFallback;
                    }
                }

                Integer dirTitular = obtenerDirectorTitularUe(ueResp);
                if (dirTitular != null) {
                    return dirTitular;
                }
            }
            return custodioFallback;
        } else {
            // Regla 3: exclusivo = director titular de esa unidad
            UnidadEducativa ueExclusiva = ambiente.getUnidadEducativa();
            if (ueExclusiva != null) {
                // Si el custodio actual está en un relevo abierto como saliente en esta UE exclusiva,
                // sigue a su nombre hasta que la UBM apruebe el relevo
                if (custodioFallback != null && relevoCustodiaRepository != null && ueExclusiva.getIdUe() != null) {
                    boolean enRelevoSaliente = relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                            ueExclusiva.getIdUe(), custodioFallback, List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM")
                    );
                    if (enRelevoSaliente) {
                        log.info("Conservando custodio saliente ID {} por existir relevo abierto en UE exclusiva {}", custodioFallback, ueExclusiva.getIdUe());
                        return custodioFallback;
                    }
                }

                Integer dirTitular = obtenerDirectorTitularUe(ueExclusiva);
                if (dirTitular != null) {
                    return dirTitular;
                }
            }
            return custodioFallback;
        }
    }

    private Integer obtenerDirectorTitularUe(UnidadEducativa ue) {
        if (ue.getUsuarioDirectorTitularActual() != null) {
            return ue.getUsuarioDirectorTitularActual();
        }
        if (usuarioRepository != null && ue.getIdUe() != null) {
            List<Usuario> dirs = usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, ue.getIdUe());
            if (dirs != null && !dirs.isEmpty()) {
                return dirs.get(0).getIdUsuario();
            }
        }
        return null;
    }
}
