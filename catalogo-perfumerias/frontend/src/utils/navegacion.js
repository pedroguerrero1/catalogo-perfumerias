// Navegación a otro sitio (Checkout Pro de Mercado Pago). router.push de Next es solo para rutas propias.
// Está aparte para que los tests la reemplacen: jsdom no implementa window.location.assign.
export function irAFuera(url) {
  window.location.assign(url);
}
