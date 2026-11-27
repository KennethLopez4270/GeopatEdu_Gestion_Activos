package bo.gob.lapaz.geopatedu.trazabilidad.util;

import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DetalleDeclaracionActivo;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Utilidad determinística para calcular la huella digital SHA-256 del padrón
 * congelado de una Declaración Jurada Anual sin requerir columnas adicionales en BD.
 */
public final class DeclaracionHashUtil {

    public static final String PREFIJO_EMISION_ASISTIDA_UBM = "[EMISIÓN ASISTIDA POR UBM";

    private DeclaracionHashUtil() {
    }

    private record ItemCanonico(
            Integer idActivo,
            String codigoPatrimonial,
            Integer estadoFisicoAlFirmar,
            Boolean esOperativoAlFirmar) {
    }

    public static boolean esEmisionAsistidaUbm(String observacion) {
        return observacion != null && observacion.contains(PREFIJO_EMISION_ASISTIDA_UBM);
    }

    public static String calcularSha256PadronDesdeActivos(DeclaracionJurada declaracion, List<ActivoFijo> activos) {
        List<ItemCanonico> items = activos == null
                ? Collections.emptyList()
                : activos.stream()
                .filter(a -> a != null)
                .map(a -> new ItemCanonico(
                        a.getIdActivo(),
                        a.getCodigoPatrimonial() != null ? a.getCodigoPatrimonial().trim() : "",
                        a.getEstadoFisico(),
                        a.getEsOperativo() != null ? a.getEsOperativo() : Boolean.TRUE))
                .toList();
        return calcularSha256Canonico(declaracion, items);
    }

    public static String calcularSha256PadronDesdeDetalles(DeclaracionJurada declaracion, List<DetalleDeclaracionActivo> detalles) {
        List<ItemCanonico> items = detalles == null
                ? Collections.emptyList()
                : detalles.stream()
                .filter(det -> det != null)
                .map(det -> {
                    ActivoFijo a = det.getActivoFijo();
                    return new ItemCanonico(
                            a != null ? a.getIdActivo() : null,
                            a != null && a.getCodigoPatrimonial() != null ? a.getCodigoPatrimonial().trim() : "",
                            det.getEstadoFisicoAlFirmar(),
                            det.getEsOperativoAlFirmar() != null ? det.getEsOperativoAlFirmar() : Boolean.TRUE);
                })
                .toList();
        return calcularSha256Canonico(declaracion, items);
    }

    private static String calcularSha256Canonico(DeclaracionJurada d, List<ItemCanonico> items) {
        int idUe = (d != null && d.getUnidadEducativa() != null && d.getUnidadEducativa().getIdUe() != null)
                ? d.getUnidadEducativa().getIdUe() : 0;
        int idSie = (d != null && d.getSieInfraestructura() != null && d.getSieInfraestructura().getIdSieInfraestructura() != null)
                ? d.getSieInfraestructura().getIdSieInfraestructura() : 0;
        int gestion = (d != null && d.getGestion() != null) ? d.getGestion() : 0;
        int tipoAlcance = (d != null && d.getTipoAlcance() != null) ? d.getTipoAlcance() : 1;
        String uuid = (d != null && d.getCodigoVerificacionUuid() != null) ? d.getCodigoVerificacionUuid().trim() : "";

        List<ItemCanonico> ordenados = items.stream()
                .sorted(Comparator
                        .comparing(ItemCanonico::idActivo, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(ItemCanonico::codigoPatrimonial, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        int totalActivos = (d != null && d.getTotalActivosValidados() != null)
                ? d.getTotalActivosValidados()
                : ordenados.size();

        StringBuilder sb = new StringBuilder();
        sb.append(idUe).append('|')
                .append(idSie).append('|')
                .append(gestion).append('|')
                .append(tipoAlcance).append('|')
                .append(uuid).append('|')
                .append(totalActivos).append('|');

        for (ItemCanonico item : ordenados) {
            sb.append(item.idActivo() != null ? item.idActivo() : 0).append(':')
                    .append(item.codigoPatrimonial() != null ? item.codigoPatrimonial() : "").append(':')
                    .append(item.estadoFisicoAlFirmar() != null ? item.estadoFisicoAlFirmar() : 0).append(':')
                    .append(Boolean.TRUE.equals(item.esOperativoAlFirmar())).append(';');
        }

        return sha256Hex(sb.toString());
    }

    private static String sha256Hex(String payload) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 no disponible en la JVM", e);
        }
    }
}
