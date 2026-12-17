import Link from "next/link";
import { logoParaEncabezado } from "@/utils/imagenes";
import EnlaceCarrito from "./EnlaceCarrito";
import estilos from "./EncabezadoPerfumeria.module.css";

// Barra superior del catálogo de una perfumería: logo (si tiene), nombre, menú de categorías y carrito.
// El carrito solo si la perfumería vende online (pagosHabilitados, D-036): en una vitrina no lleva a ningún lado.
// Las categorías son solo las que tienen productos activos.
//
// El logo va junto al nombre y no en su lugar: unos logos traen el nombre y otros son solo un símbolo.
// Su alt es "" porque el nombre ya está escrito al lado, dentro del mismo enlace.
const ALTO_LOGO = 40; // px, igual que .logo en el CSS
export default function EncabezadoPerfumeria({ perfumeria, categorias = [] }) {
  return (
    <header className={estilos.encabezado}>
      <div className={`contenedor ${estilos.barra}`}>
        <div className={estilos.principal}>
          <Link href={`/${perfumeria.slug}`} className={estilos.nombre}>
            {perfumeria.logoUrl && (
              // <img> y no next/image: Cloudinary ya lo achica y optimiza (D-037). Arriba de todo: sin carga diferida.
              // eslint-disable-next-line @next/next/no-img-element
              <img
                className={estilos.logo}
                src={logoParaEncabezado(perfumeria.logoUrl, ALTO_LOGO)}
                alt=""
                height={ALTO_LOGO}
              />
            )}
            {perfumeria.nombre}
          </Link>
          {perfumeria.pagosHabilitados && (
            <div className={estilos.carrito}>
              <EnlaceCarrito slugPerfumeria={perfumeria.slug} />
            </div>
          )}
        </div>
        {categorias.length > 0 && (
          <nav aria-label="Categorías" className={estilos.menu}>
            <ul className={estilos.categorias}>
              {categorias.map((categoria) => (
                <li key={categoria.id}>
                  <Link href={`/${perfumeria.slug}/categorias/${categoria.slug}`} className={estilos.categoria}>
                    {categoria.nombre}
                  </Link>
                </li>
              ))}
            </ul>
          </nav>
        )}
      </div>
    </header>
  );
}
