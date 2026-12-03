# Miscelánea Sandy

Sistema web para el control de ventas e inventario de Miscelánea Sandy.

> En desarrollo: todavía faltan las vistas, así que las pantallas no se pueden usar.

## Requisitos

- JDK 21
- MySQL en `localhost:3306`
- Maven no es obligatorio: el proyecto incluye el Maven Wrapper (`mvnw.cmd`)

## Variables de entorno

| Variable | Uso | Si falta |
|---|---|---|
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

## Cómo correr las pruebas

No necesitan MySQL ni variables de entorno: usan H2 en memoria (perfil `test`).

```powershell
.\mvnw.cmd test
```
