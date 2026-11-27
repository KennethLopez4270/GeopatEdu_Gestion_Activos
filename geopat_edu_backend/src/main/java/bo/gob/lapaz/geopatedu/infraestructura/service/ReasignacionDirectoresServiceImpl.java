package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.EjecutarReasignacionRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.EjecutarReasignacionResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.HistorialAsignacionDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ReasignacionFilaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadReasignacionInfoDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionReasignacionResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.HistorialAsignacionDirector;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.HistorialAsignacionDirectorRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReasignacionDirectoresServiceImpl implements ReasignacionDirectoresService {

    private final UnidadEducativaRepository unidadEducativaRepository;
    private final UsuarioRepository usuarioRepository;
    private final HistorialAsignacionDirectorRepository historialAsignacionDirectorRepository;
    private final RelevoCustodiaRepository relevoCustodiaRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;
    private final NotificacionService notificacionService;

    @Override
    @Transactional(readOnly = true)
    public List<UnidadReasignacionInfoDTO> listarUnidadesParaReasignacion() {
        log.info("Listando unidades educativas para reasignación de directores");
        List<UnidadEducativa> ues = unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc();
        List<UnidadReasignacionInfoDTO> resultado = new ArrayList<>();

        for (UnidadEducativa ue : ues) {
            Usuario directorActual = null;
            if (ue.getUsuarioDirectorTitularActual() != null) {
                directorActual = usuarioRepository.findById(ue.getUsuarioDirectorTitularActual()).orElse(null);
            }

            Optional<RelevoCustodia> relAbierto = relevoCustodiaRepository
                    .findFirstByUnidadEducativa_IdUeAndEstadoRelevoInOrderByFechaInicioProcesoDesc(
                            ue.getIdUe(), List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM"));

            long totalActivos = 0;
            if (directorActual != null) {
                totalActivos = activoFijoRepository.contarActivosCustodioEnUe(directorActual.getIdUsuario(), ue.getIdUe());
            }

            resultado.add(UnidadReasignacionInfoDTO.builder()
                    .idUe(ue.getIdUe())
                    .nombreColegio(ue.getNombreColegio())
                    .codigoSieAcademico(ue.getCodigoSieAcademico())
                    .turno(ue.getTurno())
                    .idSieInfraestructura(ue.getSieInfraestructura() != null ? ue.getSieInfraestructura().getIdSieInfraestructura() : null)
                    .nombreEdificio(ue.getSieInfraestructura() != null ? ue.getSieInfraestructura().getNombreEdificio() : null)
                    .codigoSieInfraestructura(ue.getSieInfraestructura() != null ? ue.getSieInfraestructura().getCodigoSieInfraestructura() : null)
                    .idDirectorActual(directorActual != null ? directorActual.getIdUsuario() : null)
                    .nombreDirectorActual(directorActual != null ? (directorActual.getNombres() + " " + directorActual.getApellidos()).trim() : "Sin Director Asignado")
                    .ciDirectorActual(directorActual != null ? directorActual.getCarnetIdentidad() : null)
                    .tieneRelevoAbierto(relAbierto.isPresent())
                    .idRelevoAbierto(relAbierto.map(RelevoCustodia::getIdRelevo).orElse(null))
                    .estadoRelevoAbierto(relAbierto.map(RelevoCustodia::getEstadoRelevo).orElse(null))
                    .totalActivosCustodioActual(totalActivos)
                    .build());
        }

        return resultado;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioDTO> listarDirectoresDisponibles() {
        log.info("Listando directores activos con Rol 4");
        return usuarioRepository.findByRolAndMarcaBajaFalseOrderByApellidosAsc(4)
                .stream()
                .map(u -> UsuarioDTO.builder()
                        .idUsuario(u.getIdUsuario())
                        .carnetIdentidad(u.getCarnetIdentidad())
                        .nombres(u.getNombres())
                        .apellidos(u.getApellidos())
                        .rol(u.getRol())
                        .idUe(u.getUnidadEducativa() != null ? u.getUnidadEducativa().getIdUe() : null)
                        .nombreColegio(u.getUnidadEducativa() != null ? u.getUnidadEducativa().getNombreColegio() : null)
                        .marcaBaja(u.getMarcaBaja())
                        .build())
                .toList();
    }

    @Override
    public byte[] generarPlantillaCsv() {
        String contenido = "codigo_sie,ci_director_nuevo\n"
                + "80730091,4000004\n"
                + "80730092,7000007\n";
        return contenido.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public byte[] generarPlantillaXlsx() {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("ReasignacionDirectores");

            Row headerRow = sheet.createRow(0);
            Cell c0 = headerRow.createCell(0);
            c0.setCellValue("codigo_sie");
            Cell c1 = headerRow.createCell(1);
            c1.setCellValue("ci_director_nuevo");

            Row r1 = sheet.createRow(1);
            r1.createCell(0).setCellValue("80730091");
            r1.createCell(1).setCellValue("4000004");

            Row r2 = sheet.createRow(2);
            r2.createCell(0).setCellValue("80730092");
            r2.createCell(1).setCellValue("7000007");

            sheet.autoSizeColumn(0);
            sheet.autoSizeColumn(1);

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Error al generar plantilla XLSX: {}", e.getMessage(), e);
            throw new RuntimeException("Error al generar la plantilla Excel: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ValidacionReasignacionResponseDTO parsearYValidarArchivo(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Debe proporcionar un archivo CSV o Excel válido.");
        }

        String nombreArchivo = archivo.getOriginalFilename() != null ? archivo.getOriginalFilename().toLowerCase() : "";
        List<ReasignacionFilaDTO> filas = new ArrayList<>();

        try {
            if (nombreArchivo.endsWith(".xlsx") || nombreArchivo.endsWith(".xls")) {
                filas = parsearExcel(archivo);
            } else if (nombreArchivo.endsWith(".csv") || nombreArchivo.endsWith(".txt")) {
                filas = parsearCsv(archivo);
            } else {
                throw new IllegalArgumentException("Formato no soportado. Debe ser un archivo .csv o .xlsx");
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error al leer el archivo de reasignación: {}", e.getMessage(), e);
            throw new IllegalArgumentException("No se pudo procesar el archivo. Verifique el formato y las columnas.");
        }

        return validarMasivo(filas);
    }

    private List<ReasignacionFilaDTO> parsearCsv(MultipartFile archivo) throws Exception {
        List<ReasignacionFilaDTO> filas = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {
            String linea;
            int numFila = 0;
            boolean primeraNoVacia = true;
            while ((linea = reader.readLine()) != null) {
                numFila++;
                if (numFila == 1 && linea.startsWith("\uFEFF")) {
                    linea = linea.substring(1);
                }
                linea = linea.trim();
                if (linea.isBlank()) continue;

                String delim = linea.contains(";") ? ";" : ",";
                String[] partes = linea.split(delim, -1);

                if (primeraNoVacia) {
                    primeraNoVacia = false;
                    String c0 = partes.length >= 1 ? limpiarToken(partes[0]) : "";
                    String c1 = partes.length >= 2 ? limpiarToken(partes[1]) : "";
                    if (esCabeceraPlantilla(c0, c1)) {
                        continue;
                    }
                }

                if (partes.length < 2) {
                    filas.add(ReasignacionFilaDTO.builder()
                            .numeroFila(numFila)
                            .codigoSie(limpiarToken(partes[0]))
                            .ciDirectorNuevo("")
                            .estadoValidacion("ERROR")
                            .mensaje("Formato inválido en fila " + numFila + ": se requieren 2 columnas (codigo_sie, ci_director_nuevo).")
                            .build());
                    continue;
                }

                String sie = limpiarToken(partes[0]);
                String ci = limpiarToken(partes[1]);
                if (sie.isBlank() && ci.isBlank()) continue;

                filas.add(ReasignacionFilaDTO.builder()
                        .numeroFila(numFila)
                        .codigoSie(sie)
                        .ciDirectorNuevo(ci)
                        .build());
            }
        }
        return filas;
    }

    private List<ReasignacionFilaDTO> parsearExcel(MultipartFile archivo) throws Exception {
        List<ReasignacionFilaDTO> filas = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (Workbook workbook = WorkbookFactory.create(archivo.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            boolean primeraNoVacia = true;
            for (Row row : sheet) {
                int numFila = row.getRowNum() + 1;
                String sie = extraerValorCelda(row.getCell(0), formatter);
                String ci = extraerValorCelda(row.getCell(1), formatter);

                if (sie.isBlank() && ci.isBlank()) continue;

                if (primeraNoVacia) {
                    primeraNoVacia = false;
                    if (esCabeceraPlantilla(sie, ci)) {
                        continue;
                    }
                }

                filas.add(ReasignacionFilaDTO.builder()
                        .numeroFila(numFila)
                        .codigoSie(sie)
                        .ciDirectorNuevo(ci)
                        .build());
            }
        }
        return filas;
    }

    private boolean esCabeceraPlantilla(String col0, String col1) {
        String c0 = col0 != null ? col0.toLowerCase() : "";
        String c1 = col1 != null ? col1.toLowerCase() : "";
        boolean col0EsHeader = c0.contains("sie") || c0.contains("codigo") || c0.contains("código") || c0.contains("colegio");
        boolean col1EsHeader = c1.contains("ci") || c1.contains("director") || c1.contains("carnet") || c1.contains("cedula") || c1.contains("cédula");
        return col0EsHeader || col1EsHeader;
    }

    private String limpiarToken(String raw) {
        if (raw == null) return "";
        String val = raw.trim().replace("\"", "");
        if (val.endsWith(".0")) {
            val = val.substring(0, val.length() - 2);
        }
        return val;
    }

    private String extraerValorCelda(Cell cell, DataFormatter formatter) {
        if (cell == null) return "";
        return limpiarToken(formatter.formatCellValue(cell));
    }

    private String formatearUe(String nombreColegio, String codigoSie) {
        String nombre = (nombreColegio != null && !nombreColegio.isBlank()) ? nombreColegio : "Unidad Educativa";
        String sie = (codigoSie != null && !codigoSie.isBlank()) ? codigoSie : "S/N";
        return nombre + " (SIE: " + sie + ")";
    }

    @Override
    @Transactional(readOnly = true)
    public ValidacionReasignacionResponseDTO validarMasivo(List<ReasignacionFilaDTO> filasEntrada) {
        List<UnidadEducativa> todasLasUesActivas = unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc();
        if (todasLasUesActivas == null) {
            todasLasUesActivas = Collections.emptyList();
        }

        Map<String, UnidadEducativa> uePorSie = new HashMap<>();
        Map<Integer, UnidadEducativa> uePorId = new LinkedHashMap<>();
        for (UnidadEducativa ue : todasLasUesActivas) {
            if (ue.getIdUe() != null) {
                uePorId.put(ue.getIdUe(), ue);
            }
            if (ue.getCodigoSieAcademico() != null) {
                uePorSie.put(ue.getCodigoSieAcademico().trim(), ue);
            }
        }

        if (filasEntrada == null || filasEntrada.isEmpty()) {
            List<String> noMencionadasVacio = todasLasUesActivas.stream()
                    .map(u -> formatearUe(u.getNombreColegio(), u.getCodigoSieAcademico()))
                    .toList();
            return ValidacionReasignacionResponseDTO.builder()
                    .totalFilas(0)
                    .totalValidos(0)
                    .totalSinCambio(0)
                    .totalErrores(0)
                    .esValidoParaEjecutar(false)
                    .totalNoRecuperables(0)
                    .filasNoRecuperables(Collections.emptyList())
                    .totalUesNoMencionadas(noMencionadasVacio.size())
                    .uesNoMencionadas(noMencionadasVacio)
                    .filas(Collections.emptyList())
                    .build();
        }

        List<ReasignacionFilaDTO> filasValidadas = new ArrayList<>();

        // Paso 1: Mapeo y validaciones individuales por fila
        for (ReasignacionFilaDTO f : filasEntrada) {
            String sie = limpiarToken(f.getCodigoSie());
            String ci = limpiarToken(f.getCiDirectorNuevo());

            ReasignacionFilaDTO res = ReasignacionFilaDTO.builder()
                    .numeroFila(f.getNumeroFila())
                    .codigoSie(sie)
                    .ciDirectorNuevo(ci)
                    .build();

            if ("ERROR".equals(f.getEstadoValidacion()) && f.getMensaje() != null && !f.getMensaje().isBlank()) {
                res.setEstadoValidacion("ERROR");
                res.setMensaje(f.getMensaje());
                filasValidadas.add(res);
                continue;
            }

            if (sie.isBlank()) {
                res.setEstadoValidacion("ERROR");
                res.setMensaje("El código SIE de la Unidad Educativa es requerido.");
                filasValidadas.add(res);
                continue;
            }

            if (ci.isBlank()) {
                res.setEstadoValidacion("ERROR");
                res.setMensaje("La cédula de identidad del nuevo Director es requerida.");
                filasValidadas.add(res);
                continue;
            }

            // Buscar UE en el mapa en memoria de UEs activas (evita consultas N+1)
            Optional<UnidadEducativa> ueOpt = Optional.ofNullable(uePorSie.get(sie));
            if (ueOpt.isEmpty() && todasLasUesActivas.isEmpty()) {
                ueOpt = unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse(sie);
            }
            if (ueOpt.isEmpty()) {
                res.setEstadoValidacion("ERROR");
                res.setMotivoError("UE_NO_ENCONTRADA");
                res.setMensaje("Unidad Educativa no encontrada con código SIE: " + sie);
                if (!ci.isBlank()
                        && usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse(ci).isEmpty()
                        && !usuarioRepository.existsByCarnetIdentidad(ci)) {
                    res.setCiNoRegistrado(true);
                }
                filasValidadas.add(res);
                continue;
            }

            UnidadEducativa ue = ueOpt.get();
            if (ue.getIdUe() != null) {
                uePorId.putIfAbsent(ue.getIdUe(), ue);
            }
            res.setIdUe(ue.getIdUe());
            res.setNombreColegio(ue.getNombreColegio());
            res.setTurno(ue.getTurno());
            if (ue.getSieInfraestructura() != null) {
                res.setNombreEdificio(ue.getSieInfraestructura().getNombreEdificio());
            }

            // Director actual de la UE
            Usuario directorActual = null;
            if (ue.getUsuarioDirectorTitularActual() != null) {
                directorActual = usuarioRepository.findById(ue.getUsuarioDirectorTitularActual()).orElse(null);
            }
            if (directorActual != null) {
                res.setIdDirectorActual(directorActual.getIdUsuario());
                res.setCiDirectorActual(directorActual.getCarnetIdentidad());
                res.setNombreDirectorActual((directorActual.getNombres() + " " + directorActual.getApellidos()).trim());
            }

            // Buscar nuevo Director propuesto
            Optional<Usuario> nuevoDirOpt = usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse(ci);
            if (nuevoDirOpt.isEmpty()) {
                res.setEstadoValidacion("ERROR");
                if (usuarioRepository.existsByCarnetIdentidad(ci)) {
                    res.setCiNoRegistrado(false);
                    res.setMotivoError("DIRECTOR_INACTIVO");
                    res.setMensaje("El usuario con CI " + ci + " está dado de baja lógica; debe reactivarlo en Gestión de Usuarios.");
                } else {
                    res.setCiNoRegistrado(true);
                    res.setMotivoError("CI_NO_REGISTRADO");
                    res.setMensaje("Director no registrado; debe registrarse primero en Gestión de Usuarios");
                }
                filasValidadas.add(res);
                continue;
            }

            Usuario nuevoDir = nuevoDirOpt.get();
            if (nuevoDir.getRol() == null || nuevoDir.getRol() != 4) {
                res.setEstadoValidacion("ERROR");
                res.setCiNoRegistrado(false);
                res.setMotivoError("ROL_NO_DIRECTOR");
                res.setMensaje("El usuario (CI: " + ci + ") no tiene asignado el rol normativo de Director de Unidad Educativa (Rol 4).");
                filasValidadas.add(res);
                continue;
            }

            res.setIdDirectorNuevo(nuevoDir.getIdUsuario());
            res.setNombreDirectorNuevo((nuevoDir.getNombres() + " " + nuevoDir.getApellidos()).trim());

            // Comparar si es el mismo director titular actual (no cuenta como modificación efectiva)
            if (directorActual != null && Objects.equals(directorActual.getIdUsuario(), nuevoDir.getIdUsuario())) {
                res.setEstadoValidacion("SIN_CAMBIO");
                res.setMensaje("Ya es el titular actual (sin cambio)");
                res.setTotalActivosCustodioSaliente(0);
                res.setRequiereRelevo(false);
                filasValidadas.add(res);
                continue;
            }

            // Bloquear si la U.E. ya tiene un Relevo de Custodia abierto (PENDIENTE_FIRMA o EN_VALIDACION_UBM)
            if (relevoCustodiaRepository != null
                    && relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                            ue.getIdUe(), List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM"))) {
                res.setEstadoValidacion("ERROR");
                res.setMotivoError("RELEVO_ABIERTO");
                res.setMensaje("La Unidad Educativa " + formatearUe(ue.getNombreColegio(), ue.getCodigoSieAcademico())
                        + " tiene un Relevo de Custodia abierto pendiente de conclusión; debe concluirlo antes de reasignar.");
                filasValidadas.add(res);
                continue;
            }

            // Calcular activos en custodia del director saliente (si >0 generará relevo automático)
            if (directorActual != null) {
                long actCount = activoFijoRepository.contarActivosCustodioEnUe(directorActual.getIdUsuario(), ue.getIdUe());
                res.setTotalActivosCustodioSaliente(actCount);
                res.setRequiereRelevo(actCount > 0);
            } else {
                res.setTotalActivosCustodioSaliente(0);
                res.setRequiereRelevo(false);
            }

            res.setEstadoValidacion("VALIDO");
            filasValidadas.add(res);
        }

        // Paso 2A: Verificar UEs duplicadas en el lote (marcar TODAS las filas implicadas)
        Map<String, List<ReasignacionFilaDTO>> filasPorSie = new LinkedHashMap<>();
        for (ReasignacionFilaDTO f : filasValidadas) {
            if (f.getCodigoSie() != null && !f.getCodigoSie().isBlank()) {
                filasPorSie.computeIfAbsent(f.getCodigoSie(), k -> new ArrayList<>()).add(f);
            }
        }
        Set<ReasignacionFilaDTO> filasSieDuplicado = new HashSet<>();
        for (Map.Entry<String, List<ReasignacionFilaDTO>> entry : filasPorSie.entrySet()) {
            List<ReasignacionFilaDTO> grupo = entry.getValue();
            if (grupo.size() >= 2) {
                for (ReasignacionFilaDTO f : grupo) {
                    filasSieDuplicado.add(f);
                    f.setDuplicadoEnLote(true);
                    if (!"ERROR".equals(f.getEstadoValidacion())) {
                        f.setEstadoValidacion("ERROR");
                        f.setMensaje("La Unidad Educativa " + formatearUe(f.getNombreColegio(), f.getCodigoSie())
                                + " aparece duplicada en el lote.");
                    }
                }
            }
        }

        // Paso 2B: Verificar Directores propuestos duplicados en 2+ UEs del mismo lote (marcar TODAS las filas implicadas)
        Map<Integer, List<ReasignacionFilaDTO>> filasPorDirectorPropuesto = new LinkedHashMap<>();
        for (ReasignacionFilaDTO f : filasValidadas) {
            if (("VALIDO".equals(f.getEstadoValidacion()) || "SIN_CAMBIO".equals(f.getEstadoValidacion()))
                    && f.getIdDirectorNuevo() != null && f.getIdUe() != null) {
                filasPorDirectorPropuesto.computeIfAbsent(f.getIdDirectorNuevo(), k -> new ArrayList<>()).add(f);
            }
        }
        for (List<ReasignacionFilaDTO> grupo : filasPorDirectorPropuesto.values()) {
            if (grupo.size() >= 2) {
                for (ReasignacionFilaDTO f : grupo) {
                    List<String> otrosColegios = grupo.stream()
                            .filter(otro -> otro != f)
                            .map(otro -> formatearUe(otro.getNombreColegio(), otro.getCodigoSie()))
                            .toList();
                    f.setEstadoValidacion("ERROR");
                    f.setDuplicadoEnLote(true);
                    f.setColegiosConflicto(otrosColegios);
                    f.setMensaje("Director duplicado en el mismo lote (CI: " + f.getCiDirectorNuevo()
                            + "): también propuesto en " + String.join(", ", otrosColegios) + ".");
                }
            }
        }

        // Paso 2C: Evaluar disponibilidad y titularidad sobre el estado final consolidado en memoria
        Map<Integer, List<UnidadEducativa>> uesInicialesPorDirector = new HashMap<>();
        Map<Integer, Integer> titularFinalPorUe = new HashMap<>();
        for (UnidadEducativa ue : uePorId.values()) {
            titularFinalPorUe.put(ue.getIdUe(), ue.getUsuarioDirectorTitularActual());
            if (ue.getUsuarioDirectorTitularActual() != null) {
                uesInicialesPorDirector
                        .computeIfAbsent(ue.getUsuarioDirectorTitularActual(), k -> new ArrayList<>())
                        .add(ue);
            }
        }

        // Simular la aplicación de todas las filas válidas del lote completo
        for (ReasignacionFilaDTO f : filasValidadas) {
            if ("VALIDO".equals(f.getEstadoValidacion()) && f.getIdUe() != null) {
                titularFinalPorUe.put(f.getIdUe(), f.getIdDirectorNuevo());
            }
        }

        // Construir mapa inverso de titularidades finales: idDirector -> UEs que conservaría tras el lote
        Map<Integer, List<UnidadEducativa>> uesFinalesPorDirector = new HashMap<>();
        for (Map.Entry<Integer, Integer> entry : titularFinalPorUe.entrySet()) {
            Integer idUe = entry.getKey();
            Integer idDirFinal = entry.getValue();
            if (idDirFinal != null) {
                UnidadEducativa ue = uePorId.get(idUe);
                if (ue != null) {
                    uesFinalesPorDirector.computeIfAbsent(idDirFinal, k -> new ArrayList<>()).add(ue);
                }
            }
        }

        for (ReasignacionFilaDTO f : filasValidadas) {
            if (!"VALIDO".equals(f.getEstadoValidacion()) || f.getIdDirectorNuevo() == null || f.getIdUe() == null) {
                continue;
            }

            List<UnidadEducativa> uesPrevias = uesInicialesPorDirector
                    .getOrDefault(f.getIdDirectorNuevo(), Collections.emptyList())
                    .stream()
                    .filter(u -> !Objects.equals(u.getIdUe(), f.getIdUe()))
                    .toList();

            if (!uesPrevias.isEmpty()) {
                f.setTitularEnOtraUe(true);
                f.setColegioTitularActualNuevoDirector(uesPrevias.stream()
                        .map(u -> formatearUe(u.getNombreColegio(), u.getCodigoSieAcademico()))
                        .collect(Collectors.joining(", ")));
            }

            List<UnidadEducativa> uesConflictoFinal = uesFinalesPorDirector
                    .getOrDefault(f.getIdDirectorNuevo(), Collections.emptyList())
                    .stream()
                    .filter(u -> !Objects.equals(u.getIdUe(), f.getIdUe()))
                    .toList();

            if (!uesConflictoFinal.isEmpty()) {
                List<String> conflictos = uesConflictoFinal.stream()
                        .map(u -> formatearUe(u.getNombreColegio(), u.getCodigoSieAcademico()))
                        .toList();
                f.setEstadoValidacion("ERROR");
                f.setDuplicadoEnLote(true);
                f.setColegiosConflicto(conflictos);
                f.setMensaje("El director (CI: " + f.getCiDirectorNuevo() + ") ya es titular de "
                        + String.join(", ", conflictos)
                        + ", la cual no fue liberada en el mismo lote.");
            } else if (!uesPrevias.isEmpty()) {
                f.setEsCambioCruzado(true);
            }
        }

        int totalValidos = 0;
        int totalSinCambio = 0;
        int totalErrores = 0;
        List<ReasignacionFilaDTO> filasNoRecuperables = new ArrayList<>();
        Set<Integer> idsUeMencionadas = new HashSet<>();

        for (ReasignacionFilaDTO f : filasValidadas) {
            if (f.getIdUe() != null) {
                idsUeMencionadas.add(f.getIdUe());
            }
            if ("VALIDO".equals(f.getEstadoValidacion())) {
                totalValidos++;
            } else if ("SIN_CAMBIO".equals(f.getEstadoValidacion())) {
                totalSinCambio++;
            } else {
                totalErrores++;
                if (f.getIdUe() == null || f.getIdDirectorNuevo() == null || filasSieDuplicado.contains(f)) {
                    filasNoRecuperables.add(f);
                }
            }
        }

        List<String> uesNoMencionadas = todasLasUesActivas.stream()
                .filter(u -> u.getIdUe() != null && !idsUeMencionadas.contains(u.getIdUe()))
                .map(u -> formatearUe(u.getNombreColegio(), u.getCodigoSieAcademico()))
                .toList();

        // Exigir 0 errores y al menos 1 cambio efectivo (SIN_CAMBIO no cuenta como modificación efectiva)
        boolean esValidoParaEjecutar = (totalErrores == 0 && totalValidos > 0);

        return ValidacionReasignacionResponseDTO.builder()
                .totalFilas(filasValidadas.size())
                .totalValidos(totalValidos)
                .totalSinCambio(totalSinCambio)
                .totalErrores(totalErrores)
                .esValidoParaEjecutar(esValidoParaEjecutar)
                .totalNoRecuperables(filasNoRecuperables.size())
                .filasNoRecuperables(filasNoRecuperables)
                .totalUesNoMencionadas(uesNoMencionadas.size())
                .uesNoMencionadas(uesNoMencionadas)
                .filas(filasValidadas)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EjecutarReasignacionResponseDTO ejecutarReasignacion(EjecutarReasignacionRequestDTO dto, Integer idUsuarioUbm) {
        log.info("Iniciando ejecución de reasignación de directores por operador UBM ID: {}", idUsuarioUbm);
        if (dto == null || dto.getFilas() == null || dto.getFilas().isEmpty()) {
            throw new IllegalArgumentException("Debe proporcionar las filas a reasignar.");
        }

        Usuario ubm = usuarioRepository.findById(idUsuarioUbm)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + idUsuarioUbm));

        if (Boolean.TRUE.equals(ubm.getMarcaBaja()) || ubm.getRol() == null || ubm.getRol() != 1) {
            throw new SecurityException("Operación no autorizada: Solo un Administrador UBM (Rol 1) activo tiene autorización para reasignar directores.");
        }

        // 1. Validar el lote completo nuevamente
        ValidacionReasignacionResponseDTO validacion = validarMasivo(dto.getFilas());
        if (!validacion.isEsValidoParaEjecutar()) {
            String errorMsg;
            if (validacion.getTotalErrores() == 0 && validacion.getTotalValidos() == 0) {
                errorMsg = "No existen cambios efectivos de titularidad para ejecutar (todas las filas corresponden al titular actual).";
            } else {
                errorMsg = validacion.getFilas().stream()
                        .filter(f -> "ERROR".equals(f.getEstadoValidacion()))
                        .map(f -> f.getCodigoSie() + ": " + f.getMensaje())
                        .findFirst()
                        .orElse("El lote contiene inconsistencias que impiden su ejecución.");
            }
            log.warn("Reasignación rechazada: {}", errorMsg);
            throw new IllegalArgumentException("No se puede ejecutar la reasignación: " + errorMsg);
        }

        int gestion = (dto.getGestion() != null && dto.getGestion() > 0) ? dto.getGestion() : Year.now().getValue();
        String tipoAsignacion = (dto.getTipoAsignacion() != null && !dto.getTipoAsignacion().isBlank())
                ? dto.getTipoAsignacion() : "MASIVA_ARCHIVO";

        List<ReasignacionFilaDTO> validos = validacion.getFilas().stream()
                .filter(f -> "VALIDO".equals(f.getEstadoValidacion()))
                .toList();

        // 2. Desvincular temporalmente la titularidad en las UEs modificadas para permitir cambios cruzados sin colisión
        for (ReasignacionFilaDTO f : validos) {
            UnidadEducativa ue = unidadEducativaRepository.findById(f.getIdUe())
                    .orElseThrow(() -> new IllegalStateException("UE no encontrada: " + f.getIdUe()));
            ue.setUsuarioDirectorTitularActual(null);
            unidadEducativaRepository.save(ue);
        }
        unidadEducativaRepository.flush();

        int reasignados = 0;
        int relevosCreados = 0;
        int sinRelevo = 0;
        Integer ultimaAsignacionId = null;
        List<String> detalleResumen = new ArrayList<>();
        LocalDateTime ahora = LocalDateTime.now();

        // 3. Asignar los nuevos directores
        for (ReasignacionFilaDTO f : validos) {
            UnidadEducativa ue = unidadEducativaRepository.findById(f.getIdUe())
                    .orElseThrow(() -> new IllegalStateException("UE no encontrada: " + f.getIdUe()));
            Usuario entrante = usuarioRepository.findById(f.getIdDirectorNuevo())
                    .orElseThrow(() -> new IllegalStateException("Director nuevo no encontrado: " + f.getIdDirectorNuevo()));
            Usuario saliente = f.getIdDirectorActual() != null
                    ? usuarioRepository.findById(f.getIdDirectorActual()).orElse(null)
                    : null;

            // Actualizar titular en UE
            ue.setUsuarioDirectorTitularActual(entrante.getIdUsuario());
            ue.setFechaModificacion(ahora);
            ue.setUsuarioModificacion(idUsuarioUbm);
            unidadEducativaRepository.save(ue);

            // Actualizar id_ue del entrante
            entrante.setUnidadEducativa(ue);
            entrante.setFechaModificacion(ahora);
            entrante.setUsuarioModificacion(idUsuarioUbm);
            usuarioRepository.save(entrante);

            // Consistencia con Designación Individual: solo desvincular id_ue del saliente cuando NO tiene activos
            // en custodia (0 activos) y no asume como entrante en otra U.E. del mismo lote.
            if (saliente != null
                    && !f.isRequiereRelevo()
                    && Objects.equals(saliente.getUnidadEducativa() != null ? saliente.getUnidadEducativa().getIdUe() : null, ue.getIdUe())) {
                boolean salienteEsEntranteEnOtro = validos.stream().anyMatch(v -> Objects.equals(v.getIdDirectorNuevo(), saliente.getIdUsuario()));
                if (!salienteEsEntranteEnOtro) {
                    saliente.setUnidadEducativa(null);
                    saliente.setFechaModificacion(ahora);
                    saliente.setUsuarioModificacion(idUsuarioUbm);
                    usuarioRepository.save(saliente);
                }
            }

            // Determinar si corresponde Relevo de Custodia automático
            RelevoCustodia relevoGuardado = null;
            String obsDetalle;

            if (saliente != null && f.isRequiereRelevo()) {
                SieInfraestructura infra = ue.getSieInfraestructura();
                boolean esResp = (infra != null && infra.getUeResponsable() != null
                        && Objects.equals(infra.getUeResponsable().getIdUe(), ue.getIdUe()));
                int tipoAlcance = esResp ? 3 : 1;

                RelevoCustodia relevo = RelevoCustodia.builder()
                        .unidadEducativa(ue)
                        .directorSaliente(saliente)
                        .directorEntrante(entrante)
                        .estadoRelevo("PENDIENTE_FIRMA")
                        .tipoAlcance(tipoAlcance)
                        .fechaInicioProceso(ahora)
                        .fechaLimiteEstimada(ahora.plusDays(90))
                        .build();

                relevoGuardado = relevoCustodiaRepository.save(relevo);
                relevosCreados++;
                obsDetalle = "Reasignación formal con apertura automática de Relevo de Custodia #" + relevoGuardado.getIdRelevo()
                        + " (" + f.getTotalActivosCustodioSaliente() + " activos pendientes de entrega).";
            } else {
                sinRelevo++;
                obsDetalle = "Reasignación directa sin relevo (el director saliente no registra activos bajo su custodia en esta UE).";
            }

            // Registrar en historial_asignacion_directores
            HistorialAsignacionDirector hist = HistorialAsignacionDirector.builder()
                    .unidadEducativa(ue)
                    .directorSaliente(saliente)
                    .directorEntrante(entrante)
                    .usuarioUbm(ubm)
                    .fechaAsignacion(ahora)
                    .gestion(gestion)
                    .tipoAsignacion(tipoAsignacion)
                    .relevoGenerado(relevoGuardado)
                    .observaciones(obsDetalle)
                    .build();

            HistorialAsignacionDirector histGuardado = historialAsignacionDirectorRepository.save(hist);
            if (histGuardado != null && histGuardado.getIdAsignacion() != null) {
                ultimaAsignacionId = histGuardado.getIdAsignacion();
            }

            String nomEntrante = ((entrante.getNombres() != null ? entrante.getNombres() : "") + " "
                    + (entrante.getApellidos() != null ? entrante.getApellidos() : "")).trim();
            detalleResumen.add(formatearUe(ue.getNombreColegio(), ue.getCodigoSieAcademico()) + " -> " + nomEntrante);

            // Notificar a Director Entrante y Saliente
            if (notificacionService != null) {
                try {
                    notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                            .usuarioDestino(entrante.getIdUsuario())
                            .tipoNotificacion(2)
                            .tituloAlerta("Designación como Director Titular")
                            .mensajeAlerta("Ha sido designado(a) como Director Titular de "
                                    + formatearUe(ue.getNombreColegio(), ue.getCodigoSieAcademico()) + "."
                                    + (relevoGuardado != null
                                            ? " Se generó el Relevo de Custodia #" + relevoGuardado.getIdRelevo()
                                              + " pendiente de entrega-recepción formal."
                                            : " Sin relevo de custodia pendiente."))
                            .build());
                } catch (Exception exNot) {
                    log.warn("No se pudo notificar al director entrante ID {}: {}", entrante.getIdUsuario(), exNot.getMessage());
                }
                if (saliente != null) {
                    try {
                        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                .usuarioDestino(saliente.getIdUsuario())
                                .tipoNotificacion(2)
                                .tituloAlerta("Reasignación Directiva — Entrega de Custodia")
                                .mensajeAlerta("Se registró su relevo en "
                                        + formatearUe(ue.getNombreColegio(), ue.getCodigoSieAcademico())
                                        + " a favor de " + nomEntrante + "."
                                        + (relevoGuardado != null
                                                ? " Dispone de 90 días para concluir el Relevo de Custodia #"
                                                  + relevoGuardado.getIdRelevo() + " (" + f.getTotalActivosCustodioSaliente() + " activos)."
                                                : " No registra activos pendientes de entrega."))
                                .build());
                    } catch (Exception exNot) {
                        log.warn("No se pudo notificar al director saliente ID {}: {}", saliente.getIdUsuario(), exNot.getMessage());
                    }
                }
            }

            reasignados++;
        }

        // 4. Registro en Bitácora de Auditoría
        int totalSinCambio = (int) validacion.getFilas().stream().filter(f -> "SIN_CAMBIO".equals(f.getEstadoValidacion())).count();
        String resumenUes = detalleResumen.size() <= 5
                ? String.join("; ", detalleResumen)
                : String.join("; ", detalleResumen.subList(0, 5)) + " (y " + (detalleResumen.size() - 5) + " más)";
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(idUsuarioUbm)
                .accionRealizada("REASIGNACION_MASIVA_DIRECTORES")
                .tablaAfectada("historial_asignacion_directores")
                .idRegistroAfectado(ultimaAsignacionId)
                .detalleCambio("Reasignación masiva de directores (Gestión " + gestion + "): " + reasignados
                        + " U.E. actualizadas, " + relevosCreados + " relevos abiertos, "
                        + totalSinCambio + " ratificadas. Detalle: " + resumenUes)
                .ipOrigen("127.0.0.1")
                .build());

        String msg;
        if (reasignados == 0 && totalSinCambio > 0) {
            msg = String.format("Se procesaron %d directores ratificados exitosamente sin cambios de titularidad ni relevos pendientes.", totalSinCambio);
        } else {
            msg = String.format("Se reasignaron %d directores exitosamente (%d relevos de custodia iniciados, %d reasignaciones directas%s).",
                    reasignados, relevosCreados, sinRelevo,
                    totalSinCambio > 0 ? ", " + totalSinCambio + " ratificados sin cambio" : "");
        }
        log.info(msg);

        return EjecutarReasignacionResponseDTO.builder()
                .totalReasignados(reasignados)
                .totalRelevosCreados(relevosCreados)
                .totalSinRelevo(sinRelevo)
                .mensaje(msg)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HistorialAsignacionDTO> listarHistorial() {
        log.info("Listando historial de reasignaciones directivas");
        return historialAsignacionDirectorRepository.findAllByOrderByFechaAsignacionDesc()
                .stream()
                .map(h -> HistorialAsignacionDTO.builder()
                        .idAsignacion(h.getIdAsignacion())
                        .idUe(h.getUnidadEducativa() != null ? h.getUnidadEducativa().getIdUe() : null)
                        .nombreColegio(h.getUnidadEducativa() != null ? h.getUnidadEducativa().getNombreColegio() : null)
                        .codigoSie(h.getUnidadEducativa() != null ? h.getUnidadEducativa().getCodigoSieAcademico() : null)
                        .idDirectorSaliente(h.getDirectorSaliente() != null ? h.getDirectorSaliente().getIdUsuario() : null)
                        .nombreDirectorSaliente(h.getDirectorSaliente() != null ? (h.getDirectorSaliente().getNombres() + " " + h.getDirectorSaliente().getApellidos()).trim() : "Vacante")
                        .ciDirectorSaliente(h.getDirectorSaliente() != null ? h.getDirectorSaliente().getCarnetIdentidad() : "—")
                        .idDirectorEntrante(h.getDirectorEntrante() != null ? h.getDirectorEntrante().getIdUsuario() : null)
                        .nombreDirectorEntrante(h.getDirectorEntrante() != null ? (h.getDirectorEntrante().getNombres() + " " + h.getDirectorEntrante().getApellidos()).trim() : null)
                        .ciDirectorEntrante(h.getDirectorEntrante() != null ? h.getDirectorEntrante().getCarnetIdentidad() : null)
                        .idUsuarioUbm(h.getUsuarioUbm() != null ? h.getUsuarioUbm().getIdUsuario() : null)
                        .nombreUsuarioUbm(h.getUsuarioUbm() != null ? (h.getUsuarioUbm().getNombres() + " " + h.getUsuarioUbm().getApellidos()).trim() : "UBM")
                        .fechaAsignacion(h.getFechaAsignacion())
                        .gestion(h.getGestion())
                        .tipoAsignacion(h.getTipoAsignacion())
                        .idRelevoGenerado(h.getRelevoGenerado() != null ? h.getRelevoGenerado().getIdRelevo() : null)
                        .estadoRelevo(h.getRelevoGenerado() != null ? h.getRelevoGenerado().getEstadoRelevo() : "SIN_RELEVO")
                        .observaciones(h.getObservaciones())
                        .build())
                .toList();
    }
}
