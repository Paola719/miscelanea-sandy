# Miscelánea Sandy

Sistema web para el control de ventas e inventario de Miscelánea Sandy.

## Funciones

| Ruta | Qué hace | Roles |
|---|---|---|
| `/login` | Iniciar sesión | Todos |
| `/productos` | Catálogo con buscador, categorías y alerta de stock bajo | `ADMIN`, `OPERADOR` |
| `/productos/nuevo`, `/productos/{id}/editar` | Alta y edición de productos (con baja lógica desde el catálogo) | `ADMIN` |
| `/ventas/nueva` | Punto de venta | `ADMIN`, `OPERADOR` |
| `/ventas/{id}/nota` | Nota de venta imprimible | `ADMIN`, `OPERADOR` |
| `/ventas/hoy` | Ventas del día | `ADMIN` |
| `/ventas/corte` | Corte de caja por método de pago (`?fecha=AAAA-MM-DD`) | `ADMIN` |
| `/entradas/nueva` | Registrar entrada de mercancía | `ADMIN` |
| `/proveedores` | Listado, alta y edición de proveedores | `ADMIN` |

Los reportes y la administración de usuarios todavía no existen (el enlace "Reportes" no abre ninguna pantalla).

## Requisitos

- JDK 21
- MySQL en `localhost:3306`
- Maven no es obligatorio: el proyecto incluye el Maven Wrapper (`mvnw.cmd`)

## Variables de entorno

| Variable | Uso | Si falta |
|---|---|---|
| `DB_URL` | URL JDBC de la base | MySQL en `localhost:3306/miscelanea_sandy` |
| `PORT` | Puerto de la app | `8080` |
| `DB_USER` | Usuario de MySQL | `root` |
| `DB_PASSWORD` | Contraseña de MySQL | vacía |
| `ADMIN_PASSWORD` | Contraseña de `sandy.admin`, que se crea si no hay usuarios | no se crea la administradora |
| `OPERADOR_PASSWORD` | Contraseña de `cajero` (rol `OPERADOR`, para pruebas) | no se crea el cajero |

`cajero` solo se crea si ya existe algún usuario (por ejemplo, `sandy.admin`). Cambiar una variable no cambia la contraseña de un usuario ya creado.

En PowerShell, para la sesión actual:

```powershell
$env:DB_USER = "root"
$env:DB_PASSWORD = "<contraseña de MySQL>"
$env:ADMIN_PASSWORD = "<contraseña para sandy.admin>"
$env:OPERADOR_PASSWORD = "<contraseña para cajero>"
```

## Cómo correr la app

La base de datos se crea una sola vez; las tablas se crean al arrancar con `schema.sql`.

```powershell
mysql -u root -p -e "CREATE DATABASE miscelanea_sandy CHARACTER SET utf8mb4;"
.\mvnw.cmd spring-boot:run
```

La app queda en http://localhost:8080.

## Despliegue en la nube

La app se despliega en Render (Web Service con Docker, plan gratis) usando el `Dockerfile` del proyecto, con una base TiDB Cloud Starter.

### 1. Crear la base en TiDB

En el editor SQL de TiDB Cloud, una sola vez y **antes** del primer arranque:

```sql
CREATE DATABASE miscelanea_sandy CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

El `COLLATE` es necesario: por defecto TiDB distingue mayúsculas y acentos, a diferencia de MySQL. Las tablas se crean al arrancar con `schema.sql`.

### 2. Variables de entorno en Render

| Variable | Valor |
|---|---|
| `DB_URL` | `jdbc:mysql://HOST:4000/miscelanea_sandy?sslMode=VERIFY_IDENTITY&serverTimezone=America/Mexico_City` |
| `DB_USER` | Usuario que muestra TiDB Cloud, con su prefijo (`PREFIJO.root`) |
| `DB_PASSWORD` | Contraseña de la base |
| `ADMIN_PASSWORD` | Contraseña para `sandy.admin` |
| `OPERADOR_PASSWORD` | Contraseña para `cajero` (opcional) |
| `PORT` | No se captura: Render la define sola (por defecto `8080`) |

`cajero` se crea en el mismo arranque que `sandy.admin` si ambas contraseñas están definidas. Los valores se capturan en el panel de Render, nunca en archivos del repositorio.

La imagen ya trae la zona horaria de México y los límites de memoria; no hay que configurarlos.

TiDB no asigna los identificadores siempre de forma consecutiva: es normal ver saltos en los id.

### 3. Probar la imagen en la computadora

Requiere Docker Desktop abierto. Con las variables definidas en la sesión de PowerShell (`-e NOMBRE` pasa su valor sin escribirlo en el comando):

```powershell
docker build -t miscelanea-sandy .
docker run --rm -p 8080:8080 -e DB_URL -e DB_USER -e DB_PASSWORD -e ADMIN_PASSWORD -e OPERADOR_PASSWORD miscelanea-sandy
```

Dentro del contenedor, `localhost` no es la computadora: `DB_URL` debe apuntar a TiDB o, para usar el MySQL local, a `host.docker.internal` (el usuario de MySQL debe aceptar conexiones desde ahí). Se detiene con `Ctrl+C`.

## Cómo correr las pruebas

No necesitan MySQL ni variables de entorno: usan H2 en memoria (perfil `test`).

```powershell
.\mvnw.cmd test
```
