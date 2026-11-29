package bo.gob.lapaz.geopatedu.migracion.service;

import bo.gob.lapaz.geopatedu.migracion.dto.LoteHistoricoCreateDTO;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

public interface LectorExcelService {

    /**
     * Genera en memoria la plantilla oficial Excel (.xlsx) con la estructura requerida
     * para la carga masiva de inventarios históricos del GAMLP.
     *
     * @return Arreglo de bytes del archivo Excel generado
     */
    byte[] generarPlantillaExcelVacia();

    /**
     * Genera en memoria la plantilla oficial Excel (.xlsx) dinámica de 2 hojas:
     * - Hoja 1 ('Plantilla_Migracion'): Formato de captura con desplegables referenciando la Hoja 2.
     * - Hoja 2 ('Datos_Validos'): Catálogo MEFP 2026, ambientes válidos para la U.E. y estados físicos.
     *
     * @param idUe ID de la Unidad Educativa para filtrar ambientes (opcional)
     * @return Arreglo de bytes del archivo Excel generado
     */
    byte[] generarPlantillaExcel(Integer idUe);

    /**
     * Resuelve el nombre oficial del archivo Excel descargable incluyendo el código SIE de la U.E.
     *
     * @param idUe ID de la Unidad Educativa
     * @return Nombre sanitizado del archivo .xlsx
     */
    default String resolverNombreArchivoPlantilla(Integer idUe) {
        return "plantilla_inventario_historico_gamlp.xlsx";
    }

    /**
     * Lee y procesa un archivo Excel (.xlsx) cargado mediante MultipartFile,
     * transformando cada fila en un ítem histórico con sus códigos antiguos correspondientes.
     *
     * @param archivoExcel Archivo Excel subido por el usuario
     * @param usuarioRegistro ID del usuario digitador
     * @param macrodistrito Macrodistrito del predio
     * @param codigoSie Código SIE de la unidad educativa
     * @param centroEducativo Nombre de la unidad educativa
     * @param turno Turno escolar
     * @param nombreDirector Nombre de la autoridad o director
     * @param ciDirector Cédula de identidad de la autoridad
     * @param fechaDocumentoOriginal Fecha original del documento histórico
     * @return Lote de inventario histórico listo para su persistencia y depuración
     */
    LoteHistoricoCreateDTO procesarPlanillaExcel(
            MultipartFile archivoExcel,
            Integer usuarioRegistro,
            String macrodistrito,
            String codigoSie,
            String centroEducativo,
            String turno,
            String nombreDirector,
            String ciDirector,
            LocalDateTime fechaDocumentoOriginal);
}

