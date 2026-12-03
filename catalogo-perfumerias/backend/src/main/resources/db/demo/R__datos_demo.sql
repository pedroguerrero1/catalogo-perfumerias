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
