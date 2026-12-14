# MySQL local (desarrollo)

Cómo preparar la base de datos en una máquina nueva (D-019). Se hace una sola vez.

## 1. Servicio
MySQL Server 8.4 instalado como servicio `MySQL84`, puerto 3306.
```powershell
Start-Service MySQL84   # PowerShell como administrador
```

## 2. Bases y usuario
Ejecutar como `root` (Workbench o `mysql -u root -p`). Reemplazar `<contraseña>` en el momento; no se guarda en ningún archivo.
```sql
CREATE DATABASE catalogo_perfumerias CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE catalogo_test        CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE USER 'catalogo'@'localhost' IDENTIFIED BY '<contraseña>';
GRANT ALL PRIVILEGES ON catalogo_perfumerias.* TO 'catalogo'@'localhost';
GRANT ALL PRIVILEGES ON catalogo_test.*        TO 'catalogo'@'localhost';
```
- `catalogo_perfumerias`: la base de la aplicación.
- `catalogo_test`: la usan los tests que necesitan base (sin Testcontainers, D-019).
- El usuario `catalogo` solo tiene permisos sobre esas dos bases: si se filtran sus credenciales, el resto del servidor queda a salvo.

## 3. Conexión desde el backend
Spring lee `DB_URL`, `DB_USUARIO` y `DB_CONTRASENA`. Pueden venir de:
- variables de entorno (tienen prioridad), o
- `backend/.env` (en `.gitignore`), copiado de `.env.example`.

La contraseña se carga como variable de entorno, no en archivos:
```powershell
$env:DB_CONTRASENA = '...'   # solo para esta terminal
```

## 4. Qué base usa cada cosa
- La app (`spring-boot:run`) usa `catalogo_perfumerias`. En local se corre siempre con el perfil `dev`: esa base tiene aplicados los datos de demo (D-020) y, sin el perfil, Flyway falla con "applied migration not resolved locally".
- Los tests usan el perfil `test` (`src/test/resources/application-test.yml`) y la base `catalogo_test`. Se puede cambiar con la variable `DB_URL_TEST`.
