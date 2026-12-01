package co.edu.unal.sweng1.altanto.presentacion.controlador;

import co.edu.unal.sweng1.altanto.negocio.dto.DatosPago;
import co.edu.unal.sweng1.altanto.negocio.excepcion.FacturaNoEncontradaException;
import co.edu.unal.sweng1.altanto.negocio.excepcion.ReglaDeNegocioException;
import co.edu.unal.sweng1.altanto.negocio.servicio.FacturaService;
import co.edu.unal.sweng1.altanto.negocio.servicio.PagoService;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import co.edu.unal.sweng1.altanto.presentacion.formulario.FacturaForm;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Pantallas de CU-05-HU-01: registrar la factura de un proveedor.
 *
 * <pre>
 *   GET  /facturas/nueva  formulario
 *   POST /facturas        confirma: guarda la factura y, si se digitó, su pago inicial
 *   GET  /facturas/{id}   resumen de la factura
 * </pre>
 *
 * <p>Cancelar es un enlace al historial: no envía nada, por eso no se guarda nada.</p>
 */
@Controller
@RequestMapping("/facturas")
public class FacturaController {

    private static final String VISTA_FORMULARIO = "facturas/nueva";

    private final FacturaService service;

    private final PagoService pagoService;

    public FacturaController(FacturaService service, PagoService pagoService) {
        this.service = service;
        this.pagoService = pagoService;
    }

    /** GET /nueva: formulario vacío con el catálogo de proveedores. */
    @GetMapping("/nueva")
    public String formulario(Model model) {
        model.addAttribute("form", new FacturaForm());
        model.addAttribute("proveedores", service.proveedoresActivos());
        return VISTA_FORMULARIO;
    }

    /**
     * POST: confirma. {@code @Valid} aplica las reglas de formato del formulario; si fallan,
     * {@code BindingResult} trae los errores. Si sale bien, redirige al resumen (así,
     * recargar la página no vuelve a enviar el formulario).
     */
    @PostMapping
    public String registrar(@Valid @ModelAttribute("form") FacturaForm form,
                            BindingResult errores, Model model, RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            model.addAttribute("proveedores", service.proveedoresActivos());
            return VISTA_FORMULARIO;
        }
        // El formulario ya garantizó que vienen los dos datos del pago o ninguno.
        DatosPago pagoInicial = form.getValorPago() == null
                ? null : new DatosPago(form.getFechaPago(), form.getValorPago());
        try {
            Factura factura = service.registrar(form.getProveedorId(), form.getNumero(),
                    form.getFecha(), form.getValor(), pagoInicial);
            redirect.addFlashAttribute("mensaje", pagoInicial == null
                    ? "Factura registrada." : "Factura y pago registrados.");
            return "redirect:/facturas/" + factura.getId();
        } catch (ReglaDeNegocioException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("proveedores", service.proveedoresActivos());
            return VISTA_FORMULARIO;
        }
    }

    /** GET /{id}: resumen de una factura, con sus pagos y su saldo. Si no existe, 404. */
    @GetMapping("/{id}")
    public String resumen(@PathVariable Long id, Model model) {
        try {
            model.addAttribute("factura", service.buscar(id));
        } catch (FacturaNoEncontradaException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        }
        model.addAttribute("pagos", pagoService.pagosDeFactura(id));
        model.addAttribute("saldo", pagoService.saldoPendiente(id));
        return "facturas/resumen";
    }
}
