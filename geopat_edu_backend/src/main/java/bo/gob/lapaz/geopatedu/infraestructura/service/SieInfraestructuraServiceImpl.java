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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class SieInfraestructuraServiceImpl implements SieInfraestructuraService {

    private final SubalcaldiaRepository subalcaldiaRepository;
    private final DistritoMunicipalRepository distritoMunicipalRepository;
    private final SieInfraestructuraRepository sieInfraestructuraRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;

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

        if (sieInfraestructuraRepository.findByCodigoSieInfraestructuraAndMarcaBajaFalse(dto.getCodigoSieInfraestructura()).isPresent()) {
            log.warn("Intento de registro duplicado para código SIE infraestructura: {}", dto.getCodigoSieInfraestructura());
            throw new IllegalArgumentException("Ya existe una infraestructura registrada con el código SIE: " + dto.getCodigoSieInfraestructura());
        }

        DistritoMunicipal distrito = distritoMunicipalRepository.findById(dto.getIdDistrito())
                .orElseThrow(() -> new IllegalArgumentException("Distrito municipal no encontrado con ID: " + dto.getIdDistrito()));

        SieInfraestructura entidad = new SieInfraestructura();
        entidad.setCodigoSieInfraestructura(dto.getCodigoSieInfraestructura().trim());
        entidad.setNombreEdificio(dto.getNombreEdificio().trim());
        entidad.setAreaPoligonoGps(dto.getAreaPoligonoGps() != null ? dto.getAreaPoligonoGps().trim() : "");
        entidad.setDistritoMunicipal(distrito);
        entidad.setUsuarioCreacion(dto.getUsuarioCreacion());
        entidad.setFechaCreacion(LocalDateTime.now());
        entidad.setMarcaBaja(false);

        SieInfraestructura guardada = sieInfraestructuraRepository.save(entidad);
        log.info("Infraestructura creada exitosamente con ID: {}", guardada.getIdSieInfraestructura());

        return SieInfraestructuraDTO.builder()
                .idSieInfraestructura(guardada.getIdSieInfraestructura())
                .codigoSieInfraestructura(guardada.getCodigoSieInfraestructura())
                .nombreEdificio(guardada.getNombreEdificio())
                .areaPoligonoGps(guardada.getAreaPoligonoGps())
                .idDistrito(distrito.getIdDistrito())
                .numeroDistrito(distrito.getNumeroDistrito())
                .nombreSubalcaldia(distrito.getSubalcaldia() != null ? distrito.getSubalcaldia().getNombreSubalcaldia() : null)
                .matriculaMaximaTurno(0)
                .marcaBaja(guardada.getMarcaBaja())
                .build();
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

                    DistritoMunicipal distrito = infra.getDistritoMunicipal();
                    Subalcaldia sub = distrito != null ? distrito.getSubalcaldia() : null;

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
                            .build();
                })
                .toList();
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
}

