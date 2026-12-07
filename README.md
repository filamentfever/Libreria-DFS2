# Librería Juanin

Tienda online de librería y papelería (cuadernos, lápices, resmas, libros, estuches, etc.). El cliente puede ver el catálogo, filtrar y buscar, armar su carrito, pagar con tarjeta o transferencia y elegir si le despachan a domicilio o retira en una sucursal. También hay un panel de administración para manejar el inventario, los pedidos y los reportes.

Está dividido en dos partes que se levantan por separado:

- **Backend**: microservicios en Java con Spring Boot.
- **Frontend**: una SPA en React con TypeScript.

El front nunca habla directo con los microservicios: todo pasa por un API Gateway.

## Cómo está armado

En vez de un solo backend grande, cada parte del negocio es un servicio aparte, con su puerto y su propia base de datos:

```
React (5173)  ->  API Gateway (8080)  ->  microservicios de negocio
                         |
                      Eureka (8761)  <- cada servicio se registra aquí
```

- **Eureka** funciona como directorio: cada servicio se registra al arrancar y el Gateway los encuentra por nombre, sin depender de puertos.
- **Gateway** es la única entrada. Recibe la petición de React, mira la ruta (`/api/productos/...`, `/api/pedidos/...`) y la manda al servicio que corresponde. También maneja el CORS y deduplica los encabezados que agregan los servicios.
- **Config Server** (opcional) sirve configuración centralizada desde `config-repo`; los servicios funcionan igual sin él.
- Entre servicios se llaman con **OpenFeign** (por ejemplo, pedidos le pide stock a catálogo y cobra a través de pagos).
- Cada servicio sigue la misma estructura: Controller -> Service -> Repository, con DTOs para lo que entra y sale por la API.

### Servicios

| Servicio | Puerto | Base de datos | Qué hace |
|---|---|---|---|
| `codigoms_eureka` | 8761 | — | Registro de servicios |
| `codigoms_config_server` | 8888 | — | Configuración centralizada (opcional) |
| `codigoms_gateway` | 8080 | — | Punto de entrada único |
| `codigoms_usuarios` | 8081 | `libreria_usuarios` | Registro, login, recuperar clave, perfil y direcciones |
| `codigoms_catalogo` | 8097 | `libreria_catalogo` | Productos, categorías, búsqueda, stock e inventario |
| `codigoms_carrito` | 8083 | `libreria_carrito` | Carrito de cada usuario |
| `codigoms_pagos` | 8084 | `libreria_pagos` | Pago con tarjeta (simulado), cupones y datos de transferencia |
| `codigoms_pedidos` | 8085 | `libreria_pedidos` | Checkout y pedidos |
| `codigoms_envios` | 8086 | `libreria_envios` | Cotización de despacho, seguimiento y puntos de retiro |
| `codigoms_resenas` | 8087 | `libreria_resenas` | Reseñas y promedio de valoración |
| `codigoms_notificaciones` | 8088 | `libreria_notificaciones` | Cola de correos (registro, pedido, alertas) |
| `codigoms_admin` | 8089 | `libreria_admin` | Dashboard, ventas, stock y reportes |

Los módulos `seguridad-jwt`, `seguridad-admin` y `seguridad-servicio` son librerías compartidas (no se levantan solas): exponen el filtro, el validador de tokens, la anotación `@RequiereAcceso` y el filtro/interceptor del token de servicio.

### Cómo es una compra

El front envía `POST /api/pedidos` con el carrito, el medio de pago y un **identificador de intento** (`intentoCompra`). El servicio de pedidos:

1. Lee el carrito y vuelve a calcular precios, cupón y despacho.
2. Compara el total con el que vio el cliente (`totalEsperado`); si cambió, corta.
3. Crea el pedido y **reserva el stock** en catálogo.
4. Recién entonces cobra en pagos (si es tarjeta).
5. Si el cobro se rechaza, **devuelve el stock** y el pedido no queda (rollback).
6. Si todo sale bien, marca el pedido como `NUEVO`, guarda el código de autorización y vacía el carrito.

El checkout es **idempotente**: repetir el mismo `intentoCompra` devuelve el pedido ya creado en vez de cobrar o descontar dos veces. El detalle del arreglo (stock bloqueado, cobros sin pedido, reintentos) está en [CAMBIOS.md](CAMBIOS.md).

## Qué hay en el repo

```
libreria-microservicios/   backend (parent pom + 12 módulos + 3 librerías de seguridad)
tienda-react/              frontend en React + TypeScript + Vite
README.md                  este archivo
CAMBIOS.md                 detalle del fix del checkout y del stock
.gitignore                 ignora node_modules, target, dist, coverage, .env y logs
```

El repo se guarda **sin dependencias ni artefactos generados**. Después de clonarlo hay que ejecutar `npm install` y compilar con Maven (ver más abajo).

## Tecnologías

- Java 21, Spring Boot 4.0.5, Spring Cloud 2025.1.2 (Eureka, Gateway, OpenFeign, Config)
- Spring Data JPA con MySQL/MariaDB (`ddl-auto=update`: las tablas se crean/ajustan solas)
- JWT (HS256) para las sesiones de cliente y del panel admin
- JUnit 5, Mockito y AssertJ para las pruebas unitarias
- React 19, TypeScript 7, Vite 8, react-router 8
- Tailwind CSS 3 + shadcn/ui + lucide-react
- Vitest + Testing Library para las pruebas del front y oxlint para el lint

## Autenticación con JWT

- `POST /api/usuarios/login` y `POST /api/usuarios/registro` devuelven
  `{ token, tipo: "Bearer", expiraEn, usuario }`. El front guarda el token y lo envía en
  `Authorization: Bearer <token>`.
- Las modificaciones de cuenta y direcciones (`PUT /api/usuarios/{id}` y las rutas de
  `/direcciones`) exigen un JWT válido del mismo usuario. Las consultas siguen siendo públicas
  para no romper las llamadas entre microservicios ni el flujo de invitado.
- El panel admin (`/api/admin/**` y los endpoints de stock) usa el mismo mecanismo: el token
  se obtiene en `POST /api/admin/acceso` y su rol es `ADMIN` o `STOCK_INTERNO`.
- Secretos por variable de entorno:
  - `APP_JWT_SECRET`: firma de las sesiones de cliente (mínimo 32 caracteres). Tiene un valor
    de desarrollo por defecto; **cámbialo en producción**.
  - `APP_ADMIN_SECRET`: firma de las sesiones administrativas (mínimo 32 caracteres).
  - `APP_JWT_DURACION`: duración del token de cliente en segundos (por defecto 28800 = 8 h).

### Token de servicio entre microservicios

Además del JWT del usuario, cada petición interna lleva un **token de servicio** (máquina a máquina)
en la cabecera propia `X-Servicio-Token`. Así, aunque alguien conozca el puerto interno de un
servicio, no puede invocarlo saltándose el Gateway.

- El **Gateway** valida el JWT del usuario, elimina cualquier `X-Servicio-Token` que venga del
  cliente y emite uno nuevo para cada petición reenviada.
- Cada microservicio exige el token con un filtro global. Si falta o no es válido responde
  `401`; si el servicio no tiene configurado el secreto responde `503`.
- Las llamadas **OpenFeign** entre servicios añaden el token automáticamente con un interceptor.
- El token es un JWT HS256 con audiencia `SERVICIO` y roles `SERVICIO` y `STOCK_INTERNO`, y dura
  **60 segundos** (`app.servicio.duracion-segundos`), de modo que un token filtrado deja de servir
  casi de inmediato. No reemplaza al JWT del usuario: son capas distintas.
- Secreto compartido por variable de entorno:
  - `APP_SERVICE_SECRET`: firma del token de servicio (mínimo 32 caracteres). Tiene un valor de
    desarrollo por defecto; **cámbialo en producción** y usa el mismo en todos los servicios.
- Para desactivar la exigencia en un entorno controlado (por ejemplo, pruebas locales aisladas):
  `app.servicio.exigir-token=false`. Por defecto está activa.
- Rutas de infraestructura (`/actuator/**`, Swagger) y los preflight `OPTIONS` quedan fuera del
  filtro.

## API principal

Todo entra por el Gateway (`http://localhost:8080`).

| Ruta | Servicio | Para qué |
|---|---|---|
| `GET /api/productos`, `/categorias`, `/sugerencias`, `/slug/{slug}` | catálogo | Catálogo público |
| `POST/PUT/DELETE /api/productos/**`, `PATCH /{id}/stock` | catálogo | Administración de productos (rol `ADMIN`) |
| `POST /api/productos/stock/lote/descontar-stock` | catálogo | Reserva de stock del checkout (`STOCK_INTERNO`) |
| `POST /api/productos/stock/lote/reponer-stock` | catálogo | Compensación si el pago falla (`STOCK_INTERNO`) |
| `POST /api/carritos`, `POST /{id}/items`, `PATCH/DELETE /{id}/items/{itemId}` | carrito | Carrito |
| `POST /api/pedidos`, `GET /api/pedidos/usuario/{usuario}` | pedidos | Checkout e historial |
| `PATCH /api/pedidos/{id}/estado`, `PUT /{id}/comprobante-transferencia` | pedidos | Gestión del pedido |
| `POST /api/pagos/tarjeta`, `GET /api/pagos/cupones/{codigo}` | pagos | Cobro simulado y cupones |
| `GET /api/envios/cotizacion`, `GET/POST /api/retiros/**` | envíos | Despacho y puntos de retiro |
| `POST /api/resenas`, `GET /api/resenas/producto/{id}` | reseñas | Reseñas por producto |
| `POST /api/notificaciones/**` | notificaciones | Cola de correos |
| `POST /api/admin/acceso`, `GET /api/admin/dashboard`, `/ventas`, `/stock`, `/reportes/**` | admin | Panel de administración |

## Cómo correrlo

Necesitas JDK 21, Maven, Node.js y MySQL o MariaDB encendido (con XAMPP funciona). Las bases `libreria_*` se crean solas la primera vez, y el usuario por defecto es `root` sin clave (se puede cambiar con las variables `DB_USER` y `DB_PASSWORD`).

**Backend.** El orden importa: Eureka primero, el Gateway al final y los de negocio en el medio, cada uno en su terminal.

```bash
cd libreria-microservicios/codigoms_eureka && mvn spring-boot:run
# luego: usuarios, catalogo, carrito, pagos, pedidos, envios, resenas, notificaciones, admin
# (config_server es opcional)
cd libreria-microservicios/codigoms_gateway && mvn spring-boot:run
```

Los servicios demoran unos 30 segundos en aparecer en Eureka (`http://localhost:8761`). Hasta entonces el Gateway responde 503.

Si vas a usar secretos propios, define `APP_JWT_SECRET`, `APP_ADMIN_SECRET` y `APP_SERVICE_SECRET` (mínimo 32 caracteres cada uno) en el entorno **antes** de arrancar los servicios. El Gateway y todos los microservicios deben compartir los mismos valores.

**Frontend.**

```bash
cd tienda-react
npm install
npm run dev
```

Queda en `http://localhost:5173`. La URL del backend sale de `VITE_API_URL` (hay un `.env.example` de referencia) y por defecto apunta al Gateway en `http://localhost:8080`. En PowerShell, si `npm` da error de scripts, usa `npm.cmd` o la terminal de cmd.

**Tests.**

```bash
cd libreria-microservicios && mvn test     # backend
cd tienda-react && npm test                # frontend (Vitest)
cd tienda-react && npm run lint            # oxlint
cd tienda-react && npm run build           # tsc -b + vite build
```

## Cosas útiles al probar

- Al abrir el front se crea/recupera solo un usuario de prueba (`demo` / `demo@libreria.cl` / `Demo1234!`) con su carrito, así que se puede comprar sin registrarse. Si no hay sesión, la app usa un invitado (`invitado_xxxx`).
- El pago con tarjeta es simulado: una tarjeta que termina en `0000` da saldo insuficiente y una que termina en `9999` da error temporal. Cualquier otra valida bien.
- Los datos de ejemplo se cargan solo si la base está vacía: 6 productos de catálogo, el cupón `VUELTAACLASES` (15 %) y 4 puntos de retiro (uno inactivo a propósito).
- Los correos salen en modo `simulado` (solo se registran). Para enviarlos de verdad hay que cambiar `app.correo.modo` a `smtp` en `codigoms_notificaciones` y configurar el correo.
- Rutas del front: `/`, `/catalogo`, `/producto/:slug`, `/carrito`, `/favoritos`, `/pedidos`, `/perfil`, `/contacto` y el panel `/adm`.

## Limitaciones conocidas

- Cada servicio tiene su propia base, así que no hay una transacción distribuida que cubra todo el checkout. Se mitiga con el orden pedido -> stock -> cobro, la compensación de stock y la idempotencia por `intentoCompra`/`referencia`, pero una caída entre servicios puede requerir conciliación manual.
- Los favoritos se guardan en el navegador, no hay servicio para eso en el backend.
- El pago y el envío de correos están simulados.
- No hay reintentos automáticos de la cola de correos ni monitoreo; si un servicio se cae, el Gateway responde 503 hasta que vuelva a registrarse en Eureka.

## Integrantes

- Martina Córdova
- Fabián Millar
- Ignacio Retamal
