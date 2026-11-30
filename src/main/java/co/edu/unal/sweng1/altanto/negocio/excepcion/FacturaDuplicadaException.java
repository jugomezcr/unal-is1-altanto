package co.edu.unal.sweng1.altanto.negocio.excepcion;

/**
 * Se lanza al registrar una factura con un número que ese proveedor ya tiene (CU-05-HU-01).
 * Entre proveedores distintos el número sí se puede repetir.
 */
public class FacturaDuplicadaException extends ReglaDeNegocioException {

    public FacturaDuplicadaException(String numero, String razonSocial) {
        // Si la razón social ya termina en punto ("S.A."), ese punto cierra la frase.
        super("Ya existe la factura " + numero + " de " + razonSocial
                + (razonSocial.endsWith(".") ? "" : "."));
    }
}
