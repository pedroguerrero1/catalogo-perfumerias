import CredencialesMercadoPago from "@/components/admin/CredencialesMercadoPago";

// Componente de servidor solo para poner el título; la pantalla es cliente (D-001).
export const metadata = { title: "Mercado Pago" };

export default function MercadoPagoPage() {
  return <CredencialesMercadoPago />;
}
