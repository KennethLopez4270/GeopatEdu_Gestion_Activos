package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.DistritoMunicipalDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SubalcaldiaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.DistritoMunicipal;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Subalcaldia;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.DistritoMunicipalRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SubalcaldiaRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class SieInfraestructuraServiceImpl implements SieInfraestructuraService {

    private static final List<String> ESTADOS_RELEVO_ABIERTO = List.of(
            "PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO");
    private static final Pattern PATRON_WKT_POLYGON = Pattern.compile(
            "^POLYGON\\s*\\(\\s*\\(\\s*([^()]+)\\s*\\)\\s*\\)$", Pattern.CASE_INSENSITIVE);

    private final SubalcaldiaRepository subalcaldiaRepository;
    private final DistritoMunicipalRepository distritoMunicipalRepository;
    private final SieInfraestructuraRepository sieInfraestructuraRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final HistorialMovimientoRepository historialMovimientoRepository;
    private final UsuarioRepository usuarioRepository;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;
    private final RelevoCustodiaRepository relevoCustodiaRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SubalcaldiaDTO> listarSubalcaldias() {
        log.info("Consultando catálogo de subalcaldías del municipio de La Paz");
        List<Subalcaldia> list = subalcaldiaRepository.findAllByOrderByNombreSubalcaldiaAsc();
        return list.stream()
                .map(s -> SubalcaldiaDTO.builder()
                        .idSubalcaldia(s.getIdSubalcaldia())
                        .nombreSubalcaldia(s.getNombreSubalcaldia())
                        .build())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DistritoMunicipalDTO> listarDistritosPorSubalcaldia(Integer idSubalcaldia) {
        log.info("Consultando distritos municipales para la subalcaldía con ID: {}", idSubalcaldia);
        List<DistritoMunicipal> list = distritoMunicipalRepository.findBySubalcaldia_IdSubalcaldiaOrderByNumeroDistritoAsc(idSubalcaldia);
        return list.stream()
                .map(d -> DistritoMunicipalDTO.builder()
                        .idDistrito(d.getIdDistrito())
                        .numeroDistrito(d.getNumeroDistrito())
                        .idSubalcaldia(d.getSubalcaldia() != null ? d.getSubalcaldia().getIdSubalcaldia() : null)
                        .nombreSubalcaldia(d.getSubalcaldia() != null ? d.getSubalcaldia().getNombreSubalcaldia() : null)
                        .build())
                .toList();
    }

    @Override
    @Transactional
    public SieInfraestructuraDTO registrarInfraestructura(SieInfraestructuraCreateDTO dto) {
        log.info("Registrando nueva infraestructura física con código SIE: {}", dto.getCodigoSieInfraestructura());

        validarRolDme(dto.getUsuarioCreacion());

        String codigoSie = dto.getCodigoSieInfraestructura() != null ? dto.getCodigoSieInfraestructura().trim() : "";
        if (codigoSie.isEmpty()) {
            throw new IllegalArgumentException("El código SIE de infraestructura es obligatorio.");
        }
        if (sieInfraestructuraRepository.findByCodigoSieInfraestructura(codigoSie).isPresent()
                || sieInfraestructuraRepository.findByCodigoSieInfraestructuraIgnoreCase(codigoSie).isPresent()) {
            log.warn("Intento de registro duplicado para código SIE infraestructura: {}", codigoSie);
            throw new IllegalArgumentException("Ya existe una infraestructura registrada con el código SIE: " + codigoSie);
        }

        String poligonoLimpio = validarPoligonoGpsWkt(dto.getAreaPoligonoGps());

        if (dto.getIdDistrito() == null) {
            throw new IllegalArgumentException("El distrito municipal es obligatorio.");
        }
        DistritoMunicipal distrito = distritoMunicipalRepository.findById(dto.getIdDistrito())
                .orElseThrow(() -> new IllegalArgumentException("Distrito municipal no encontrado con ID: " + dto.getIdDistrito()));

        SieInfraestructura entidad = new SieInfraestructura();
        entidad.setCodigoSieInfraestructura(codigoSie);
        entidad.setNombreEdificio(dto.getNombreEdificio() != null ? dto.getNombreEdificio().trim() : "");
        entidad.setAreaPoligonoGps(poligonoLimpio);
        entidad.setDistritoMunicipal(distrito);
        entidad.setUsuarioCreacion(dto.getUsuarioCreacion());
        entidad.setFechaCreacion(LocalDateTime.now());
        entidad.setMarcaBaja(false);

        SieInfraestructura guardada = sieInfraestructuraRepository.save(entidad);
        log.info("Infraestructura creada exitosamente con ID: {}", guardada.getIdSieInfraestructura());

        String nombreSub = distrito.getSubalcaldia() != null ? distrito.getSubalcaldia().getNombreSubalcaldia() : "N/D";
        registrarBitacora(
                dto.getUsuarioCreacion(),
                "CREACION_EDIFICIO",
                guardada.getIdSieInfraestructura(),
                "Creación de edificio escolar: " + guardada.getNombreEdificio()
                        + " (SIE: " + guardada.getCodigoSieInfraestructura()
                        + ", Distrito " + distrito.getNumeroDistrito()
                        + " - Subalcaldía " + nombreSub + ")."
        );

        return mapToDTO(guardada, 0);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SieInfraestructuraDTO> listarInfraestructurasActivas() {
        log.info("Consultando todas las infraestructuras escolares activas");
        List<SieInfraestructura> infraestructuras = sieInfraestructuraRepository.findByMarcaBajaFalseOrderByNombreEdificioAsc();

        return infraestructuras.stream()
                .map(infra -> {
                    List<UnidadEducativa> ues = unidadEducativaRepository
                            .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(infra.getIdSieInfraestructura());

                    int matriculaMaxima = ues.stream()
                            .map(UnidadEducativa::getCantidadEstudiantes)
                            .filter(Objects::nonNull)
                            .max(Integer::compareTo)
                            .orElse(0);

                    return mapToDTO(infra, matriculaMaxima);
                })
                .toList();
    }

    @Override
    @Transactional
    public SieInfraestructuraDTO designarUeResponsable(Integer idSieInfraestructura, DesignarResponsableDTO dto) {
        log.info("Designando UE responsable de lo compartido para infraestructura ID: {}", idSieInfraestructura);

        validarRolUbm(dto != null ? dto.getUsuarioUbm() : null);

        SieInfraestructura infra = sieInfraestructuraRepository.findById(idSieInfraestructura)
                .orElseThrow(() -> new IllegalArgumentException("Infraestructura no encontrada con ID: " + idSieInfraestructura));

        if (dto.getIdUeResponsable() == null) {
            throw new IllegalArgumentException("Debe especificar la Unidad Educativa responsable");
        }

        UnidadEducativa ue = unidadEducativaRepository.findById(dto.getIdUeResponsable())
                .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada con ID: " + dto.getIdUeResponsable()));

        // Regla 2: La unidad responsable DEBE pertenecer a ese mismo edificio (sie_infraestructura)
        if (ue.getSieInfraestructura() == null || !Objects.equals(ue.getSieInfraestructura().getIdSieInfraestructura(), idSieInfraestructura)) {
            throw new IllegalArgumentException("La Unidad Educativa designada no pertenece a este edificio escolar");
        }

        // Regla 2: no estar dada de baja (marca_baja = false)
        if (Boolean.TRUE.equals(ue.getMarcaBaja())) {
            throw new IllegalArgumentException("La Unidad Educativa designada se encuentra dada de baja");
        }

        // Regla 2: y tener director titular activo
        Integer idDirectorTitular = ue.getUsuarioDirectorTitularActual();
        if (idDirectorTitular == null && usuarioRepository != null) {
            List<Usuario> dirs = usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, ue.getIdUe());
            if (dirs != null && !dirs.isEmpty()) {
                idDirectorTitular = dirs.get(0).getIdUsuario();
            }
        }

        if (idDirectorTitular == null) {
            throw new IllegalArgumentException("La Unidad Educativa designada no cuenta con un director titular activo");
        }

        Usuario directorTitular = usuarioRepository.findById(idDirectorTitular)
                .orElseThrow(() -> new IllegalArgumentException("El director titular asignado no existe en el sistema"));

        if (Boolean.TRUE.equals(directorTitular.getMarcaBaja())) {
            throw new IllegalArgumentException("El director titular asignado se encuentra dado de baja");
        }

        UnidadEducativa ueAnterior = infra.getUeResponsable();
        boolean esCambio = ueAnterior == null || !Objects.equals(ueAnterior.getIdUe(), ue.getIdUe());

        if (esCambio && relevoCustodiaRepository != null) {
            boolean relevoEnDestino = relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                    ue.getIdUe(), ESTADOS_RELEVO_ABIERTO);
            boolean relevoEnActual = ueAnterior != null && relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                    ueAnterior.getIdUe(), ESTADOS_RELEVO_ABIERTO);
            if (relevoEnDestino || relevoEnActual) {
                throw new IllegalStateException("No se puede modificar la Unidad Educativa responsable: existe un trámite de Relevo de Custodia en curso.");
            }
        }

        // Regla 4: El cambio de responsable transfiere custodia de TODOS los activos en ambientes compartidos
        int activosTransferidos = 0;
        if (esCambio) {
            List<ActivoFijo> activosCompartidos = activoFijoRepository.findActivosCompartidosPorInfraestructura(idSieInfraestructura);
            activosTransferidos = activosCompartidos.size();
            log.info("Transfiriendo custodia de {} activos compartidos al nuevo director titular ID: {}",
                    activosTransferidos, idDirectorTitular);

            Integer usuarioOperador = (dto.getUsuarioUbm() != null) ? dto.getUsuarioUbm() : 1;

            for (ActivoFijo activo : activosCompartidos) {
                Integer custodioAnterior = activo.getUsuarioCustodio();
                activo.setUsuarioCustodio(idDirectorTitular);
                activo.setFechaModificacion(LocalDateTime.now());
                activo.setUsuarioModificacion(usuarioOperador);
                activoFijoRepository.save(activo);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setActivoFijo(activo);
                mov.setTipoMovimiento(9); // 9 = Transferencia por Cambio de Responsable de Edificio
                mov.setEstadoMovimiento(4); // 4 = APROBADO_EJECUTADO
                mov.setAmbienteOrigen(activo.getAmbiente());
                mov.setAmbienteDestino(activo.getAmbiente());
                mov.setUsuarioEmisor(custodioAnterior != null ? custodioAnterior : usuarioOperador);
                mov.setUsuarioReceptor(idDirectorTitular);
                mov.setUsuarioAutorizador(usuarioOperador);
                mov.setObservaciones("Transferencia automática por designación de UE responsable de compartidos: "
                        + ue.getNombreColegio()
                        + (dto.getObservaciones() != null && !dto.getObservaciones().isBlank() ? ". " + dto.getObservaciones().trim() : ""));
                mov.setCodigoVerificacionUuid(UUID.randomUUID().toString());
                mov.setFechaHoraMovimiento(LocalDateTime.now());
                mov.setFechaAutorizacion(LocalDateTime.now());
                mov.setEstaSellado(false);
                historialMovimientoRepository.save(mov);
            }
        }

        infra.setUeResponsable(ue);
        infra.setUsuarioModificacion(dto.getUsuarioUbm() != null ? dto.getUsuarioUbm() : 1);
        infra.setFechaModificacion(LocalDateTime.now());
        SieInfraestructura guardada = sieInfraestructuraRepository.save(infra);

        String nombreDirector = ((directorTitular.getNombres() != null ? directorTitular.getNombres() : "") + " "
                + (directorTitular.getApellidos() != null ? directorTitular.getApellidos() : "")).trim();
        String ciDirector = directorTitular.getCarnetIdentidad() != null ? directorTitular.getCarnetIdentidad() : "N/D";
        StringBuilder detalleResp = new StringBuilder();
        detalleResp.append("Designación de U.E. responsable de espacios compartidos en edificio ")
                .append(guardada.getNombreEdificio())
                .append(" (SIE: ").append(guardada.getCodigoSieInfraestructura()).append("): ");
        if (ueAnterior != null && !Objects.equals(ueAnterior.getIdUe(), ue.getIdUe())) {
            detalleResp.append("de ").append(ueAnterior.getNombreColegio()).append(" a ");
        }
        detalleResp.append(ue.getNombreColegio())
                .append(" (SIE Académico: ").append(ue.getCodigoSieAcademico())
                .append(", Director Titular: ").append(nombreDirector).append(", CI: ").append(ciDirector).append("). ")
                .append("Activos compartidos transferidos: ").append(activosTransferidos).append(".");
        if (dto.getObservaciones() != null && !dto.getObservaciones().isBlank()) {
            detalleResp.append(" Observaciones: ").append(dto.getObservaciones().trim()).append(".");
        }
        registrarBitacora(
                dto.getUsuarioUbm() != null ? dto.getUsuarioUbm() : 1,
                "DESIGNACION_UE_RESPONSABLE",
                guardada.getIdSieInfraestructura(),
                detalleResp.toString()
        );

        List<UnidadEducativa> ues = unidadEducativaRepository
                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(idSieInfraestructura);
        int matriculaMaxima = ues.stream()
                .map(UnidadEducativa::getCantidadEstudiantes)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0);

        return mapToDTO(guardada, matriculaMaxima);
    }

    @Override
    @Transactional
    public SieInfraestructuraDTO actualizarInfraestructura(Integer idSieInfraestructura, SieInfraestructuraUpdateDTO dto) {
        log.info("Actualizando infraestructura ID: {} por usuario: {}", idSieInfraestructura, dto.getUsuarioModificacion());

        validarRolDme(dto != null ? dto.getUsuarioModificacion() : null);

        SieInfraestructura infra = sieInfraestructuraRepository.findById(idSieInfraestructura)
                .filter(i -> Boolean.FALSE.equals(i.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException("Infraestructura no encontrada o inactiva con ID: " + idSieInfraestructura));

        String sieAnterior = infra.getCodigoSieInfraestructura();
        String nombreAnterior = infra.getNombreEdificio();
        Integer distritoAnterior = infra.getDistritoMunicipal() != null ? infra.getDistritoMunicipal().getNumeroDistrito() : null;
        String poligonoAnterior = infra.getAreaPoligonoGps();
        List<String> cambios = new ArrayList<>();

        if (dto.getCodigoSieInfraestructura() != null && !dto.getCodigoSieInfraestructura().isBlank()) {
            String nuevoCodigo = dto.getCodigoSieInfraestructura().trim();
            if (sieInfraestructuraRepository.findByCodigoSieInfraestructuraAndIdSieInfraestructuraNot(nuevoCodigo, idSieInfraestructura).isPresent()
                    || sieInfraestructuraRepository.findByCodigoSieInfraestructuraIgnoreCaseAndIdSieInfraestructuraNot(nuevoCodigo, idSieInfraestructura).isPresent()) {
                throw new IllegalArgumentException("Ya existe una infraestructura registrada con el código SIE: " + nuevoCodigo);
            }
            if (!Objects.equals(sieAnterior, nuevoCodigo)) {
                cambios.add("código SIE '" + sieAnterior + "' → '" + nuevoCodigo + "'");
            }
            infra.setCodigoSieInfraestructura(nuevoCodigo);
        }

        if (dto.getNombreEdificio() != null && !dto.getNombreEdificio().isBlank()) {
            String nuevoNombre = dto.getNombreEdificio().trim();
            if (!Objects.equals(nombreAnterior, nuevoNombre)) {
                cambios.add("nombre '" + nombreAnterior + "' → '" + nuevoNombre + "'");
            }
            infra.setNombreEdificio(nuevoNombre);
        }

        if (dto.getAreaPoligonoGps() != null) {
            String nuevoPoligono = validarPoligonoGpsWkt(dto.getAreaPoligonoGps());
            if (!Objects.equals(poligonoAnterior, nuevoPoligono)) {
                cambios.add("polígono perimetral GPS actualizado");
            }
            infra.setAreaPoligonoGps(nuevoPoligono);
        }

        if (dto.getIdDistrito() != null) {
            DistritoMunicipal distrito = distritoMunicipalRepository.findById(dto.getIdDistrito())
                    .orElseThrow(() -> new IllegalArgumentException("Distrito municipal no encontrado con ID: " + dto.getIdDistrito()));
            if (!Objects.equals(distritoAnterior, distrito.getNumeroDistrito())) {
                cambios.add("distrito " + (distritoAnterior != null ? distritoAnterior : "N/D") + " → " + distrito.getNumeroDistrito());
            }
            infra.setDistritoMunicipal(distrito);
        }

        if (dto.getIdUeResponsable() != null) {
            UnidadEducativa actual = infra.getUeResponsable();
            if (actual == null || !Objects.equals(actual.getIdUe(), dto.getIdUeResponsable())) {
                throw new SecurityException("Operación no autorizada: La designación o cambio de U.E. Responsable corresponde exclusivamente a la Unidad de Bienes Municipales - UBM (Rol 1).");
            }
        }

        infra.setUsuarioModificacion(dto.getUsuarioModificacion());
        infra.setFechaModificacion(LocalDateTime.now());
        SieInfraestructura guardada = sieInfraestructuraRepository.save(infra);

        String resumenCambios = cambios.isEmpty() ? "sin cambios estructurales" : String.join("; ", cambios);
        registrarBitacora(
                dto.getUsuarioModificacion(),
                "EDICION_EDIFICIO",
                guardada.getIdSieInfraestructura(),
                "Edición de edificio escolar: " + guardada.getNombreEdificio()
                        + " (SIE: " + guardada.getCodigoSieInfraestructura()
                        + "). Cambios: " + resumenCambios + "."
        );

        List<UnidadEducativa> ues = unidadEducativaRepository
                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(idSieInfraestructura);
        int matriculaMaxima = ues.stream()
                .map(UnidadEducativa::getCantidadEstudiantes)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0);

        return mapToDTO(guardada, matriculaMaxima);
    }

    private SieInfraestructuraDTO mapToDTO(SieInfraestructura infra, int matriculaMaxima) {
        DistritoMunicipal distrito = infra.getDistritoMunicipal();
        Subalcaldia sub = distrito != null ? distrito.getSubalcaldia() : null;

        Integer idUeResp = null;
        String nombreUeResp = null;
        String nombreDirectorResp = null;

        UnidadEducativa ueResp = infra.getUeResponsable();
        if (ueResp != null) {
            idUeResp = ueResp.getIdUe();
            nombreUeResp = ueResp.getNombreColegio();

            Integer idDir = ueResp.getUsuarioDirectorTitularActual();
            if (idDir == null && usuarioRepository != null && ueResp.getIdUe() != null) {
                List<Usuario> dirs = usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, ueResp.getIdUe());
                if (dirs != null && !dirs.isEmpty()) {
                    idDir = dirs.get(0).getIdUsuario();
                }
            }

            if (idDir != null && usuarioRepository != null) {
                Usuario dirU = usuarioRepository.findById(idDir).orElse(null);
                if (dirU != null) {
                    nombreDirectorResp = ((dirU.getNombres() != null ? dirU.getNombres() : "") + " "
                            + (dirU.getApellidos() != null ? dirU.getApellidos() : "")).trim();
                }
            }
        }

        return SieInfraestructuraDTO.builder()
                .idSieInfraestructura(infra.getIdSieInfraestructura())
                .codigoSieInfraestructura(infra.getCodigoSieInfraestructura())
                .nombreEdificio(infra.getNombreEdificio())
                .areaPoligonoGps(infra.getAreaPoligonoGps())
                .idDistrito(distrito != null ? distrito.getIdDistrito() : null)
                .numeroDistrito(distrito != null ? distrito.getNumeroDistrito() : null)
                .nombreSubalcaldia(sub != null ? sub.getNombreSubalcaldia() : null)
                .matriculaMaximaTurno(matriculaMaxima)
                .marcaBaja(infra.getMarcaBaja())
                .idUeResponsable(idUeResp)
                .nombreUeResponsable(nombreUeResp)
                .nombreDirectorResponsable(nombreDirectorResp)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ValidacionGpsResponseDTO validarPerimetroGps(ValidacionGpsRequestDTO dto) {
        log.info("Validando geocerca perimetral para edificio ID: {} con lat: {}, lng: {}",
                dto.getIdSieInfraestructura(), dto.getLatitud(), dto.getLongitud());

        SieInfraestructura infra = sieInfraestructuraRepository.findById(dto.getIdSieInfraestructura())
                .orElseThrow(() -> new IllegalArgumentException("Infraestructura no encontrada con ID: " + dto.getIdSieInfraestructura()));

        String poligonoGps = infra.getAreaPoligonoGps();
        if (poligonoGps == null || poligonoGps.isBlank()) {
            log.warn("El edificio ID: {} no tiene polígono GPS perimetral configurado", infra.getIdSieInfraestructura());
            return ValidacionGpsResponseDTO.builder()
                    .idSieInfraestructura(infra.getIdSieInfraestructura())
                    .codigoSieInfraestructura(infra.getCodigoSieInfraestructura())
                    .dentroDelPerimetro(false)
                    .mensaje("La infraestructura no tiene definido un polígono GPS perimetral")
                    .build();
        }

        List<Point2D> vertices = parseVertices(poligonoGps);

        if (vertices.isEmpty()) {
            log.warn("Formato no reconocible en polígono GPS para edificio ID: {}", infra.getIdSieInfraestructura());
            return ValidacionGpsResponseDTO.builder()
                    .idSieInfraestructura(infra.getIdSieInfraestructura())
                    .codigoSieInfraestructura(infra.getCodigoSieInfraestructura())
                    .dentroDelPerimetro(false)
                    .mensaje("No fue posible interpretar las coordenadas del polígono perimetral")
                    .build();
        }

        double sumLat = 0;
        double sumLng = 0;
        for (Point2D p : vertices) {
            sumLat += p.lat;
            sumLng += p.lng;
        }
        double centroLat = vertices.isEmpty() ? -16.4955 : sumLat / vertices.size();
        double centroLng = vertices.isEmpty() ? -68.1190 : sumLng / vertices.size();

        double latUser = dto.getLatitud() != null ? dto.getLatitud() : 0.0;
        double lngUser = dto.getLongitud() != null ? dto.getLongitud() : 0.0;
        double distancia = calcularDistanciaMetros(latUser, lngUser, centroLat, centroLng);

        boolean dentro;
        if (vertices.size() < 3) {
            dentro = distancia <= 150.0;
        } else {
            // Algoritmo de Ray-Casting (Point in Polygon)
            dentro = puntoEnPoligono(latUser, lngUser, vertices);
        }

        String mensaje = dentro
                ? "Ubicación verificada dentro del perímetro escolar"
                : "La ubicación GPS reportada se encuentra fuera del perímetro georreferenciado del edificio";

        log.info("Resultado validación GPS para edificio {}: dentro = {}, dist = {}m",
                infra.getCodigoSieInfraestructura(), dentro, Math.round(distancia));

        return ValidacionGpsResponseDTO.builder()
                .idSieInfraestructura(infra.getIdSieInfraestructura())
                .codigoSieInfraestructura(infra.getCodigoSieInfraestructura())
                .dentroDelPerimetro(dentro)
                .mensaje(mensaje)
                .distanciaMetros(Math.round(distancia * 10.0) / 10.0)
                .poligonoWkt(infra.getAreaPoligonoGps())
                .centroideLat(centroLat)
                .centroideLng(centroLng)
                .build();
    }

    private static class Point2D {
        final double lat;
        final double lng;

        Point2D(double lat, double lng) {
            this.lat = lat;
            this.lng = lng;
        }
    }

    private List<Point2D> parseVertices(String raw) {
        List<Point2D> points = new ArrayList<>();
        String cleaned = raw.trim();

        // Extraer contenido interior si viene en formato WKT POLYGON((...)) o POINT(...)
        Matcher matcher = Pattern.compile("\\(([^()]+)\\)").matcher(cleaned);
        if (matcher.find()) {
            cleaned = matcher.group(1);
        }

        // Separar por comas o punto y coma
        String[] pairs = cleaned.split("[,;]");
        for (String pair : pairs) {
            String p = pair.trim();
            if (p.isEmpty()) continue;
            // Coordenadas separadas por espacio o tabulador
            String[] coords = p.split("\\s+");
            if (coords.length >= 2) {
                try {
                    double val1 = Double.parseDouble(coords[0].replace(",", "."));
                    double val2 = Double.parseDouble(coords[1].replace(",", "."));

                    // En Bolivia (La Paz), Longitud está en aprox. -68° y Latitud en aprox. -16°
                    // WKT estándar usa: X Y -> (longitud, latitud)
                    double lat;
                    double lng;
                    if (Math.abs(val1) > Math.abs(val2)) {
                        lng = val1;
                        lat = val2;
                    } else {
                        lat = val1;
                        lng = val2;
                    }
                    points.add(new Point2D(lat, lng));
                } catch (NumberFormatException e) {
                    log.warn("No se pudo parsear coordenada: {}", p);
                }
            }
        }
        return points;
    }

    private boolean puntoEnPoligono(double testLat, double testLng, List<Point2D> polygon) {
        int n = polygon.size();
        boolean inside = false;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            double xi = polygon.get(i).lng;
            double yi = polygon.get(i).lat;
            double xj = polygon.get(j).lng;
            double yj = polygon.get(j).lat;

            boolean intersect = ((yi > testLat) != (yj > testLat))
                    && (testLng < (xj - xi) * (testLat - yi) / (yj - yi) + xi);
            if (intersect) {
                inside = !inside;
            }
        }
        return inside;
    }

    private double calcularDistanciaMetros(double lat1, double lon1, double lat2, double lon2) {
        final double r = 6371000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return r * c;
    }

    private String validarPoligonoGpsWkt(String areaPoligonoGps) {
        if (areaPoligonoGps == null || areaPoligonoGps.isBlank()) {
            throw new IllegalArgumentException(
                    "El polígono perimetral GPS es obligatorio y debe tener formato WKT POLYGON((lon lat, ...)).");
        }
        String limpio = areaPoligonoGps.trim();
        if (limpio.length() > 255) {
            throw new IllegalArgumentException(
                    "El polígono GPS excede el límite máximo permitido de 255 caracteres ("
                            + limpio.length() + " caracteres). Reduzca la cantidad de vértices del polígono e intente nuevamente.");
        }

        Matcher matcher = PATRON_WKT_POLYGON.matcher(limpio);
        if (!matcher.matches()) {
            throw new IllegalArgumentException(
                    "Formato WKT inválido para el polígono GPS: se requiere POLYGON((lon1 lat1, lon2 lat2, lon3 lat3, lon1 lat1)).");
        }

        String contenido = matcher.group(1).trim();
        String[] pares = contenido.split(",");
        if (pares.length < 4) {
            throw new IllegalArgumentException(
                    "El polígono GPS debe contener al menos 3 vértices distintos y cerrar el anillo repitiendo el primer vértice.");
        }

        List<double[]> coords = new ArrayList<>(pares.length);
        for (String par : pares) {
            String[] tokens = par.trim().split("\\s+");
            if (tokens.length != 2) {
                throw new IllegalArgumentException(
                        "Coordenada inválida en el polígono GPS: '" + par.trim() + "'. Cada vértice debe tener longitud y latitud.");
            }
            double lon;
            double lat;
            try {
                lon = Double.parseDouble(tokens[0]);
                lat = Double.parseDouble(tokens[1]);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException(
                        "Coordenadas numéricas inválidas en el polígono GPS: '" + par.trim() + "'.");
            }
            if (!Double.isFinite(lon) || !Double.isFinite(lat)
                    || lon < -180.0 || lon > 180.0 || lat < -90.0 || lat > 90.0) {
                throw new IllegalArgumentException(
                        "Coordenadas GPS fuera de rango geográfico válido (longitud en [-180, 180], latitud en [-90, 90]): '" + par.trim() + "'.");
            }
            coords.add(new double[]{lon, lat});
        }

        double[] primero = coords.get(0);
        double[] ultimo = coords.get(coords.size() - 1);
        if (Math.abs(primero[0] - ultimo[0]) > 1e-6 || Math.abs(primero[1] - ultimo[1]) > 1e-6) {
            throw new IllegalArgumentException(
                    "El polígono WKT no está cerrado: el último vértice debe coincidir con el primero.");
        }

        // Contar vértices únicos excluyendo el vértice de cierre
        List<double[]> unicos = new ArrayList<>();
        for (int i = 0; i < coords.size() - 1; i++) {
            double[] actual = coords.get(i);
            boolean repetido = false;
            for (double[] u : unicos) {
                if (Math.abs(u[0] - actual[0]) <= 1e-6 && Math.abs(u[1] - actual[1]) <= 1e-6) {
                    repetido = true;
                    break;
                }
            }
            if (!repetido) {
                unicos.add(actual);
            }
        }
        if (unicos.size() < 3) {
            throw new IllegalArgumentException(
                    "El polígono GPS debe tener al menos 3 vértices distintos para conformar un área válida.");
        }

        return limpio;
    }

    private void registrarBitacora(Integer idUsuario, String accion, Integer idRegistro, String detalle) {
        if (bitacoraAuditoriaService == null) {
            return;
        }
        try {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(idUsuario != null ? idUsuario : 1)
                    .accionRealizada(accion)
                    .tablaAfectada("sie_infraestructura")
                    .idRegistroAfectado(idRegistro)
                    .detalleCambio(detalle)
                    .codigoUuidRespaldo(UUID.randomUUID().toString())
                    .build());
        } catch (Exception e) {
            log.warn("Aviso al registrar bitácora ({}) para infraestructura ID {}: {}", accion, idRegistro, e.getMessage());
        }
    }

    private void validarRolDme(Integer idUsuario) {
        if (idUsuario == null) {
            throw new SecurityException("Operación no autorizada: Se requiere autenticación como Director DME (Rol 3)");
        }
        Usuario operador = usuarioRepository.findById(idUsuario).orElse(null);
        if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja()) || operador.getRol() == null || operador.getRol() != 3) {
            throw new SecurityException("Operación no autorizada: Exclusivo para Dirección de Mantenimiento Edilicio - DME (Rol 3) activo");
        }
    }

    private void validarRolUbm(Integer idUsuario) {
        if (idUsuario == null) {
            throw new SecurityException("Operación no autorizada: Se requiere autenticación como Administrador UBM (Rol 1)");
        }
        Usuario operador = usuarioRepository.findById(idUsuario).orElse(null);
        if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja()) || operador.getRol() == null || operador.getRol() != 1) {
            throw new SecurityException("Operación no autorizada: Exclusivo para Administrador UBM (Rol 1) activo");
        }
    }
}

