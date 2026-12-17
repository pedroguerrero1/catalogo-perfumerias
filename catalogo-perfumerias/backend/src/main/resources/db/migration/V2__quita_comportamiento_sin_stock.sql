-- V2: quita la configuración del botón de WhatsApp sin stock (D-036).
-- El catálogo ya no tiene botón de consulta por WhatsApp en cada producto, así que la opción no decide nada.
-- Las migraciones aplicadas no se editan (D-019): el cambio va en una nueva.
-- El CHECK se borra antes que la columna porque MySQL no deja borrar una columna que una restricción usa.

ALTER TABLE perfumerias
    DROP CHECK ck_perfumerias_sin_stock,
    DROP COLUMN comportamiento_sin_stock;
