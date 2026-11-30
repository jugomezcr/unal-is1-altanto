package co.edu.unal.sweng1.altanto.presentacion.controlador;

import co.edu.unal.sweng1.altanto.negocio.excepcion.FacturaNoEncontradaException;
import co.edu.unal.sweng1.altanto.negocio.excepcion.ReglaDeNegocioException;
import co.edu.unal.sweng1.altanto.negocio.servicio.FacturaService;
import co.edu.unal.sweng1.altanto.negocio.servicio.PagoService;
import co.edu.unal.sweng1.altanto.presentacion.formulario.PagoForm;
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
 * Pantallas de CU-05-HU-02: registrar un pago sobre una factura.
 *
 * <pre>
 *   GET  /facturas/{facturaId}/pagos/nuevo  formulario
 *   POST /facturas/{facturaId}/pagos        confirma: guarda el pago
 * </pre>
 *
 * <p>Cancelar es un enlace al resumen de la factura: no envía nada, por eso no se guarda
 * el pago. Si la factura no existe, se responde 404.</p>
 */
@Controller
@RequestMapping("/facturas/{facturaId}/pagos")
public class PagoController {

    private static final String VISTA_FORMULARIO = "facturas/pago-nuevo";

    private final PagoService pagoService;
    private final FacturaService facturaService;

    public PagoController(PagoService pagoService, FacturaService facturaService) {
        this.pagoService = pagoService;
        this.facturaService = facturaService;
    }

    /** GET /nuevo: formulario vacío, con los datos de la factura y su saldo. */
    @GetMapping("/nuevo")
    public String formulario(@PathVariable Long facturaId, Model model) {
        cargarFactura(facturaId, model);
        model.addAttribute("form", new PagoForm());
        return VISTA_FORMULARIO;
    }

    /** POST: confirma. Ver {@link FacturaController#registrar}. */
    @PostMapping
    public String registrar(@PathVariable Long facturaId,
                            @Valid @ModelAttribute("form") PagoForm form,
                            BindingResult errores, Model model, RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            cargarFactura(facturaId, model);
            return VISTA_FORMULARIO;
        }
        try {
            pagoService.registrar(facturaId, form.getFecha(), form.getValor());
            redirect.addFlashAttribute("mensaje", "Pago registrado.");
            return "redirect:/facturas/" + facturaId;
        } catch (FacturaNoEncontradaException e) {
            // Va primero: también es una ReglaDeNegocioException.
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (ReglaDeNegocioException e) {
            model.addAttribute("error", e.getMessage());
            cargarFactura(facturaId, model);
            return VISTA_FORMULARIO;
        }
    }

    /** Pone en el Model la factura y su saldo; si la factura no existe, responde 404. */
    private void cargarFactura(Long facturaId, Model model) {
        try {
            model.addAttribute("factura", facturaService.buscar(facturaId));
        } catch (FacturaNoEncontradaException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        }
        model.addAttribute("saldo", pagoService.saldoPendiente(facturaId));
    }
}
