package co.edu.unal.sweng1.altanto.presentacion.controlador;

import co.edu.unal.sweng1.altanto.negocio.servicio.FacturaService;
import co.edu.unal.sweng1.altanto.negocio.servicio.HistorialFacturasService;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Proveedor;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Pantalla del historial de facturas y pagos por proveedor (CU-05-HU-02).
 *
 * <pre>
 *   GET /facturas                    selector de proveedor, sin historial
 *   GET /facturas?proveedorId={id}   facturas del proveedor, con sus pagos y su saldo
 * </pre>
 *
 * <p>Sin proveedor no se consulta nada: la página solo muestra el selector.</p>
 */
@Controller
@RequestMapping("/facturas")
public class HistorialFacturasController {

    private static final String VISTA_HISTORIAL = "facturas/historial";

    private final FacturaService facturaService;
    private final HistorialFacturasService historialService;

    public HistorialFacturasController(FacturaService facturaService,
                                       HistorialFacturasService historialService) {
        this.facturaService = facturaService;
        this.historialService = historialService;
    }

    /** GET: el selector y, si se eligió un proveedor, su historial. */
    @GetMapping
    public String historial(
            @RequestParam(name = "proveedorId", required = false) Long proveedorId,
            Model model) {
        List<Proveedor> proveedores = facturaService.proveedoresActivos();
        model.addAttribute("proveedores", proveedores);
        model.addAttribute("proveedorId", proveedorId);
        model.addAttribute("proveedor", proveedorDe(proveedores, proveedorId));
        if (proveedorId != null) {
            model.addAttribute("facturas", historialService.consultar(proveedorId));
        }
        return VISTA_HISTORIAL;
    }

    /** El proveedor elegido, si está en el catálogo; si no, {@code null}. */
    private Proveedor proveedorDe(List<Proveedor> proveedores, Long proveedorId) {
        if (proveedorId == null) {
            return null;
        }
        return proveedores.stream()
                .filter(proveedor -> proveedorId.equals(proveedor.getId()))
                .findFirst()
                .orElse(null);
    }
}
