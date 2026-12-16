-- Datos de demo: solo se cargan con el perfil dev (D-020).
-- Migración repetible: Flyway la ejecuta después de todas las V y de nuevo cada vez que cambia este archivo.
-- Por eso es idempotente: cada INSERT usa ON DUPLICATE KEY UPDATE sobre una clave UNIQUE,
-- y los id se buscan por slug en lugar de escribirlos a mano.
--
-- Usuarios admin (contraseña de demo, nunca usar fuera de desarrollo):
--   admin@lumiere.test / demo1234
--   admin@ambar.test   / demo1234

-- Dos perfumerías con configuración distinta, para ver el multi-tenant.
INSERT INTO perfumerias (slug, nombre, descripcion, color_principal, email_contacto, comportamiento_sin_stock)
VALUES
    ('lumiere', 'Perfumería Lumière', 'Perfumes importados y decants de diseñador.', '#7A3E9D', 'contacto@lumiere.test', 'DESHABILITAR_BOTON'),
    ('ambar',   'Ámbar Perfumes',     'Fragancias árabes, nicho y body splash.',     '#C8862A', 'contacto@ambar.test',   'MOSTRAR_BOTON')
AS nueva
ON DUPLICATE KEY UPDATE
    nombre                   = nueva.nombre,
    descripcion              = nueva.descripcion,
    color_principal          = nueva.color_principal,
    email_contacto           = nueva.email_contacto,
    comportamiento_sin_stock = nueva.comportamiento_sin_stock;

-- Un admin por perfumería. Hash BCrypt de "demo1234".
INSERT INTO usuarios (perfumeria_id, email, password_hash, nombre)
SELECT p.id, u.email, u.password_hash, u.nombre
FROM (
    SELECT 'lumiere' AS perfumeria_slug, 'admin@lumiere.test' AS email,
           '$2a$10$546SxbhrOoaWf8ZPqPDWCePSBO.HzwJ.GrHxrrq4iPoHKM7BXUyOW' AS password_hash, 'Admin Lumière' AS nombre
    UNION ALL
    SELECT 'ambar', 'admin@ambar.test',
           '$2a$10$O7rqvCvv5x.oL.9I48IP4.997UaV0r2Rq7BKK0o8cf0LKcyEMTHWu', 'Admin Ámbar'
) AS u
JOIN perfumerias p ON p.slug = u.perfumeria_slug
ON DUPLICATE KEY UPDATE
    perfumeria_id = p.id,
    password_hash = u.password_hash,
    nombre        = u.nombre;

-- Categorías iniciales (D-008): cómo navega el cliente.
INSERT INTO categorias (perfumeria_id, nombre, slug)
SELECT p.id, c.nombre, c.slug
FROM perfumerias p
CROSS JOIN (
    SELECT 'Perfumes' AS nombre, 'perfumes' AS slug
    UNION ALL SELECT 'Decants',     'decants'
    UNION ALL SELECT 'Body Splash', 'body-splash'
) AS c
WHERE p.slug IN ('lumiere', 'ambar')
ON DUPLICATE KEY UPDATE
    nombre = c.nombre,
    slug   = c.slug;

-- Tipos de producto iniciales (D-008): presentación o concentración.
INSERT INTO tipos_producto (perfumeria_id, nombre)
SELECT p.id, t.nombre
FROM perfumerias p
CROSS JOIN (
    SELECT 'EDP' AS nombre
    UNION ALL SELECT 'EDT'
    UNION ALL SELECT 'Extrait de parfum'
    UNION ALL SELECT 'Body Splash'
    UNION ALL SELECT 'Decant'
) AS t
WHERE p.slug IN ('lumiere', 'ambar')
ON DUPLICATE KEY UPDATE
    nombre = t.nombre;

-- Marcas de cada perfumería (Etapa 9, catálogo público). Lumière: diseñador; Ámbar: árabes y body splash.
INSERT INTO marcas (perfumeria_id, nombre)
SELECT p.id, m.nombre
FROM (
    VALUES
        ROW('lumiere', 'Dior'),
        ROW('lumiere', 'Chanel'),
        ROW('lumiere', 'Lancôme'),
        ROW('lumiere', 'Carolina Herrera'),
        ROW('lumiere', 'Paco Rabanne'),
        ROW('lumiere', 'Yves Saint Laurent'),
        ROW('lumiere', 'Giorgio Armani'),
        ROW('lumiere', 'Jean Paul Gaultier'),
        ROW('lumiere', 'Versace'),
        ROW('lumiere', 'Mugler'),
        ROW('ambar', 'Lattafa'),
        ROW('ambar', 'Armaf'),
        ROW('ambar', 'Afnan'),
        ROW('ambar', 'Victoria''s Secret')
) AS m (perfumeria_slug, nombre)
JOIN perfumerias p ON p.slug = m.perfumeria_slug
ON DUPLICATE KEY UPDATE
    nombre = m.nombre;

-- Productos de ejemplo. Pensados para probar el catálogo público:
--   - Lumière tiene 26 activos: con 24 por página (ProductoPublicoController) hay paginación.
--   - Algunos con stock 0 ("Sin stock") y uno inactivo (Alien), que no aparece en el catálogo (D-009).
--   - Nombres con tildes (Idôle, Sì, Acqua di Giò) para probar la búsqueda (D-015, D-031).
--   - Lumière no tiene body splash: esa categoría no sale en su menú (solo las que tienen productos activos).
-- El slug sigue la regla de GeneradorSlug (D-014): marca + nombre + tipo + ml.
-- Marca, categoría y tipo se buscan por nombre o slug dentro de la misma perfumería (D-013).
INSERT INTO productos (perfumeria_id, marca_id, categoria_id, tipo_producto_id, nombre, slug, genero,
                       mililitros, precio, stock, activo, descripcion, notas_salida, notas_corazon, notas_fondo)
SELECT p.id, m.id, c.id, t.id, d.nombre, d.slug, d.genero, d.ml, d.precio, d.stock, d.activo,
       d.descripcion, d.notas_salida, d.notas_corazon, d.notas_fondo
FROM (
    VALUES
        ROW('lumiere', 'Dior', 'perfumes', 'EDP', 'Sauvage', 'dior-sauvage-edp-100ml', 'HOMBRE', 100, 189000.00, 5, TRUE,
            'Fresco y especiado, con una estela amaderada intensa.', 'Bergamota de Calabria, pimienta', 'Lavanda, pimienta de Sichuan', 'Ambroxan, vainilla'),
        ROW('lumiere', 'Dior', 'decants', 'Decant', 'Sauvage', 'dior-sauvage-decant-10ml', 'HOMBRE', 10, 24000.00, 12, TRUE,
            'Decant de 10 ml fraccionado del frasco original.', NULL, NULL, NULL),
        ROW('lumiere', 'Dior', 'perfumes', 'EDP', 'J''adore', 'dior-j-adore-edp-100ml', 'MUJER', 100, 176000.00, 3, TRUE,
            'Floral luminoso y femenino.', 'Pera, melón', 'Jazmín, rosa de mayo', 'Vainilla, almizcle'),
        ROW('lumiere', 'Dior', 'perfumes', 'EDP', 'Miss Dior', 'dior-miss-dior-edp-50ml', 'MUJER', 50, 142000.00, 0, TRUE,
            NULL, 'Mandarina', 'Rosa, peonía', 'Almizcle blanco'),
        ROW('lumiere', 'Chanel', 'perfumes', 'EDP', 'Bleu de Chanel', 'chanel-bleu-de-chanel-edp-100ml', 'HOMBRE', 100, 198000.00, 4, TRUE,
            'Amaderado aromático, elegante y versátil.', 'Pomelo, limón', 'Jengibre, nuez moscada', 'Sándalo, cedro'),
        ROW('lumiere', 'Chanel', 'perfumes', 'EDP', 'Coco Mademoiselle', 'chanel-coco-mademoiselle-edp-100ml', 'MUJER', 100, 205000.00, 2, TRUE,
            NULL, 'Naranja, bergamota', 'Rosa, jazmín', 'Pachulí, vetiver'),
        ROW('lumiere', 'Chanel', 'perfumes', 'EDT', 'Chance Eau Tendre', 'chanel-chance-eau-tendre-edt-100ml', 'MUJER', 100, 185000.00, 0, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('lumiere', 'Lancôme', 'perfumes', 'EDP', 'La Vie Est Belle', 'lancome-la-vie-est-belle-edp-100ml', 'MUJER', 100, 158000.00, 6, TRUE,
            'Gourmand dulce con iris y praliné.', 'Grosella negra, pera', 'Iris, jazmín', 'Praliné, vainilla'),
        ROW('lumiere', 'Lancôme', 'perfumes', 'EDP', 'Idôle', 'lancome-idole-edp-50ml', 'MUJER', 50, 129000.00, 3, TRUE,
            NULL, 'Pera, bergamota', 'Rosa, jazmín', 'Almizcle blanco, vainilla'),
        ROW('lumiere', 'Lancôme', 'decants', 'Decant', 'Idôle', 'lancome-idole-decant-10ml', 'MUJER', 10, 19000.00, 8, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('lumiere', 'Carolina Herrera', 'perfumes', 'EDP', 'Good Girl', 'carolina-herrera-good-girl-edp-80ml', 'MUJER', 80, 165000.00, 4, TRUE,
            NULL, 'Almendra, café', 'Tuberosa, jazmín sambac', 'Haba tonka, cacao'),
        ROW('lumiere', 'Carolina Herrera', 'perfumes', 'EDT', '212 VIP Men', 'carolina-herrera-212-vip-men-edt-100ml', 'HOMBRE', 100, 149000.00, 0, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('lumiere', 'Carolina Herrera', 'perfumes', 'EDT', 'Bad Boy', 'carolina-herrera-bad-boy-edt-100ml', 'HOMBRE', 100, 152000.00, 5, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('lumiere', 'Paco Rabanne', 'perfumes', 'EDT', '1 Million', 'paco-rabanne-1-million-edt-100ml', 'HOMBRE', 100, 139000.00, 7, TRUE,
            NULL, 'Mandarina, menta', 'Canela, rosa', 'Cuero, ámbar'),
        ROW('lumiere', 'Paco Rabanne', 'perfumes', 'EDP', 'Lady Million', 'paco-rabanne-lady-million-edp-80ml', 'MUJER', 80, 145000.00, 2, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('lumiere', 'Paco Rabanne', 'perfumes', 'EDT', 'Invictus', 'paco-rabanne-invictus-edt-100ml', 'HOMBRE', 100, 136000.00, 0, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('lumiere', 'Yves Saint Laurent', 'perfumes', 'EDP', 'Libre', 'yves-saint-laurent-libre-edp-90ml', 'MUJER', 90, 172000.00, 3, TRUE,
            NULL, 'Lavanda, mandarina', 'Azahar, jazmín', 'Vainilla, ámbar gris'),
        ROW('lumiere', 'Yves Saint Laurent', 'perfumes', 'EDP', 'Y', 'yves-saint-laurent-y-edp-100ml', 'HOMBRE', 100, 168000.00, 4, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('lumiere', 'Yves Saint Laurent', 'decants', 'Decant', 'Black Opium', 'yves-saint-laurent-black-opium-decant-10ml', 'MUJER', 10, 21000.00, 10, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('lumiere', 'Giorgio Armani', 'perfumes', 'EDT', 'Acqua di Giò', 'giorgio-armani-acqua-di-gio-edt-100ml', 'HOMBRE', 100, 155000.00, 5, TRUE,
            'Acuático y cítrico, un clásico de verano.', 'Lima, limón', 'Notas marinas, jazmín', 'Cedro, pachulí'),
        ROW('lumiere', 'Giorgio Armani', 'perfumes', 'EDP', 'Sì', 'giorgio-armani-si-edp-100ml', 'MUJER', 100, 162000.00, 1, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('lumiere', 'Jean Paul Gaultier', 'perfumes', 'EDT', 'Le Male', 'jean-paul-gaultier-le-male-edt-125ml', 'HOMBRE', 125, 147000.00, 3, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('lumiere', 'Jean Paul Gaultier', 'perfumes', 'EDP', 'Scandal', 'jean-paul-gaultier-scandal-edp-80ml', 'MUJER', 80, 154000.00, 0, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('lumiere', 'Versace', 'perfumes', 'EDT', 'Eros', 'versace-eros-edt-100ml', 'HOMBRE', 100, 138000.00, 6, TRUE,
            NULL, 'Menta, manzana verde', 'Haba tonka, geranio', 'Vainilla, cedro'),
        ROW('lumiere', 'Versace', 'perfumes', 'EDT', 'Bright Crystal', 'versace-bright-crystal-edt-90ml', 'MUJER', 90, 126000.00, 4, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('lumiere', 'Mugler', 'perfumes', 'EDP', 'Angel', 'mugler-angel-edp-100ml', 'MUJER', 100, 159000.00, 2, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('lumiere', 'Mugler', 'perfumes', 'EDP', 'Alien', 'mugler-alien-edp-60ml', 'MUJER', 60, 151000.00, 3, FALSE,
            'Inactivo: no tiene que aparecer en el catálogo público.', NULL, NULL, NULL),
        ROW('ambar', 'Lattafa', 'perfumes', 'EDP', 'Khamrah', 'lattafa-khamrah-edp-100ml', 'UNISEX', 100, 68000.00, 6, TRUE,
            'Especiado y dulce, con dátiles y canela.', 'Canela, nuez moscada', 'Dátil, praliné', 'Vainilla, haba tonka'),
        ROW('ambar', 'Lattafa', 'decants', 'Decant', 'Khamrah', 'lattafa-khamrah-decant-10ml', 'UNISEX', 10, 9000.00, 15, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('ambar', 'Lattafa', 'perfumes', 'EDP', 'Asad', 'lattafa-asad-edp-100ml', 'HOMBRE', 100, 59000.00, 0, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('ambar', 'Lattafa', 'perfumes', 'EDP', 'Yara', 'lattafa-yara-edp-100ml', 'MUJER', 100, 57000.00, 8, TRUE,
            NULL, 'Orquídea, heliotropo', 'Frutas tropicales', 'Vainilla, almizcle'),
        ROW('ambar', 'Armaf', 'perfumes', 'EDT', 'Club de Nuit Intense Man', 'armaf-club-de-nuit-intense-man-edt-105ml', 'HOMBRE', 105, 72000.00, 4, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('ambar', 'Afnan', 'perfumes', 'EDP', '9pm', 'afnan-9pm-edp-100ml', 'HOMBRE', 100, 64000.00, 3, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('ambar', 'Victoria''s Secret', 'body-splash', 'Body Splash', 'Bare Vanilla', 'victoria-s-secret-bare-vanilla-body-splash-250ml', 'MUJER', 250, 32000.00, 10, TRUE,
            NULL, NULL, NULL, NULL),
        ROW('ambar', 'Victoria''s Secret', 'body-splash', 'Body Splash', 'Velvet Petals', 'victoria-s-secret-velvet-petals-body-splash-250ml', 'MUJER', 250, 32000.00, 0, TRUE,
            NULL, NULL, NULL, NULL)
) AS d (perfumeria_slug, marca, categoria_slug, tipo, nombre, slug, genero, ml, precio, stock, activo,
        descripcion, notas_salida, notas_corazon, notas_fondo)
JOIN perfumerias p    ON p.slug = d.perfumeria_slug
JOIN marcas m         ON m.perfumeria_id = p.id AND m.nombre = d.marca
JOIN categorias c     ON c.perfumeria_id = p.id AND c.slug = d.categoria_slug
JOIN tipos_producto t ON t.perfumeria_id = p.id AND t.nombre = d.tipo
ON DUPLICATE KEY UPDATE
    marca_id         = m.id,
    categoria_id     = c.id,
    tipo_producto_id = t.id,
    nombre           = d.nombre,
    genero           = d.genero,
    mililitros       = d.ml,
    precio           = d.precio,
    stock            = d.stock,
    activo           = d.activo,
    descripcion      = d.descripcion,
    notas_salida     = d.notas_salida,
    notas_corazon    = d.notas_corazon,
    notas_fondo      = d.notas_fondo;
