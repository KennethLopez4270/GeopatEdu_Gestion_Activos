package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.trazabilidad.dto.ArchivoActaPdfDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResumenArchivoActasDTO;

public interface ArchivoActasService {

    ResumenArchivoActasDTO listarArchivoActas(
            String tipoActo,
            String estadoDocumental,
            Integer idUe,
            Integer gestion,
            String q,
            Integer idUsuarioOperador);

    ArchivoActaPdfDTO obtenerPdfActa(
            String tipoActo,
            Integer idRegistro,
            String variante,
            Integer idUsuarioOperador);
}
