package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.inventario.dto.EvaluacionIncorporacionDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudIncorporacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudIncorporacionDTO;

import java.util.List;

public interface IncorporacionService {

    SolicitudIncorporacionDTO crearSolicitudIncorporacion(SolicitudIncorporacionCreateDTO dto);

    SolicitudIncorporacionDTO evaluarSolicitudUbm(Integer idSolicitudInc, EvaluacionIncorporacionDTO dto);

    List<SolicitudIncorporacionDTO> listarPorEstado(Integer estadoTramite);

    List<SolicitudIncorporacionDTO> listarPorUnidadEducativa(Integer idUe);

    List<SolicitudIncorporacionDTO> listarTodas();

    List<SolicitudIncorporacionDTO> listarPorUsuarioDirector(Integer idUsuario);

    byte[] obtenerDocumentoRespaldo(Integer idSolicitudInc);

    byte[] generarPdfActaOficial(Integer idSolicitudInc);

    /**
     * Genera el correlativo anual único de 5 dígitos para el Acta Oficial de Incorporación.
     * Formato: ACTA-INC-{YYYY}-{00001..99999}
     *
     * @param anio Gestión anual
     * @return Código correlativo generado
     */
    default String generarCorrelativoActaIncorporacionAnual(int anio) {
        return String.format("ACTA-INC-%d-00001", anio);
    }
}

