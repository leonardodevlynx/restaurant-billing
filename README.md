# Restaurant Billing

API REST para gestionar mesas, pedidos y comprobantes de pago (boletas y facturas) de un
restaurante en Perú. El frontend está en
[restaurant-frontend](https://github.com/leonardodevlynx/restaurant-frontend).

**Stack:** Java 21, Spring Boot 3.5, Spring Security (JWT), PostgreSQL 15, Flyway, MapStruct, JUnit 5, Mockito,
Testcontainers, Docker y GitHub Actions.

> **Estado:** los comprobantes se numeran y se guardan como `PENDIENTE_ENVIO`. El envío
> electrónico a SUNAT (XML UBL 2.1, firma digital y CDR) todavía no está implementado.

## Arquitectura

Arquitectura hexagonal: las dependencias apuntan siempre hacia el dominio.

```mermaid
flowchart LR
    C[Controllers REST] --> I[Puertos de entrada<br/>UseCases]
    I -. implementados por .-> S[Services]
    S --> D[Modelo de dominio]
    S --> O[Puertos de salida]
    O -. implementados por .-> P[Adaptador JPA] --> DB[(PostgreSQL)]
    O -. implementados por .-> A[Adaptador ApiInti] --> X[Consulta DNI/RUC]
```

```
domain          Modelos, puertos y excepciones de negocio, sin Spring ni JPA
application     Casos de uso, DTO y mappers
infrastructure  Controllers, manejo de errores, persistencia y clientes HTTP
```

## Reglas de negocio principales

- Una mesa tiene como máximo un pedido activo; se ocupa al crearlo y se libera al cancelar o facturar.
- Flujo del pedido: `PENDIENTE → PREPARANDO → ENTREGADO → POR_PAGAR → FACTURADO`.
- Se agregan productos hasta pedir la cuenta; si el pedido ya se entregó, vuelve a `PREPARANDO`.
- Repetir un producto con la misma observación y precio suma la cantidad en la misma línea.
- Solo en `PENDIENTE` se quitan productos o se cancela. Un pedido vacío no puede avanzar.
- Cancelar conserva el pedido como `CANCELADO`, no lo borra.
- El estado de una mesa con pedido activo no se puede cambiar a mano.
- `FACTURADO` solo se alcanza al emitir un comprobante.
- La factura exige RUC y razón social; en la boleta el DNI es opcional.
- Un producto agotado se ve en la carta, pero no se puede pedir.
- Productos y mesas se retiran, no se borran: los pedidos anteriores los conservan.
- El IGV se programa con fecha de inicio. Cada comprobante guarda la tasa con la que se emitió.
- Los cambios de administración, las cancelaciones y los comprobantes quedan en un registro de auditoría.

## Seguridad

`POST /auth/login` devuelve un JWT firmado (HS256) que dura 8 horas y se envía en
`Authorization: Bearer <token>`. Solo el login, `/actuator/health` y Swagger son públicos.

| Acción                                         | MOZO | CAJERO | ADMIN |
| ---------------------------------------------- | :--: | :----: | :---: |
| Consultar mesas, productos y pedidos           |  Sí  |   Sí   |  Sí   |
| Crear, modificar, avanzar o cancelar pedidos   |  Sí  |   No   |  Sí   |
| Reservar o liberar mesas                       |  Sí  |   No   |  Sí   |
| Emitir comprobantes y consultar DNI/RUC        |  No  |   Sí   |  Sí   |
| Administrar carta, mesas, usuarios, datos e IGV |  No  |   No   |  Sí   |
| Consultar la auditoría                         |  No  |   No   |  Sí   |

Tras 5 contraseñas incorrectas seguidas, ese usuario espera 5 minutos (`429`). Al desactivar a
alguien o cambiar su rol, su sesión abierta deja de servir en la siguiente petición.

El perfil `dev` (por defecto en local y en Docker Compose) crea tres usuarios de prueba:

| Usuario  | Contraseña    |
| -------- | ------------- |
| `admin`  | `admin-demo`  |
| `mozo`   | `mozo-demo`   |
| `cajero` | `cajero-demo` |

La imagen Docker usa por defecto el perfil
`prod`, que no los crea y no arranca sin `JWT_SECRET`.

## Cómo ejecutarlo

Todo en contenedores (solo requiere Docker):

```bash
docker compose --profile app up --build
```

Para desarrollo, con la base de datos en Docker y la API en local (requiere Java 21):

```bash
docker compose up -d
./mvnw spring-boot:run
```

- API: `http://localhost:8080/api`
- Swagger UI: `http://localhost:8080/api/swagger-ui.html`
- Estado: `http://localhost:8080/api/actuator/health`

### Variables de entorno

| Variable        | Uso                                                                               |
| --------------- | --------------------------------------------------------------------------------- |
| `JWT_SECRET`    | Clave para firmar los tokens, de 32 caracteres o más. Obligatoria en `prod`; en `dev`, si falta, se genera una temporal y las sesiones se pierden al reiniciar. |
| `SEGURIDAD_USUARIOSINICIALES_0_USERNAME`, `_PASSWORD`, `_NOMBRE`, `_ROL` | Usuario que se crea al arrancar si no existe. Para más usuarios, `_1_`, `_2_`... |
| `APIINTI_TOKEN` | Token de [ApiInti](https://app.apiinti.dev) para consultar DNI y RUC. Es opcional: sin él, esas consultas responden 503 y el resto funciona. |

## Endpoints

| Método | Ruta                                  | Descripción                          |
| ------ | ------------------------------------- | ------------------------------------ |
| POST   | `/auth/login`                         | Iniciar sesión                       |
| GET    | `/mesas`, `/mesas/{id}`, `/mesas/disponibles` | Consultar mesas              |
| GET    | `/mesas/todas`                        | Mesas, incluidas las retiradas       |
| POST   | `/mesas`                              | Crear mesa                           |
| PUT    | `/mesas/{id}`                         | Cambiar número, capacidad y zona     |
| PATCH  | `/mesas/{id}/activa?valor=false`      | Retirar o devolver una mesa          |
| PATCH  | `/mesas/{id}/estado?estado=RESERVADA` | Reservar o liberar una mesa          |
| GET    | `/productos`, `/productos/{id}`, `/productos/disponibles` | Consultar productos |
| GET    | `/productos/todos`                    | Productos, incluidos los retirados   |
| POST   | `/productos`                          | Crear producto                       |
| PUT    | `/productos/{id}`                     | Actualizar producto                  |
| PATCH  | `/productos/{id}/disponible?valor=false` | Marcar agotado o disponible       |
| PATCH  | `/productos/{id}/activo?valor=false`  | Retirar o devolver a la carta        |
| GET, POST | `/categorias`                      | Consultar y crear categorías         |
| PUT, DELETE | `/categorias/{id}`               | Renombrar o eliminar una categoría   |
| PUT    | `/categorias/orden`                   | Ordenar las categorías               |
| GET    | `/pedidos/activos`, `/pedidos/{id}`   | Consultar pedidos                    |
| POST   | `/pedidos`                            | Abrir un pedido en una mesa          |
| POST   | `/pedidos/{id}/detalles`              | Agregar un producto                  |
| DELETE | `/pedidos/{id}/detalles/{detalleId}`  | Quitar un producto                   |
| PATCH  | `/pedidos/{id}/avanzar-estado`        | Pasar al siguiente estado            |
| PATCH  | `/pedidos/{id}/cancelar`              | Cancelar el pedido                   |
| POST   | `/comprobantes`                       | Emitir boleta o factura              |
| GET    | `/comprobantes/{id}`                  | Consultar comprobante                |
| POST   | `/comprobantes/{id}/reenviar`         | Volver a marcar como pendiente de envío |
| GET, POST | `/usuarios`                        | Consultar y crear usuarios           |
| PUT    | `/usuarios/{id}`, `/usuarios/{id}/password` | Cambiar datos o contraseña     |
| PATCH  | `/usuarios/{id}/activo?valor=false`   | Desactivar o activar                 |
| GET, PUT | `/configuracion/restaurante`        | Datos del restaurante                |
| GET, POST | `/configuracion/igv`               | Consultar y programar tasas de IGV   |
| DELETE | `/configuracion/igv/{id}`             | Quitar una tasa que aún no rige      |
| GET    | `/auditoria?pagina=0&tamano=50`       | Consultar la auditoría               |
| GET    | `/consultas/dni/{dni}`, `/consultas/ruc/{ruc}` | Consultar datos del cliente |

Los errores de negocio responden con un código estable:

```json
{
  "codigo": "MESA_CON_PEDIDO_ACTIVO",
  "mensaje": "La mesa 5 ya tiene un pedido en curso",
  "status": 400,
  "timestamp": "2026-12-28T15:40:00"
}
```

## Tests

```bash
./mvnw verify
```

Requiere Docker en ejecución: los tests de integración levantan un PostgreSQL desechable con
Testcontainers, sin tocar la base de datos de desarrollo. La suite cubre los servicios
(Mockito), los permisos de cada rol, los controllers (`@WebMvcTest`), el cliente de ApiInti (servidor HTTP simulado) y el
flujo completo de pedido a comprobante.
