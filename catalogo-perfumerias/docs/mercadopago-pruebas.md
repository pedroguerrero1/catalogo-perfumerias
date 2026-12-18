# Pruebas con Mercado Pago (modo prueba)

Cómo probar a mano el pago con Checkout Pro sin plata real. Se usa en la Etapa 13 (tarea 13.10) y otra vez en la Etapa 15, con el backend deployado, para probar el webhook.

Las decisiones detrás de este flujo están en D-016 a D-018, D-038 y D-039 (`docs/decisiones.md`). El flujo completo está en `docs/modelo-datos.md`, en "Flujo del pago y descuento de stock".

## Qué se puede probar en local y qué no

| Se prueba en local | Se prueba en la Etapa 15 (backend con HTTPS) |
|---|---|
| Cargar las credenciales en el panel | Que Mercado Pago llame al webhook |
| Que el catálogo muestre la compra solo con pagos activos | Que la firma `x-signature` se valide con el secreto real |
| Crear el pedido y llegar a Checkout Pro con los productos y el total correctos | Que el pedido pase a `PAGADO` y se descuente el stock |
| Pagar con una tarjeta de prueba, aprobada y rechazada | Que el comprador vuelva solo al sitio (`auto_return`) |
| Volver al sitio y ver el pedido pendiente (sin webhook no cambia) | Reembolsos y pagos tardíos con avisos reales |

En local la preferencia sale **sin** `notification_url` y **sin** `auto_return`, porque Mercado Pago exige URLs públicas con HTTPS (D-038). Por eso, aunque pagues, el pedido sigue en "Pendiente de pago": eso es lo esperado, no un error.

## Seguridad antes de empezar

- El access token y el secreto solo se cargan en el panel, que los guarda cifrados (D-018). Nunca en archivos del repositorio, en commits, en capturas que vayas a compartir ni en un chat.
- Las credenciales de prueba no mueven plata, pero tratalas igual que las reales: así no hay que acordarse de cuáles se pueden mostrar.

## 1. Preparar la aplicación en Mercado Pago

1. Entrá a [Mercado Pago Developers](https://www.mercadopago.com.ar/developers) con tu cuenta y abrí **Tus integraciones**.
2. Creá una aplicación para **pagos online con Checkout Pro**. Al crearla, Mercado Pago genera también una cuenta de prueba.
3. En **Integraciones**, abrí la aplicación, elegí **Prueba** en el selector de entorno de arriba, entrá a **Credenciales** y copiá el **Access Token**.
   Fijate bien en el selector: el token de prueba y el de producción empiezan igual (`APP_USR`), así que mirándolos no se distinguen.
4. **Comprador de prueba:** en **Cuentas de prueba**, creá una cuenta de tipo **Comprador** (país: Argentina) y guardá su usuario, contraseña y código de verificación. El saldo ficticio no importa si se paga con tarjeta.
   Una página de la documentación dice que las cuentas de prueba son opcionales, pero en la prueba del 18/12/2026 el primer intento, sin el comprador de prueba, falló con "Una de las partes con la que intentás hacer el pago es de prueba". Con esta cuenta se aprobó.
5. **Secreto del webhook:**
   - Si en **Webhooks** de la aplicación ya hay una clave secreta, copiala.
   - Si no hay, en local alcanza con un texto cualquiera: el webhook no se llama hasta la Etapa 15, y ahí se carga el secreto real.

## 2. Cargar las credenciales en el panel

1. Levantá el backend con el perfil dev (necesita `CREDENCIALES_CLAVE`, ver CLAUDE.md) y el frontend.
2. Iniciá sesión en el panel (`admin@lumiere.test` / `demo1234`) y entrá a **Mercado Pago**.
3. Pegá el access token y el secreto, elegí **Modo: Prueba**, marcá que los pagos queden activos y guardá.
4. Arriba tiene que decir: "Activo en modo prueba: el catálogo muestra los botones de compra, pero los pagos no son reales."

## 3. Hacer un pedido y pagarlo

1. Abrí `http://localhost:3000/lumiere`, agregá dos productos distintos al carrito (uno con cantidad 2) y completá tus datos.
2. Tocá **Continuar al pago**: te tiene que llevar a Mercado Pago.
3. Pagá en una **ventana de incógnito**, para no mezclar la sesión de tu cuenta con la del comprador. Iniciá sesión ahí en mercadopago.com.ar con el comprador de prueba (si pide un código por email, es el código de verificación de la cuenta) y, en esa misma ventana, abrí el pedido y tocá **Pagar con Mercado Pago**.
4. Elegí pagar con tarjeta y cargá como una tarjeta común una **tarjeta de prueba** de la página oficial [Tarjetas de prueba](https://www.mercadopago.com.ar/developers/es/docs/checkout-pro-preferences/test-cards). Tomá número, código y vencimiento de ahí: cambian con el tiempo.
5. En **nombre del titular** va el resultado que querés simular. Según la documentación (confirmalo en la misma página):
   - `APRO`: pago aprobado (documento `12345678`);
   - `OTHE`: rechazado por error general (documento `12345678`);
   - `CONT`: pago pendiente.
6. Repetí con un pedido nuevo pagando con `OTHE`, para ver un rechazo.

## 4. Qué verificar

La lista queda sin marcar para repetirla cuando haga falta. Lo que ya se probó está en "Resultados", al final.

**En Checkout Pro**
- [ ] Aparece un ítem por producto, con nombre y ml, cantidad y precio unitario de la base (no los del navegador).
- [ ] El total coincide con el del pedido.
- [ ] No se ofrecen medios en efectivo (Rapipago, Pago Fácil): se excluyen a propósito (D-016).
- [ ] Checkout Pro deja pagar con la tarjeta de prueba. El backend usa `init_point` también en modo prueba (`ClienteMercadoPago`). Si aparece "Una de las partes con la que intentás hacer el pago es de prueba", falta iniciar sesión con el comprador de prueba (paso 1.4).

**Al volver al sitio**
- [ ] El botón "Volver al sitio" de Mercado Pago lleva a `/lumiere/pedido/{codigo}`. En local puede no aparecer: Mercado Pago recomienda un dominio real para las URLs de retorno. Si no está, abrí la página del pedido a mano.
- [ ] La página del pedido sigue en "Pendiente de pago", con el aviso de que la confirmación puede tardar. Ni la URL de retorno ni sus parámetros (`?status=approved`) cambian el estado (regla de pagos de CLAUDE.md).
- [ ] **Pagar con Mercado Pago** en esa página vuelve a abrir el mismo Checkout Pro: reutiliza la preferencia (D-038).

**Que el pago llegó a Mercado Pago con el código del pedido.** Desde PowerShell; pide el token al ejecutarse, así no queda en el historial ni en un archivo:

```powershell
& {
  $codigo = "CODIGO_DEL_PEDIDO"
  $token = Read-Host "Access token de prueba"
  (Invoke-RestMethod -Headers @{ Authorization = "Bearer $token" } "https://api.mercadopago.com/v1/payments/search?external_reference=$codigo").results |
    Select-Object id, status, status_detail, external_reference, transaction_amount | Format-List
}
```

- [ ] Aparece el pago con `external_reference` igual al código del pedido, `status` `approved` (o `rejected` con `OTHE`) y `transaction_amount` igual al total.
- [ ] Anotá el `id` del pago: en la Etapa 15 sirve para comparar con lo que guarda el webhook.

**Casos de error**
- [ ] Con los pagos desactivados en el panel, el catálogo no muestra botones de compra ni carrito.
- [ ] Con un access token inventado, "Continuar al pago" crea el pedido y lleva a su página con el aviso "No pudimos abrir Mercado Pago". El pedido no se pierde.
- [ ] Un pedido vencido (más de 30 minutos) ya no ofrece pagar; si se fuerza desde Swagger, el backend responde 409.

## 5. En la Etapa 15: el webhook real

Con el backend deployado en HTTPS (`API_URL_PUBLICA` y `SITIO_URL` con `https://`):

1. En la aplicación de Mercado Pago, **Webhooks**: configurá la URL `https://<api>/api/publico/webhooks/mercadopago/{perfumeriaId}` con el evento **Pagos**, y copiá la clave secreta al panel.
2. Pagá un pedido con `APRO` y verificá:
   - [ ] el log del backend no muestra "Firma del webhook inválida" (si la muestra, el motivo dice si es el secreto o el formato);
   - [ ] el pedido pasa a "Pagado", con la fecha de pago, y el stock de cada producto baja en su cantidad;
   - [ ] en el detalle del pedido del panel aparece el pago con su número de operación;
   - [ ] el comprador vuelve solo al sitio después de pagar, y el botón "Volver al sitio" aparece (en local no se vio).
3. Verificá el formato de `ts` en el header `x-signature` de un aviso real (D-039): si viene en segundos, se puede activar la tolerancia de tiempo del validador.
4. Desde la actividad de la cuenta, reembolsá ese pago: el pedido tiene que pasar a "Reembolsado" sin devolver stock (D-017).
5. Usá **Simular notificación** de la sección Webhooks solo para ver que la URL responde: el id del pago simulado no existe, así que el backend lo descarta con 200 (D-038).

## Resultados

### 18/12/2026 — local, modo prueba (tarea 13.10)

| Qué | Resultado |
|---|---|
| Pago con `APRO` | Aprobado. Pago `194911165391`, `approved`, con el código del pedido y el total correctos ($ 457.000) |
| Pago con `OTHE` | Rechazado. Pago `194914766033`, `rejected` (`cc_rejected_other_reason`), con el código del pedido y el total correctos ($ 155.000) |
| `init_point` en modo prueba | Funciona, iniciando sesión con un comprador de prueba |
| Medios en efectivo | No aparecen |
| Pedido sin webhook | Sigue en "Pendiente de pago", también con `?status=approved` en la URL |
| Pagar un pedido vencido | 409 |
| Perfumería sin pagos habilitados | El catálogo no muestra botones de compra |
| Botón "Volver al sitio" | **No apareció**. Causa probable, sin confirmar: la URL de retorno es `localhost`. Se revisa en la Etapa 15 |
| Detalle de productos en Checkout Pro | Sin confirmar a mano (el total sí). Se revisa en la Etapa 15 |
| Access token inventado | No se probó a mano: lo cubren los tests |

## Si algo no coincide con esta guía

La interfaz de Mercado Pago Developers cambia seguido. Si un menú no está donde dice la guía, buscá el equivalente en la documentación oficial de [Checkout Pro](https://www.mercadopago.com.ar/developers/es/docs/checkout-pro/landing) y actualizá este archivo.
