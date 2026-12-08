package ifce.sglif.backend.portalpublico.domain;

import java.util.List;

public record PortalPublicoFiltrosView(
        List<String> blocos,
        List<String> cursos) {
}
