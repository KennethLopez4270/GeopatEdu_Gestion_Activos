package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.trazabilidad.dto.DocumentoAdjuntoDTO;

import java.util.List;

public interface DocumentoAdjuntoService {

    record DescargaAdjuntoResult(byte[] bytes, String nombreArchivo, String contentType) {}

    record ArchivoEntrada(byte[] bytes, String nombreArchivo, String tipoDocumento, String descripcion) {}

    List<DocumentoAdjuntoDTO> listarAdjuntosBaja(Integer idMovimiento, Integer idUsuarioOperador);

    DocumentoAdjuntoDTO subirAdjuntoBaja(
            Integer idMovimiento,
            byte[] bytes,
            String nombreArchivo,
            String tipoDocumento,
            String descripcion,
            Integer idUsuarioOperador);

    List<DocumentoAdjuntoDTO> subirAdjuntosBajaLote(
            Integer idMovimiento,
            List<ArchivoEntrada> archivos,
            Integer idUsuarioOperador);

    DescargaAdjuntoResult descargarAdjuntoBaja(Integer idMovimiento, Long idAdjunto, Integer idUsuarioOperador);

    void eliminarAdjuntoBaja(Integer idMovimiento, Long idAdjunto, Integer idUsuarioOperador);

    List<DocumentoAdjuntoDTO> listarAdjuntosIncorporacion(Integer idSolicitudInc, Integer idUsuarioOperador);

    DocumentoAdjuntoDTO subirAdjuntoIncorporacion(
            Integer idSolicitudInc,
            byte[] bytes,
            String nombreArchivo,
            String tipoDocumento,
            String descripcion,
            Integer idUsuarioOperador);

    List<DocumentoAdjuntoDTO> subirAdjuntosIncorporacionLote(
            Integer idSolicitudInc,
            List<ArchivoEntrada> archivos,
            Integer idUsuarioOperador);

    DescargaAdjuntoResult descargarAdjuntoIncorporacion(Integer idSolicitudInc, Long idAdjunto, Integer idUsuarioOperador);

    void eliminarAdjuntoIncorporacion(Integer idSolicitudInc, Long idAdjunto, Integer idUsuarioOperador);
}
