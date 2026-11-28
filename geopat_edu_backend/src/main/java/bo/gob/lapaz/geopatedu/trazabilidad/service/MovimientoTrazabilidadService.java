package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.trazabilidad.dto.HistorialMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.IniciarRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.InspeccionGpsCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ReasignacionMasivaUbmDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.RelevoCustodiaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ReporteDanoCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionBajaUbmDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.SolicitudBajaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TrasladoAmbienteCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TraspasoCustodiaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.VistoBuenoDirectorDTO;

import java.util.List;

public interface MovimientoTrazabilidadService {

    HistorialMovimientoDTO registrarInspeccionInSitu(InspeccionGpsCreateDTO dto);

    HistorialMovimientoDTO solicitarTrasladoAmbiente(TrasladoAmbienteCreateDTO dto);

    List<HistorialMovimientoDTO> iniciarTraspasoCustodia(TraspasoCustodiaCreateDTO dto);

    int ejecutarReasignacionMasivaUbm(ReasignacionMasivaUbmDTO dto);

    HistorialMovimientoDTO solicitarBajaActivo(SolicitudBajaCreateDTO dto);

    HistorialMovimientoDTO procesarAutorizacionMovimiento(Integer idMovimiento, ResolucionMovimientoDTO dto);

    byte[] obtenerDocumentoSelladoMovimiento(Integer idMovimiento);

    default byte[] obtenerActaFirmadaRelevo(Integer idRelevoOMovimiento, Integer idUsuarioSolicitante) {
        return obtenerDocumentoSelladoMovimiento(idRelevoOMovimiento);
    }

    List<HistorialMovimientoDTO> obtenerLineaTiempoActivo(Integer idActivo);

    List<HistorialMovimientoDTO> listarMovimientosPorUnidadEducativa(Integer idUe);

    List<RelevoCustodiaDTO> listarRelevosCustodia();

    RelevoCustodiaDTO iniciarRelevoCustodia(IniciarRelevoDTO dto);

    byte[] generarActaConformidadPdfRelevo(Integer idMovimiento);

    RelevoCustodiaDTO subirActaFirmadaRelevo(Integer idMovimiento, byte[] bytesFirmados);

    default RelevoCustodiaDTO subirActaFirmadaRelevo(Integer idMovimiento, byte[] bytesFirmados, Integer idUsuarioOperador) {
        return subirActaFirmadaRelevo(idMovimiento, bytesFirmados);
    }

    RelevoCustodiaDTO resolverRelevoUbm(Integer idMovimiento, ResolucionRelevoDTO dto);

    List<HistorialMovimientoDTO> listarTramitesBajas(Integer idUe);

    HistorialMovimientoDTO reportarDanoActivo(ReporteDanoCreateDTO dto);

    HistorialMovimientoDTO procesarVistoBuenoDirector(Integer idMovimiento, VistoBuenoDirectorDTO dto);

    HistorialMovimientoDTO resolverBajaUbm(Integer idMovimiento, ResolucionBajaUbmDTO dto);

    default HistorialMovimientoDTO subirActaBajaDirector(Integer idMovimiento, Integer idUsuarioOperador, byte[] archivoPdf) {
        throw new UnsupportedOperationException("Subida de acta de baja firmada por Director no implementada");
    }

    default HistorialMovimientoDTO finalizarBajaContrafirmaUbm(
            Integer idMovimiento, Integer idUsuarioUbm, String accion, String motivoObservacion, byte[] archivoPdfContrafirmado) {
        throw new UnsupportedOperationException("Contrafirma final UBM de baja no implementada");
    }

    default byte[] descargarActaSelladaBaja(Integer idMovimiento, Integer idUsuarioSolicitante) {
        throw new UnsupportedOperationException("Descarga de acta sellada de baja no implementada");
    }

    HistorialMovimientoDTO adjuntarOReemplazarExpedientePdf(Integer idMovimiento, Integer idUsuario, byte[] bytesPdf, String nombreArchivo);

    byte[] descargarExpedientePdf(Integer idMovimiento, Integer idUsuarioSolicitante);

    default String obtenerNombreExpedientePdf(Integer idMovimiento) {
        return "expediente_baja_" + idMovimiento + ".pdf";
    }

    default byte[] generarActaOficialBajaPdf(Integer idMovimiento) {
        throw new UnsupportedOperationException("Generación de Acta Oficial de Baja no implementada");
    }

    HistorialMovimientoDTO registrarInspeccionAula(bo.gob.lapaz.geopatedu.trazabilidad.dto.InspeccionAulaRequestDTO dto);

    List<HistorialMovimientoDTO> listarInspecciones(Integer idUe);

    bo.gob.lapaz.geopatedu.trazabilidad.dto.VerificacionUuidDTO verificarUuidCriptografico(String uuid);

    List<bo.gob.lapaz.geopatedu.trazabilidad.dto.UuidRecienteDTO> listarUuidsRecientes();

    bo.gob.lapaz.geopatedu.trazabilidad.dto.ContextoJurisdiccionDirectivaDTO obtenerContextoJurisdiccionDirectiva(Integer idUsuario);

    List<bo.gob.lapaz.geopatedu.trazabilidad.dto.MonitoreoPlazoRelevoDTO> monitorearPlazosRelevos();
}

