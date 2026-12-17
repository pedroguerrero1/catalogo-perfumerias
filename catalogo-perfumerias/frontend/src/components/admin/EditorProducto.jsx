"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useSesion } from "@/context/SesionContext";
import { useDatosPanel } from "@/hooks/useDatosPanel";
import { RUTAS_PANEL } from "@/services/recursosPanelService";
import { actualizarProducto, crearProducto, eliminarProducto, rutaProducto } from "@/services/productosPanelService";
import { rutaImagenProducto } from "@/services/imagenesPanelService";
import CampoImagen from "./CampoImagen";
import FormularioProducto from "./FormularioProducto";
import estilos from "./EditorProducto.module.css";

const RUTA_LISTADO = "/admin/productos";

// Pantalla de crear (id null) o editar un producto: carga las opciones de los selects y el producto,
// guarda, elimina y navega. El formulario en sí está en FormularioProducto.
// recienCreado: viene de la redirección después de crear, para avisar que se guardó.
export default function EditorProducto({ id = null, recienCreado = false }) {
  const router = useRouter();
  const { llamarApiConSesion } = useSesion();
  const marcas = useDatosPanel(RUTAS_PANEL.marcas);
  const categorias = useDatosPanel(RUTAS_PANEL.categorias);
  const tiposProducto = useDatosPanel(RUTAS_PANEL.tiposProducto);
  const producto = useDatosPanel(id === null ? null : rutaProducto(id));
  const [aviso, setAviso] = useState(recienCreado ? { tipo: "exito", texto: "Producto creado." } : null);
  const [eliminando, setEliminando] = useState(false);

  const opciones = { marcas: marcas.datos, categorias: categorias.datos, tiposProducto: tiposProducto.datos };
  const errorCarga = [marcas, categorias, tiposProducto, producto].find((carga) => carga.error)?.error;
  const listo = Object.values(opciones).every(Boolean) && (id === null || producto.datos);
  const faltanOpciones = listo && Object.values(opciones).some((lista) => lista.length === 0);

  const nombre = producto.datos ? `${producto.datos.marca.nombre} ${producto.datos.nombre}` : null;

  // Los errores se dejan pasar: FormularioProducto los muestra en sus campos.
  async function guardar(datos) {
    setAviso(null);
    if (id === null) {
      const creado = await crearProducto(llamarApiConSesion, datos);
      // replace: "atrás" desde la edición vuelve al listado, no a un formulario vacío.
      router.replace(`${RUTA_LISTADO}/${creado.id}?creado=1`);
      return;
    }
    await actualizarProducto(llamarApiConSesion, id, datos);
    setAviso({ tipo: "exito", texto: "Cambios guardados." });
    producto.recargar();
  }

  async function eliminar() {
    if (!window.confirm(`¿Eliminar «${nombre}»? No se puede deshacer. Si solo querés que no se vea, ocultalo desde el listado.`)) {
      return;
    }
    setAviso(null);
    setEliminando(true);
    try {
      await eliminarProducto(llamarApiConSesion, id);
      router.push(RUTA_LISTADO);
    } catch (e) {
      setAviso({ tipo: "error", texto: e.message });
      setEliminando(false);
    }
  }

  return (
    <main className={`contenedor ${estilos.pagina}`}>
      <Link href={RUTA_LISTADO} className={estilos.volver}>
        ← Productos
      </Link>
      <h1>{id === null ? "Nuevo producto" : (nombre ?? "Editar producto")}</h1>

      <p role="status" className={estilos.exito}>
        {aviso?.tipo === "exito" ? aviso.texto : ""}
      </p>
      {aviso?.tipo === "error" && (
        <p role="alert" className={estilos.error}>
          {aviso.texto}
        </p>
      )}

      {errorCarga?.status === 404 ? (
        <p className={estilos.suave}>
          No encontramos este producto: puede que se haya eliminado. <Link href={RUTA_LISTADO}>Volver al listado</Link>
        </p>
      ) : (
        errorCarga && (
          <p role="alert" className={estilos.error}>
            {errorCarga.message}
          </p>
        )
      )}

      {!listo && !errorCarga && <p className={estilos.suave}>Cargando…</p>}

      {faltanOpciones && (
        <p className={estilos.suave}>
          Para cargar productos primero necesitás al menos una <Link href="/admin/marcas">marca</Link>, una{" "}
          <Link href="/admin/categorias">categoría</Link> y un <Link href="/admin/tipos-producto">tipo de producto</Link>.
        </p>
      )}

      {/* La foto necesita el id: al crear, se sube después (la página pasa a la edición al guardar). */}
      {id !== null && producto.datos && (
        <CampoImagen
          etiqueta="Foto"
          urlInicial={producto.datos.imagenUrl}
          ruta={rutaImagenProducto(id)}
          campoUrl="imagenUrl"
          ayuda="JPG, PNG o WEBP de hasta 5 MB. Se guarda al elegirla; en el catálogo se ve recortada al cuadrado."
        />
      )}
      {id === null && listo && !faltanOpciones && (
        <p className={estilos.suave}>La foto se sube después de crear el producto.</p>
      )}

      {listo && !faltanOpciones && (
        <FormularioProducto
          producto={producto.datos}
          opciones={opciones}
          textoBoton={id === null ? "Crear producto" : "Guardar cambios"}
          alGuardar={guardar}
        />
      )}

      {id !== null && producto.datos && (
        <section className={estilos.eliminar} aria-labelledby="titulo-eliminar">
          <h2 id="titulo-eliminar">Eliminar producto</h2>
          <p className={estilos.suave}>
            Se borra del panel y del catálogo. Para dejar de mostrarlo sin perderlo, ocultalo desde el listado.
          </p>
          <div>
            <button type="button" onClick={eliminar} disabled={eliminando} className={`boton ${estilos.peligro}`}>
              {eliminando ? "Eliminando…" : "Eliminar producto"}
            </button>
          </div>
        </section>
      )}
    </main>
  );
}
