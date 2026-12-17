import { notFound } from "next/navigation";
import EditorProducto from "@/components/admin/EditorProducto";

export const metadata = { title: "Editar producto" };

// Un id que no es un entero positivo (/admin/productos/abc) da 404 sin llamar a la API.
// Si el número no existe o es de otra perfumería, la API responde 404 y lo muestra el editor:
// la perfumería la decide el backend con el token, nunca esta página.
export default async function EditarProductoPage({ params, searchParams }) {
  const { id } = await params;
  if (!/^[1-9]\d{0,18}$/.test(id)) {
    notFound();
  }
  const { creado } = await searchParams;

  // Va como texto: solo se usa para armar la URL, y Number() pierde precisión con ids muy largos (BIGINT).
  return <EditorProducto id={id} recienCreado={creado === "1"} />;
}
