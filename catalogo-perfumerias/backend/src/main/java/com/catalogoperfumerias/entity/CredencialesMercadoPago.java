package com.catalogoperfumerias.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Credenciales de Mercado Pago de una perfumería (D-018), una fila por perfumería.
 *
 * Es una entidad aparte de Perfumeria a propósito: los secretos nunca viajan en la entidad que se mapea
 * a los DTOs públicos. Los campos guardan el texto ya cifrado (CifradorCredenciales); esta clase no cifra
 * ni descifra, así nunca tiene un token en texto plano que se pueda loguear o serializar por error.
 * Sin toString a propósito, por el mismo motivo.
 */
@Entity
@Table(name = "credenciales_mercadopago")
public class CredencialesMercadoPago extends EntidadBase {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "perfumeria_id", updatable = false)
    private Perfumeria perfumeria;

    private String accessTokenCifrado;

    private String webhookSecretCifrado;

    @Enumerated(EnumType.STRING)
    private ModoMercadoPago modo;

    // Arranca apagado: el admin lo activa después de cargar las credenciales y probarlas.
    // Sin credenciales activas el catálogo no muestra los botones de compra (D-036).
    private boolean activo = false;

    public Perfumeria getPerfumeria() {
        return perfumeria;
    }

    public void setPerfumeria(Perfumeria perfumeria) {
        this.perfumeria = perfumeria;
    }

    public String getAccessTokenCifrado() {
        return accessTokenCifrado;
    }

    public void setAccessTokenCifrado(String accessTokenCifrado) {
        this.accessTokenCifrado = accessTokenCifrado;
    }

    public String getWebhookSecretCifrado() {
        return webhookSecretCifrado;
    }

    public void setWebhookSecretCifrado(String webhookSecretCifrado) {
        this.webhookSecretCifrado = webhookSecretCifrado;
    }

    public ModoMercadoPago getModo() {
        return modo;
    }

    public void setModo(ModoMercadoPago modo) {
        this.modo = modo;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
