package ifce.sglif.backend.portalpublico.interfaces;

import ifce.sglif.backend.portalpublico.domain.PortalPublicoFiltrosView;
import java.util.List;

public record PortalPublicoFiltrosResponse(
        List<String> blocos,
        List<String> cursos) {

    public static PortalPublicoFiltrosResponse from(PortalPublicoFiltrosView view) {
        return new PortalPublicoFiltrosResponse(view.blocos(), view.cursos());
    }
}
