package co.edu.unal.sweng1.altanto.presentacion.formulario;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;

class MesFormTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rechazaMesesFueraDeRango() {
        assertThat(validator.validate(formulario(2026, 0)))
                .extracting(error -> error.getPropertyPath().toString())
                .contains("mes");
        assertThat(validator.validate(formulario(2026, 13)))
                .extracting(error -> error.getPropertyPath().toString())
                .contains("mes");
    }

    @Test
    void exigeAnioYMes() {
        assertThat(validator.validate(new MesForm()))
                .extracting(error -> error.getPropertyPath().toString())
                .contains("anio", "mes");
        assertThat(validator.validate(formulario(null, 11)))
                .extracting(error -> error.getPropertyPath().toString())
                .contains("anio");
        assertThat(validator.validate(formulario(2026, null)))
                .extracting(error -> error.getPropertyPath().toString())
                .contains("mes");
    }

    @Test
    void rechazaAniosFueraDelRango() {
        assertThat(validator.validate(formulario(1899, 11)))
                .extracting(error -> error.getPropertyPath().toString())
                .contains("anio");
        assertThat(validator.validate(formulario(2101, 11)))
                .extracting(error -> error.getPropertyPath().toString())
                .contains("anio");
        assertThat(validator.validate(formulario(1900, 1))).isEmpty();
        assertThat(validator.validate(formulario(2100, 12))).isEmpty();
    }

    @Test
    void convierteYReconstruyeElMes() {
        MesForm form = formulario(2026, 11);

        assertThat(form.convertirAMes()).isEqualTo(YearMonth.of(2026, 11));
        assertThat(MesForm.desde(YearMonth.of(2026, 11)).convertirAMes())
                .isEqualTo(YearMonth.of(2026, 11));
    }

    private static MesForm formulario(Integer anio, Integer mes) {
        MesForm form = new MesForm();
        form.setAnio(anio);
        form.setMes(mes);
        return form;
    }
}
