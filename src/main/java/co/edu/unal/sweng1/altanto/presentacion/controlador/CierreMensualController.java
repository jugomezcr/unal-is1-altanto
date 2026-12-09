package co.edu.unal.sweng1.altanto.presentacion.controlador;

import co.edu.unal.sweng1.altanto.negocio.dto.ResumenCierre;
import co.edu.unal.sweng1.altanto.negocio.excepcion.ReglaDeNegocioException;
import co.edu.unal.sweng1.altanto.negocio.servicio.CierreMensualService;
import co.edu.unal.sweng1.altanto.persistencia.entidad.CierreMensual;
import co.edu.unal.sweng1.altanto.presentacion.FormatoMes;
import co.edu.unal.sweng1.altanto.presentacion.formulario.MesForm;
import jakarta.validation.Valid;
import java.time.YearMonth;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Rutas web para calcular, confirmar y consultar cierres mensuales. */
@Controller
@RequestMapping("/cierre")
public class CierreMensualController {

    private static final String VISTA_FORMULARIO = "cierre/formulario";
    private static final String VISTA_RESUMEN = "cierre/resumen";
    private static final String VISTA_HISTORIAL = "cierre/historial";

    private final CierreMensualService service;

    public CierreMensualController(CierreMensualService service) {
        this.service = service;
    }

    /** GET /cierre: muestra el formulario para elegir el mes. */
    @GetMapping
    public String formulario(Model model) {
        model.addAttribute("form", new MesForm()); // Año y mes seleccionados.
        model.addAttribute("meses", FormatoMes.meses()); // Opciones del selector de mes.
        return VISTA_FORMULARIO;
    }

    /** POST /calcular: valida el mes y muestra el resumen sin guardar el cierre. */
    @PostMapping("/calcular")
    public String calcular(@Valid @ModelAttribute("form") MesForm form,
                           BindingResult errores, Model model) {
        if (errores.hasErrors()) {
            agregarMeses(model);
            return VISTA_FORMULARIO;
        }

        YearMonth mes = form.convertirAMes();
        if (!mesTerminado(mes)) {
            model.addAttribute("error", mensajeMesNoTerminado(mes)); // Motivo del rechazo.
            agregarMeses(model);
            return VISTA_FORMULARIO;
        }

        agregarResumen(model, mes);
        return VISTA_RESUMEN;
    }

    /** POST /confirmar: guarda el cierre, o vuelve al formulario si falla. */
    @PostMapping("/confirmar")
    public String confirmar(@Valid @ModelAttribute("form") MesForm form,
                            BindingResult errores, Model model, RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            agregarMeses(model);
            return VISTA_FORMULARIO;
        }

        YearMonth mes = form.convertirAMes();
        if (!mesTerminado(mes)) {
            model.addAttribute("error", mensajeMesNoTerminado(mes)); // Motivo del rechazo.
            agregarMeses(model);
            return VISTA_FORMULARIO;
        }

        try {
            service.confirmar(mes);
            redirect.addFlashAttribute("mensaje",
                    "Cierre de " + FormatoMes.formatear(mes) + " confirmado.");
            return "redirect:/cierre/historial";
        } catch (ReglaDeNegocioException e) {
            model.addAttribute("error", e.getMessage()); // Error de la regla de negocio.
            agregarMeses(model);
            return VISTA_FORMULARIO;
        }
    }

    /** GET /historial: muestra los cierres más recientes primero. */
    @GetMapping("/historial")
    public String historial(Model model) {
        List<CierreMensual> cierres = service.historial();
        model.addAttribute("cierres", cierres); // Cierres en el orden entregado por el servicio.
        return VISTA_HISTORIAL;
    }

    private void agregarMeses(Model model) {
        model.addAttribute("meses", FormatoMes.meses()); // Opciones para reconstruir el selector.
    }

    private void agregarResumen(Model model, YearMonth mes) {
        ResumenCierre resumen = service.calcular(mes);
        model.addAttribute("resumen", resumen); // Totales y días sin conciliar.
        model.addAttribute("mesFormateado", FormatoMes.formatear(mes)); // Mes visible en español.
        model.addAttribute("form", MesForm.desde(mes)); // Campos ocultos para confirmar.
    }

    private boolean mesTerminado(YearMonth mes) {
        return mes.isBefore(YearMonth.now());
    }

    private String mensajeMesNoTerminado(YearMonth mes) {
        return "El mes " + FormatoMes.formatear(mes)
                + " todavía no ha terminado; solo se puede calcular y confirmar "
                + "el cierre de meses anteriores.";
    }
}
