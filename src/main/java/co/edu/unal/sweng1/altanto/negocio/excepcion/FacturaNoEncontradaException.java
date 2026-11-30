package co.edu.unal.sweng1.altanto.negocio.excepcion;

/** Se lanza al pedir una factura con un {@code id} que no existe. */
public class FacturaNoEncontradaException extends ReglaDeNegocioException {

    public FacturaNoEncontradaException(Long id) {
        super("No existe la factura con id " + id + ".");
    }
}
