import { notFound } from "next/navigation";
import DetallePedido from "@/components/admin/DetallePedido";

export const metadata = { title: "Pedido" };

// Un id que no es un entero positivo da 404 sin llamar a la API. Si no existe o es de otra perfumería,
// la API responde 404 y lo muestra el detalle: la perfumería la decide el backend con el token.
export default async function DetallePedidoPage({ params }) {
  const { id } = await params;
  if (!/^[1-9]\d{0,18}$/.test(id)) {
    notFound();
  }

  // Va como texto, como en productos: Number() pierde precisión con ids muy largos (BIGINT).
  return <DetallePedido id={id} />;
}
