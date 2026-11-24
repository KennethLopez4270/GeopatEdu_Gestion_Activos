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
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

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
            boolean primera = true;
            while ((linea = reader.readLine()) != null) {
                linea = linea.trim();
                if (linea.isBlank()) continue;
                if (primera) {
                    primera = false;
                    if (linea.toLowerCase().contains("sie") || linea.toLowerCase().contains("codigo")) {
                        continue;
                    }
                }

                String[] partes = linea.contains(";") ? linea.split(";") : linea.split(",");
                if (partes.length < 2) continue;

                String sie = partes[0].trim().replace("\"", "");
                String ci = partes[1].trim().replace("\"", "");
                if (sie.endsWith(".0")) sie = sie.substring(0, sie.length() - 2);
                if (ci.endsWith(".0")) ci = ci.substring(0, ci.length() - 2);

                if (!sie.isBlank() && !ci.isBlank()) {
                    filas.add(ReasignacionFilaDTO.builder()
                            .codigoSie(sie)
                            .ciDirectorNuevo(ci)
                            .build());
                }
            }
        }
        return filas;
    }

    private List<ReasignacionFilaDTO> parsearExcel(MultipartFile archivo) throws Exception {
        List<ReasignacionFilaDTO> filas = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (Workbook workbook = WorkbookFactory.create(archivo.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            boolean primera = true;
            for (Row row : sheet) {
                if (primera) {
                    primera = false;
                    continue;
                }
                Cell cSie = row.getCell(0);
                Cell cCi = row.getCell(1);
                if (cSie == null || cCi == null) continue;

                String sie = extraerValorCelda(cSie, formatter);
                String ci = extraerValorCelda(cCi, formatter);

                if (!sie.isBlank() && !ci.isBlank()) {
                    filas.add(ReasignacionFilaDTO.builder()
                            .codigoSie(sie)
                            .ciDirectorNuevo(ci)
                            .build());
                }
            }
        }
        return filas;
    }

    private String extraerValorCelda(Cell cell, DataFormatter formatter) {
        if (cell == null) return "";
        String val = formatter.formatCellValue(cell);
        if (val == null) return "";
        val = val.trim().replace("\"", "");
        if (val.endsWith(".0")) {
            val = val.substring(0, val.length() - 2);
        }
        return val;
    }

    @Override
    @Transactional(readOnly = true)
    public ValidacionReasignacionResponseDTO validarMasivo(List<ReasignacionFilaDTO> filasEntrada) {
        if (filasEntrada == null || filasEntrada.isEmpty()) {
            return ValidacionReasignacionResponseDTO.builder()
                    .totalFilas(0)
                    .totalValidos(0)
                    .totalSinCambio(0)
                    .totalErrores(0)
                    .esValidoParaEjecutar(false)
                    .filas(Collections.emptyList())
                    .build();
        }

        List<ReasignacionFilaDTO> filasValidadas = new ArrayList<>();

        // Paso 1: Mapeo y validaciones individuales
        for (ReasignacionFilaDTO f : filasEntrada) {
            String sie = f.getCodigoSie() != null ? f.getCodigoSie().trim().replace("\"", "") : "";
            if (sie.endsWith(".0")) sie = sie.substring(0, sie.length() - 2);
            String ci = f.getCiDirectorNuevo() != null ? f.getCiDirectorNuevo().trim().replace("\"", "") : "";
            if (ci.endsWith(".0")) ci = ci.substring(0, ci.length() - 2);

            ReasignacionFilaDTO res = ReasignacionFilaDTO.builder()
                    .codigoSie(sie)
                    .ciDirectorNuevo(ci)
                    .build();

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

            // Buscar UE
            Optional<UnidadEducativa> ueOpt = unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse(sie);
            if (ueOpt.isEmpty()) {
                res.setEstadoValidacion("ERROR");
                res.setMensaje("Unidad Educativa no encontrada con código SIE: " + sie);
                filasValidadas.add(res);
                continue;
            }

            UnidadEducativa ue = ueOpt.get();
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
                res.setMensaje("Director no registrado; debe registrarse primero en Gestión de Usuarios");
                filasValidadas.add(res);
                continue;
            }

            Usuario nuevoDir = nuevoDirOpt.get();
            if (nuevoDir.getRol() == null || nuevoDir.getRol() != 4) {
                res.setEstadoValidacion("ERROR");
                res.setMensaje("El usuario (CI: " + ci + ") no tiene asignado el rol normativo de Director de Unidad Educativa (Rol 4).");
                filasValidadas.add(res);
                continue;
            }

            res.setIdDirectorNuevo(nuevoDir.getIdUsuario());
            res.setNombreDirectorNuevo((nuevoDir.getNombres() + " " + nuevoDir.getApellidos()).trim());

            // Comparar si es el mismo (Ratificación de Director en la misma UE)
            if (directorActual != null && Objects.equals(directorActual.getIdUsuario(), nuevoDir.getIdUsuario())) {
                res.setEstadoValidacion("SIN_CAMBIO");
                res.setMensaje("Director ratificado en la misma Unidad Educativa.");
                res.setTotalActivosCustodioSaliente(0);
                res.setRequiereRelevo(false);
                filasValidadas.add(res);
                continue;
            }

            // Calcular activos a custodia del saliente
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

        // Paso 2: Validaciones de consistencia cruzada en el lote
        // A. Verificar UEs duplicadas en el lote
        Set<String> uesVistas = new HashSet<>();
        for (ReasignacionFilaDTO f : filasValidadas) {
            if (f.getCodigoSie() != null && !f.getCodigoSie().isBlank()) {
                if (!uesVistas.add(f.getCodigoSie())) {
                    f.setEstadoValidacion("ERROR");
                    f.setMensaje("La Unidad Educativa (SIE: " + f.getCodigoSie() + ") aparece duplicada en el lote.");
                }
            }
        }

        // B. Verificar Directores propuestos duplicados en el lote
        Map<String, String> dirVisto = new HashMap<>();
        for (ReasignacionFilaDTO f : filasValidadas) {
            if (("VALIDO".equals(f.getEstadoValidacion()) || "SIN_CAMBIO".equals(f.getEstadoValidacion())) && f.getCiDirectorNuevo() != null) {
                if (dirVisto.containsKey(f.getCiDirectorNuevo())) {
                    f.setEstadoValidacion("ERROR");
                    f.setMensaje("El director propuesto (CI: " + f.getCiDirectorNuevo() + ") fue asignado a múltiples colegios en el mismo lote.");
                } else {
                    dirVisto.put(f.getCiDirectorNuevo(), f.getCodigoSie());
                }
            }
        }

        // C. Verificar si el director propuesto ya es titular en otra UE fuera del lote
        Set<String> siesEnLoteModificados = new HashSet<>();
        for (ReasignacionFilaDTO f : filasValidadas) {
            if ("VALIDO".equals(f.getEstadoValidacion())) {
                siesEnLoteModificados.add(f.getCodigoSie());
            }
        }

        for (ReasignacionFilaDTO f : filasValidadas) {
            if (!"VALIDO".equals(f.getEstadoValidacion()) || f.getIdDirectorNuevo() == null) continue;

            Optional<UnidadEducativa> ueTitularPreviaOpt = unidadEducativaRepository
                    .findByUsuarioDirectorTitularActualAndMarcaBajaFalse(f.getIdDirectorNuevo());

            if (ueTitularPreviaOpt.isPresent()) {
                UnidadEducativa uePrevia = ueTitularPreviaOpt.get();
                if (!Objects.equals(uePrevia.getIdUe(), f.getIdUe())) {
                    f.setTitularEnOtraUe(true);
                    f.setColegioTitularActualNuevoDirector(uePrevia.getNombreColegio() + " (SIE: " + uePrevia.getCodigoSieAcademico() + ")");

                    // Si la UE previa está en el lote para asignarle otro director, es cambio cruzado válido
                    if (siesEnLoteModificados.contains(uePrevia.getCodigoSieAcademico())) {
                        f.setEsCambioCruzado(true);
                    } else {
                        // Si la UE previa NO está en el lote, viola la titularidad única sin reemplazo
                        f.setEstadoValidacion("ERROR");
                        f.setMensaje("El director (CI: " + f.getCiDirectorNuevo() + ") actualmente es titular de '"
                                + uePrevia.getNombreColegio() + "' (SIE: " + uePrevia.getCodigoSieAcademico()
                                + "), la cual no fue incluida en el lote para designarle un sustituto.");
                    }
                }
            }
        }

        int totalValidos = 0;
        int totalSinCambio = 0;
        int totalErrores = 0;

        for (ReasignacionFilaDTO f : filasValidadas) {
            if ("VALIDO".equals(f.getEstadoValidacion())) totalValidos++;
            else if ("SIN_CAMBIO".equals(f.getEstadoValidacion())) totalSinCambio++;
            else totalErrores++;
        }

        // Es válido para ejecutar si no hay errores y al menos hay 1 fila procesable (sea cambio válido o ratificación)
        boolean esValidoParaEjecutar = (totalErrores == 0 && (totalValidos > 0 || totalSinCambio > 0));

        return ValidacionReasignacionResponseDTO.builder()
                .totalFilas(filasValidadas.size())
                .totalValidos(totalValidos)
                .totalSinCambio(totalSinCambio)
                .totalErrores(totalErrores)
                .esValidoParaEjecutar(esValidoParaEjecutar)
                .filas(filasValidadas)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EjecutarReasignacionResponseDTO ejecutarReasignacion(EjecutarReasignacionRequestDTO dto, Integer idUsuarioUbm) {
        log.info("Iniciando ejecución de reasignación de directores por operador DME ID: {}", idUsuarioUbm);
        if (dto == null || dto.getFilas() == null || dto.getFilas().isEmpty()) {
            throw new IllegalArgumentException("Debe proporcionar las filas a reasignar.");
        }

        Usuario dme = usuarioRepository.findById(idUsuarioUbm)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + idUsuarioUbm));

        if (dme.getRol() == null || dme.getRol() != 3) {
            throw new SecurityException("Operación no autorizada: Solo el Director de Mantenimiento Edilicio - DME (Rol 3) tiene autorización para reasignar directores.");
        }

        // 1. Validar el lote completo nuevamente
        ValidacionReasignacionResponseDTO validacion = validarMasivo(dto.getFilas());
        if (!validacion.isEsValidoParaEjecutar()) {
            String errorMsg = validacion.getFilas().stream()
                    .filter(f -> "ERROR".equals(f.getEstadoValidacion()))
                    .map(f -> f.getCodigoSie() + ": " + f.getMensaje())
                    .findFirst()
                    .orElse("El lote contiene inconsistencias que impiden su ejecución.");
            log.warn("Reasignación rechazada: {}", errorMsg);
            throw new IllegalArgumentException("No se puede ejecutar la reasignación: " + errorMsg);
        }

        int gestion = (dto.getGestion() != null && dto.getGestion() > 0) ? dto.getGestion() : 2026;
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

            // Si el saliente no está asignado a otra escuela en este mismo lote, desvincular id_ue
            if (saliente != null && Objects.equals(saliente.getUnidadEducativa() != null ? saliente.getUnidadEducativa().getIdUe() : null, ue.getIdUe())) {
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
                // Generar Relevo de Custodia en PENDIENTE_FIRMA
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
                    .usuarioUbm(dme)
                    .fechaAsignacion(ahora)
                    .gestion(gestion)
                    .tipoAsignacion(tipoAsignacion)
                    .relevoGenerado(relevoGuardado)
                    .observaciones(obsDetalle)
                    .build();

            historialAsignacionDirectorRepository.save(hist);
            reasignados++;
        }

        // 4. Registro en Bitácora de Auditoría
        int totalSinCambio = (int) validacion.getFilas().stream().filter(f -> "SIN_CAMBIO".equals(f.getEstadoValidacion())).count();
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(idUsuarioUbm)
                .accionRealizada("REASIGNACION_MASIVA_DIRECTORES")
                .detalleCambio("Reasignación masiva de directores procesada: " + reasignados
                        + " unidades educativas actualizadas, " + relevosCreados + " relevos iniciados, "
                        + totalSinCambio + " ratificados.")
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
