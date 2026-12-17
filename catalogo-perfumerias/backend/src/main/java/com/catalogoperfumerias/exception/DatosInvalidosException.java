package com.catalogoperfumerias.exception;

/**
 * Una regla de validación que Bean Validation no puede expresar en un solo campo, como
 * "con envío, la dirección es obligatoria". Responde el mismo 400 que @Valid, con el campo en "errores",
 * así el formulario lo marca igual que cualquier otro error.
 */
public class DatosInvalidosException extends RuntimeException {

    private final String campo;

    public DatosInvalidosException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
