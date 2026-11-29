package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.trazabilidad.dto.TransferenciaCustodiaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TransferenciaCustodiaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ValidarRespaldoTransferenciaDTO;

import java.util.List;

public interface TransferenciaCustodiaService {

    TransferenciaCustodiaDTO crearTransferencia(TransferenciaCustodiaCreateDTO dto, Integer idUsuarioOperador);

    List<TransferenciaCustodiaDTO> listarTransferencias(String estadoActa, Integer idUe, String busqueda, Integer idUsuarioOperador);

    TransferenciaCustodiaDTO obtenerDetalle(Integer idTransferencia, Integer idUsuarioOperador);

    byte[] generarActaPdf(Integer idTransferencia, Integer idUsuarioOperador);

    TransferenciaCustodiaDTO subirActaFirmada(Integer idTransferencia, byte[] bytesPdf, String nombreArchivo, Integer idUsuarioOperador);

    byte[] descargarActaFirmada(Integer idTransferencia, Integer idUsuarioOperador);

    TransferenciaCustodiaDTO validarRespaldoUbm(Integer idTransferencia, ValidarRespaldoTransferenciaDTO dto, Integer idUsuarioOperador);
}
