package com.catalogoperfumerias.entity;

/** Qué hace el botón de WhatsApp de un producto sin stock (D-015). */
public enum ComportamientoSinStock {
    /** El botón se muestra deshabilitado junto a "Sin stock" (default). */
    DESHABILITAR_BOTON,
    /** El botón sigue activo y el mensaje pregunta por la reposición. */
    MOSTRAR_BOTON
}
