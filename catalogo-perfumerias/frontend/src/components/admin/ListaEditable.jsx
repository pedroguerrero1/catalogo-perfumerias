"use client";

import { useState } from "react";
import { useSesion } from "@/context/SesionContext";
import { useDatosPanel } from "@/hooks/useDatosPanel";
import { actualizarRecurso, crearRecurso, eliminarRecurso } from "@/services/recursosPanelService";
import FormularioNombre from "./FormularioNombre";
import estilos from "./ListaEditable.module.css";

// Pantalla del panel para un recurso que solo tiene nombre (marcas, tipos de producto):
// lista, agregar, renombrar en el lugar y eliminar con confirmación.
// Las reglas (nombre repetido, no eliminar si tiene productos) las aplica el backend:
// acá solo se muestran sus mensajes.
export default function ListaEditable({ titulo, rutaApi, etiquetaNueva, largoMaximo, textoVacio }) {
  const { llamarApiConSesion } = useSesion();
  const { datos: items, error: errorCarga, cargando, recargar } = useDatosPanel(rutaApi);
  const [editandoId, setEditandoId] = useState(null);
  const [eliminandoId, setEliminandoId] = useState(null);
  // Resultado de la última acción: { tipo: "exito" | "error", texto }.
  const [aviso, setAviso] = useState(null);

  // crear y guardar dejan que el error llegue a FormularioNombre, que lo muestra debajo del campo.
  async function crear(nombre) {
    setAviso(null);
    const creado = await crearRecurso(llamarApiConSesion, rutaApi, { nombre });
    setAviso({ tipo: "exito", texto: `Se agregó «${creado.nombre}».` });
    recargar();
  }

  async function guardar(id, nombre) {
    setAviso(null);
    const guardado = await actualizarRecurso(llamarApiConSesion, rutaApi, id, { nombre });
    setEditandoId(null);
    setAviso({ tipo: "exito", texto: `Se guardó «${guardado.nombre}».` });
    recargar();
  }

  async function eliminar(item) {
    if (!window.confirm(`¿Eliminar «${item.nombre}»? No se puede deshacer.`)) {
      return;
    }
    setAviso(null);
    setEliminandoId(item.id);
    try {
      await eliminarRecurso(llamarApiConSesion, rutaApi, item.id);
      setAviso({ tipo: "exito", texto: `Se eliminó «${item.nombre}».` });
      recargar();
    } catch (e) {
      // Ej.: 409 "No se puede eliminar la marca porque tiene productos asignados".
      setAviso({ tipo: "error", texto: e.message });
    } finally {
      setEliminandoId(null);
    }
  }

  return (
    <main className={`contenedor ${estilos.pagina}`}>
      <h1>{titulo}</h1>

      <FormularioNombre
        etiqueta={etiquetaNueva}
        largoMaximo={largoMaximo}
        textoBoton="Agregar"
        alGuardar={crear}
        limpiarAlGuardar
      />

      {/* role="status" queda siempre en la página: el lector de pantalla anuncia el texto cuando cambia. */}
      <p role="status" className={estilos.exito}>
        {aviso?.tipo === "exito" ? aviso.texto : ""}
      </p>
      {aviso?.tipo === "error" && (
        <p role="alert" className={estilos.error}>
          {aviso.texto}
        </p>
      )}
      {errorCarga && (
        <p role="alert" className={estilos.error}>
          {errorCarga.message}
        </p>
      )}

      {!items && cargando && <p className={estilos.suave}>Cargando…</p>}
      {items?.length === 0 && <p className={estilos.suave}>{textoVacio}</p>}
      {items?.length > 0 && (
        <ul className={estilos.lista}>
          {items.map((item) => (
            <li key={item.id} className={estilos.item}>
              {editandoId === item.id ? (
                <FormularioNombre
                  etiqueta="Nombre"
                  valorInicial={item.nombre}
                  largoMaximo={largoMaximo}
                  textoBoton="Guardar"
                  alGuardar={(nombre) => guardar(item.id, nombre)}
                  alCancelar={() => setEditandoId(null)}
                  enfocar
                />
              ) : (
                <>
                  <span className={estilos.nombre}>{item.nombre}</span>
                  <div className={estilos.acciones}>
                    <button
                      type="button"
                      onClick={() => setEditandoId(item.id)}
                      disabled={eliminandoId !== null}
                      aria-label={`Editar ${item.nombre}`}
                      className="boton boton-secundario"
                    >
                      Editar
                    </button>
                    <button
                      type="button"
                      onClick={() => eliminar(item)}
                      disabled={eliminandoId !== null}
                      aria-label={`Eliminar ${item.nombre}`}
                      className="boton boton-secundario"
                    >
                      {eliminandoId === item.id ? "Eliminando…" : "Eliminar"}
                    </button>
                  </div>
                </>
              )}
            </li>
          ))}
        </ul>
      )}
    </main>
  );
}
