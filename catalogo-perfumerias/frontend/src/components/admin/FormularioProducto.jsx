"use client";

import { useState } from "react";
import { aProductoRequest, GENEROS, LARGOS_PRODUCTO, valoresDelProducto } from "@/utils/formularioProducto";
import CampoSelect from "./CampoSelect";
import CampoTexto from "./CampoTexto";
import estilos from "./FormularioProducto.module.css";

function aOpciones(items) {
  return items.map((item) => ({ valor: String(item.id), texto: item.nombre }));
}

// Formulario completo de producto, para crear y editar (ProductoRequestDTO).
// producto: el de la API al editar, null al crear. opciones: { marcas, categorias, tiposProducto } de la perfumería.
// alGuardar(datos) hace la llamada; si falla, cada error de campo va debajo de su campo (D-023)
// y uno general (sin conexión, una marca que ya no existe) va en un aviso al final.
// Sin validación propia: el backend decide y manda el mensaje (D-035).
export default function FormularioProducto({ producto, opciones, textoBoton, alGuardar }) {
  const [valores, setValores] = useState(() => valoresDelProducto(producto));
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState(null);

  const errores = error?.errores ?? {};
  const errorGeneral = error && Object.keys(errores).length === 0 ? error.message : null;

  function cambiar(campo) {
    return (evento) => setValores((anteriores) => ({ ...anteriores, [campo]: evento.target.value }));
  }

  // Props comunes de cada campo: valor, cambio y su error.
  function campo(nombre) {
    return { name: nombre, value: valores[nombre], onChange: cambiar(nombre), error: errores[nombre] };
  }

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setError(null);
    try {
      await alGuardar(aProductoRequest(valores));
    } catch (e) {
      setError(e);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <form onSubmit={enviar} noValidate className={estilos.formulario}>
      <fieldset className={estilos.grupo}>
        <legend>Producto</legend>
        <div className={estilos.ancho}>
          <CampoTexto etiqueta="Nombre" maxLength={LARGOS_PRODUCTO.nombre} autoComplete="off" {...campo("nombre")} />
        </div>
        <CampoSelect
          etiqueta="Marca"
          opciones={aOpciones(opciones.marcas)}
          textoVacio="Elegí la marca"
          {...campo("marcaId")}
        />
        <CampoSelect
          etiqueta="Categoría"
          opciones={aOpciones(opciones.categorias)}
          textoVacio="Elegí la categoría"
          {...campo("categoriaId")}
        />
        <CampoSelect
          etiqueta="Tipo de producto"
          opciones={aOpciones(opciones.tiposProducto)}
          textoVacio="Elegí el tipo"
          {...campo("tipoProductoId")}
        />
        <CampoSelect etiqueta="Género" opciones={GENEROS} textoVacio="Elegí el género" {...campo("genero")} />
        <CampoTexto etiqueta="Mililitros" type="number" min="1" step="1" inputMode="numeric" {...campo("mililitros")} />
      </fieldset>

      <fieldset className={estilos.grupo}>
        <legend>Precio y stock</legend>
        <CampoTexto etiqueta="Precio" type="number" min="0" step="0.01" inputMode="decimal" {...campo("precio")} />
        <CampoTexto
          etiqueta="Stock"
          type="number"
          min="0"
          step="1"
          inputMode="numeric"
          ayuda="Con 0 se muestra como sin stock."
          {...campo("stock")}
        />
      </fieldset>

      <fieldset className={estilos.grupo}>
        <legend>Descripción y notas</legend>
        <div className={estilos.ancho}>
          <CampoTexto
            etiqueta="Descripción"
            multilinea
            maxLength={LARGOS_PRODUCTO.descripcion}
            ayuda="Opcional. Se muestra en la página del producto y como descripción en Google."
            {...campo("descripcion")}
          />
        </div>
        <CampoTexto etiqueta="Notas de salida" maxLength={LARGOS_PRODUCTO.notas} {...campo("notasSalida")} />
        <CampoTexto etiqueta="Notas de corazón" maxLength={LARGOS_PRODUCTO.notas} {...campo("notasCorazon")} />
        <CampoTexto etiqueta="Notas de fondo" maxLength={LARGOS_PRODUCTO.notas} {...campo("notasFondo")} />
      </fieldset>

      {errorGeneral && (
        <p role="alert" className={estilos.error}>
          {errorGeneral}
        </p>
      )}

      <div>
        <button type="submit" disabled={enviando} className="boton">
          {enviando ? "Guardando…" : textoBoton}
        </button>
      </div>
    </form>
  );
}
