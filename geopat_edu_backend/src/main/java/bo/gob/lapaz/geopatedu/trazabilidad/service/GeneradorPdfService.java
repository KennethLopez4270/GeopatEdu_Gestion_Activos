package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.inventario.dto.ReporteAsignacionesFuncionarioDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.DetalleActivoIncorporacion;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudIncorporacion;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DetalleDeclaracionActivo;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.TransferenciaCustodia;

import java.util.List;

public interface GeneradorPdfService {

    /**
     * Genera el PDF oficial en Tamaño Carta (PageSize.LETTER) para una Declaración Jurada
     * con encabezado institucional, metadatos, tabla de activos y recuadros de firma.
     *
     * @param declaracion Datos maestros de la declaración jurada
     * @param detalles Lista de activos certificados físicamente
     * @return Arreglo de bytes del archivo PDF generado
     */
    byte[] generarPdfDeclaracionJurada(DeclaracionJurada declaracion, List<DetalleDeclaracionActivo> detalles);

    /**
     * Genera el PDF oficial en Tamaño Carta (PageSize.LETTER) de respaldo para cualquier
     * movimiento de trazabilidad patrimonial (traspaso, traslado, baja o inspección).
     *
     * @param movimiento Datos del movimiento y su resolución
     * @return Arreglo de bytes del archivo PDF generado
     */
    byte[] generarPdfActaMovimiento(HistorialMovimiento movimiento);

    /**
     * Genera el Acta Oficial de Entrega-Recepción y Conformidad de Custodia Patrimonial (Tamaño Carta)
     * para la transición formal entre Director Saliente y Director Entrante con dos bloques de firma.
     *
     * @param movimiento Movimiento principal del relevo
     * @param ue Unidad educativa en transición
     * @param saliente Director saliente
     * @param entrante Director entrante
     * @param activos Lista de activos asignados al colegio
     * @return Arreglo de bytes del archivo PDF generado
     */
    byte[] generarPdfActaRelevo(HistorialMovimiento movimiento, UnidadEducativa ue, Usuario saliente, Usuario entrante, List<ActivoFijo> activos);

    /**
     * Genera el Acta Oficial de Entrega-Recepción y Conformidad de Custodia identificando
     * explícitamente los activos en trámite preventivo de baja ante la UBM.
     */
    byte[] generarPdfActaRelevo(HistorialMovimiento movimiento, UnidadEducativa ue, Usuario saliente, Usuario entrante, List<ActivoFijo> activos, java.util.Set<Integer> idsActivosEnBaja);

    /**
     * Genera la Declaración Jurada Anual de Cierre de Gestión en Tamaño Carta (PageSize.LETTER)
     * titulada 'DECLARACIÓN JURADA ANUAL DE INVENTARIO Y CIERRE DE GESTIÓN PATRIMONIAL - GAMLP'
     * con membrete, datos de la UE, balance estadístico, tabla de bienes, UUID y recuadros de firma.
     *
     * @param declaracion Datos del cierre anual
     * @param ue Unidad Educativa
     * @param director Director declarante
     * @param activos Lista completa de bienes del colegio
     * @return Arreglo de bytes del archivo PDF generado
     */
    byte[] generarPdfDeclaracionJuradaAnual(DeclaracionJurada declaracion, UnidadEducativa ue, Usuario director, List<ActivoFijo> activos);

    /**
     * Genera el Padrón Oficial de Activos Fijos en Tamaño Carta (PageSize.LETTER)
     */
    byte[] generarPdfPadronActivos(UnidadEducativa ue, List<ActivoFijo> activos);

    /**
     * Genera el Acta Oficial de Custodia y Conformidad Patrimonial en Tamaño Carta (PageSize.LETTER)
     */
    byte[] generarPdfActaCustodia(UnidadEducativa ue, Usuario director, List<ActivoFijo> activos);

    /**
     * Genera el Informe Técnico de Mobiliario en Deterioro y Bajas Patrimoniales en Tamaño Carta (PageSize.LETTER)
     */
    byte[] generarPdfInformeBajasDeterioro(UnidadEducativa ue, List<ActivoFijo> activos);

    /**
     * Genera el Acta Oficial de Asignación y Conformidad de Dotación de Activos Escolares (Tamaño Carta)
     * emitida por la UBM para la Unidad Educativa beneficiada, con tabla de códigos de 15 dígitos y bloques de firma.
     *
     * @param dotacion Datos de la solicitud de dotación
     * @param activos Lista de activos fijos dotados y registrados
     * @return Arreglo de bytes del PDF generado
     */
    byte[] generarPdfActaDotacion(SolicitudDotacion dotacion, List<ActivoFijo> activos);

    /**
     * Genera el Formulario I (Asignación) - Inventario Individualizado de Bienes de Uso (GAMLP)
     * con datos completos del Director Responsable, Técnico Inventariador UBM, Ambiente Destino
     * y cláusulas normativas oficiales (D.S. 181 Art. 148° / Ley N° 1178).
     */
    byte[] generarPdfActaDotacion(SolicitudDotacion dotacion, List<ActivoFijo> activos,
                                  Usuario directorTitular, Usuario operadorUbm, String nombreAmbienteDestino);

    /**
     * Genera el Reporte Oficial GAMLP: Asignaciones por Funcionario (Detallado),
     * agrupado por formulario/acta y fecha de asignación, con código anterior y totales jerárquicos.
     */
    byte[] generarPdfReporteAsignacionesFuncionario(ReporteAsignacionesFuncionarioDTO reporte);

    /**
     * Genera el Acta Oficial de Transferencia Parcial de Custodia entre Unidades Educativas
     * en Tamaño Carta (PageSize.LETTER) con membrete GAMLP, tabla numerada de bienes y 3 bloques de firma.
     *
     * @param transferencia Cabecera de la transferencia entre U.E.
     * @param activos Lista de activos transferidos en el lote
     * @return Arreglo de bytes del PDF generado
     */
    byte[] generarPdfActaTransferenciaEntreUe(TransferenciaCustodia transferencia, List<ActivoFijo> activos);

    /**
     * Genera el Formulario I — Acta Oficial de Incorporación de Bienes de Uso (GAMLP)
     * con logos institucionales, paginación anti-adulteración Página X de Y, tabla de activos
     * incorporados y cláusulas normativas (Art. 148° D.S. 181 NB-SABS y Ley N° 1178).
     */
    byte[] generarPdfActaIncorporacion(
            SolicitudIncorporacion solicitud,
            List<DetalleActivoIncorporacion> detalles,
            List<ActivoFijo> activos,
            Usuario directorTitular,
            Usuario evaluadorUbm);

    /**
     * Genera el Acta / Resolución Oficial de Baja Definitiva de Bien Mueble Escolar (Tamaño Carta)
     * con logos oficiales GAMLP, paginación Página X de Y, normativa (D.S. 181 NB-SABS, Ley N° 1178
     * y Resolución Administrativa N° 002/2008 D.A.G.) y firmas del Director Custodio y Responsable UBM.
     */
    byte[] generarPdfActaBajaDefinitiva(
            HistorialMovimiento movimiento,
            Usuario directorCustodio,
            Usuario evaluadorUbm);

    /**
     * Genera el Reporte Técnico de Infraestructura / Unidad Educativa del Visor Geográfico SIG
     * con conteo real de activos vigentes, operatividad y desglose por categorías MEFP 2026.
     */
    byte[] generarPdfReporteInfraestructuraSig(
            bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigPredioDTO resumenPredio,
            Integer idUeSeleccionada);

    /**
     * Genera planchas A4 de etiquetas patrimoniales con códigos de barras Code 128 vectoriales
     * en formato grilla "3x8" (24 etiquetas/hoja) o "2x7" (14 etiquetas/hoja), con pie de página
     * de trazabilidad contra bitacora_auditoria.
     */
    byte[] generarPdfEtiquetasMasivasA4(
            List<ActivoFijo> activos,
            String formatoGrilla,
            int copiasPorActivo,
            String codigoUuidLote,
            String nombreOperador,
            String nombreUeResumen);
}

