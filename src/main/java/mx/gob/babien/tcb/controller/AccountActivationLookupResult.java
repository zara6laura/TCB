package mx.gob.babien.tcb.controller;

public record AccountActivationLookupResult(
        String tipoCuenta,
        String idInterna,
        String titular,
        String curp,
        String fecha,
        String message,
        boolean hasError
) {
}
