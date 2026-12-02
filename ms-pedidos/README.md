
# Microservicio de Pedidos - TiendaPC

## 1. Descripción

Microservicio desarrollado con Java y Spring Boot para gestionar los pedidos de una tienda de componentes de computadores.

Permite crear, consultar, actualizar y eliminar pedidos, incluyendo sus respectivos detalles.

Durante la Evaluación Parcial 3 se incorporó la integración con Azure Queue Storage para publicar eventos de manera asíncrona cuando se registra un nuevo pedido.

## 2. Tecnologías utilizadas

- Java 21.
- Spring Boot 4.0.8.
- Spring Data JPA.
- MySQL 8.4.
- Maven.
- Jakarta Validation.
- Docker.
- Docker Swarm.
- Azure Queue Storage.
- Microsoft Entra ID.
- GitHub Actions.

## 3. Configuración

| Parámetro | Valor |
|---|---|
| Puerto | 8085 |
| Base de datos | tienda_pedidos_db |
| Endpoint principal | /api/pedidos |
| URL local | http://localhost:8085/api/pedidos |
| Cola Azure | pedidos-creados |
| Evento | PEDIDO_CREADO |

## 4. Funcionalidades

- Crear pedidos.
- Registrar detalles de productos asociados.
- Consultar todos los pedidos.
- Buscar pedidos por ID.
- Consultar pedidos de un usuario.
- Filtrar pedidos por estado.
- Actualizar el estado de un pedido.
- Eliminar pedidos.
- Publicar eventos en Azure Queue Storage cuando la integración cloud está habilitada.

El estado inicial de los pedidos es PENDIENTE.

## 5. Endpoints REST

| Método | Endpoint | Descripción |
|---|---|---|
| POST | /api/pedidos | Crear pedido |
| GET | /api/pedidos | Listar pedidos |
| GET | /api/pedidos/{id} | Buscar pedido por ID |
| GET | /api/pedidos/usuario/{usuarioId} | Buscar pedidos por usuario |
| GET | /api/pedidos/estado/{estado} | Buscar pedidos por estado |
| GET | /api/pedidos/usuario/{usuarioId}/estado/{estado} | Filtrar por usuario y estado |
| PUT | /api/pedidos/{id}/estado | Actualizar estado |
| DELETE | /api/pedidos/{id} | Eliminar pedido |

## 6. Ejemplo de creación de pedido

POST /api/pedidos

```json
{
    "usuarioId": 1,
    "total": 300000,
    "detalles": [
        {
            "productoId": 1,
            "cantidad": 2,
            "precioUnitario": 150000
        }
    ]
}
```

Respuesta obtenida durante las pruebas en Azure:

```json
{
    "id": 3,
    "usuarioId": 1,
    "total": 300000,
    "estado": "PENDIENTE",
    "fechaPedido": "2026-12-02T17:23:49.991048474",
    "detalles": [
        {
            "id": 3,
            "productoId": 1,
            "cantidad": 2,
            "precioUnitario": 150000
        }
    ]
}
```

Código HTTP: 201 Created.

El identificador y la fecha son generados por la aplicación.

## 7. Actualización de estado

PUT /api/pedidos/3/estado

```json
{
    "estado": "ENVIADO"
}
```

## 8. Base de datos

El microservicio utiliza una base de datos independiente denominada:

```sql
CREATE DATABASE IF NOT EXISTS tienda_pedidos_db;
```

Las entidades principales son Pedido y DetallePedido.

Un pedido puede contener múltiples detalles de productos.

Spring Data JPA y Hibernate se encargan de la persistencia de los registros.

## 9. Ejecución local

Configurar las variables de entorno correspondientes a MySQL.

```powershell
$env:DB_USERNAME = "tiendapc"
$env:DB_PASSWORD = Read-Host "Contraseña MySQL" -MaskInput
```

La opción -MaskInput requiere PowerShell 7.

Ejecutar desde la carpeta ms-pedidos:

```powershell
mvn spring-boot:run
```

Consultar el endpoint:

```powershell
curl.exe -i http://localhost:8085/api/pedidos
```

La integración con Azure Queue Storage permanece deshabilitada por defecto en el entorno local.

## 10. Dockerización

El microservicio cuenta con un Dockerfile que utiliza una construcción de múltiples etapas.

La primera etapa compila el proyecto mediante Maven y Java 21.

La segunda etapa ejecuta el archivo JAR utilizando un entorno Java Runtime.

Construir la imagen:

```powershell
docker build -t ms-pedidos:1.0 .
```

Desde la raíz del repositorio, iniciar el entorno Docker Compose previamente configurado:

```powershell
docker compose up -d
```

Consultar los registros:

```powershell
docker compose logs --tail 50 ms-pedidos
```

## 11. Integración con Azure Queue Storage

El microservicio de pedidos actúa como productor de mensajes.

Cuando se registra un pedido y la integración cloud está habilitada, se publica un evento en la cola pedidos-creados.

Ejemplo del evento:

```json
{
    "evento": "PEDIDO_CREADO",
    "pedidoId": 3,
    "usuarioId": 1,
    "total": 300000,
    "estado": "PENDIENTE",
    "fechaEvento": "2026-12-02T17:23:50Z"
}
```

El evento se transmite utilizando codificación Base64.

La configuración se administra mediante las siguientes variables:

| Variable | Descripción |
|---|---|
| AZURE_QUEUE_ENABLED | Habilita la publicación de eventos |
| AZURE_QUEUE_ENDPOINT | Endpoint de Azure Queue Storage |
| AZURE_QUEUE_NAME | Nombre de la cola |
| AZURE_CLIENT_ID | Identificador de la identidad administrada |

En el entorno Azure:

```text
AZURE_QUEUE_ENABLED=true
AZURE_QUEUE_NAME=pedidos-creados
```

La identidad administrada dispone del rol Storage Queue Data Message Sender para publicar mensajes.

No se utilizan claves compartidas de almacenamiento en el productor.

## 12. Integración con Azure Functions

El flujo de procesamiento implementado es:

```mermaid
flowchart TD
    A[Solicitud de pedido] --> B[API Gateway NGINX]
    B --> C[ms-pedidos]
    C --> D[(MySQL)]
    C --> E[Azure Queue Storage]
    E --> F[Azure Functions]
    F -->|Consultar usuario| B
    F -->|Registrar notificacion| B
    B --> G[ms-usuarios]
    B --> H[ms-notificaciones]
    H --> D
```

Azure Functions consume los eventos de la cola y consulta el correo electrónico del usuario mediante el API Gateway.

Posteriormente solicita el registro de una notificación asociada al identificador del pedido.

La prevención de notificaciones duplicadas se realiza en ms-notificaciones.

## 13. Despliegue en Microsoft Azure

El microservicio se encuentra desplegado en Docker Swarm.

Configuración:

- Grupo de recursos: rg-tiendapc-ep3.
- Registro de imágenes: acrtiendapcep3.azurecr.io.
- Servicio Swarm: tiendapc_ms-pedidos.
- Red privada: tiendapc-cloud.
- Puerto interno: 8085.

El despliegue se realiza automáticamente mediante GitHub Actions.

Las imágenes publicadas utilizan el SHA del commit como etiqueta.

Las credenciales de MySQL se administran mediante Docker Secrets.

El puerto del microservicio no se publica directamente hacia Internet.

Las solicitudes se realizan a través del API Gateway desde orígenes autorizados.

## 14. Pruebas realizadas

| Prueba | Resultado |
|---|---|
| Compilación mediante Maven | Correcta |
| Construcción de imagen Docker | Correcta |
| Pipeline CI/CD | Success |
| Despliegue en Azure Swarm | Correcto |
| Creación de pedido | HTTP 201 |
| Publicación del evento | Correcta |
| Consumo mediante Azure Functions | Correcto |
| Generación de notificación | Correcta |
| Procesamiento de evento repetido | Correcto |
| Notificaciones duplicadas generadas | 0 |

## 15. Alcance y limitaciones

El microservicio registra pedidos y publica eventos para el procesamiento automático de notificaciones.

La integración automática con pagos, descuentos de inventario y envíos no forma parte del flujo implementado actualmente.

El procesamiento de notificaciones no bloquea la espera por una respuesta de Azure Functions.

## 16. Documentación general

Consultar el [README principal](../README.md) para obtener información sobre:

- Arquitectura completa.
- Docker Compose.
- Docker Swarm.
- Infraestructura Azure.
- Pipelines CI/CD.
- API Gateway.
- Azure Functions.
- Seguridad y pruebas de integración.

---

Proyecto académico TiendaPC - Evaluación Parcial 3.

Asignatura: JVY0101.

Java: Diseño y Construcción de Soluciones Nativas en Nube.
