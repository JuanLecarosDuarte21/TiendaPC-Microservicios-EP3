
# Microservicio de Notificaciones - TiendaPC

## 1. Descripción

Microservicio desarrollado con Java y Spring Boot para gestionar las notificaciones de una tienda de componentes de computadores.

Permite registrar, consultar, filtrar, actualizar el estado y eliminar notificaciones relacionadas con las operaciones del sistema.

Durante la Evaluación Parcial 3 se incorporó la integración con Azure Functions para generar automáticamente notificaciones cuando se registra un nuevo pedido.

Además, se implementó un mecanismo de idempotencia para evitar la creación de notificaciones duplicadas cuando se procesa nuevamente un evento asociado al mismo pedido.

## 2. Tecnologías utilizadas

- Java 21.
- Spring Boot 4.0.8.
- Spring Data JPA.
- Spring Web MVC.
- MySQL 8.4.
- Maven.
- Jakarta Validation.
- JUnit.
- Mockito.
- H2 Database.
- Docker.
- Docker Swarm.
- Azure Functions.
- GitHub Actions.

## 3. Configuración

| Parámetro | Valor |
|---|---|
| Puerto | 8088 |
| Base de datos | tienda_notificaciones_db |
| Endpoint principal | /api/notificaciones |
| URL local | http://localhost:8088/api/notificaciones |
| Servicio Docker Swarm | tiendapc_ms-notificaciones |
| Estado inicial | PENDIENTE |

## 4. Funcionalidades

- Crear notificaciones.
- Consultar todas las notificaciones.
- Buscar notificaciones por ID.
- Buscar notificaciones por identificador de pedido.
- Buscar notificaciones por destinatario.
- Filtrar notificaciones por tipo.
- Filtrar notificaciones por estado.
- Actualizar el estado de una notificación.
- Eliminar notificaciones.
- Registrar notificaciones generadas mediante Azure Functions.
- Prevenir notificaciones duplicadas asociadas a un mismo pedido.

## 5. Estructura del proyecto

```text
ms-notificaciones/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/tiendapc/notificaciones/
│   │   │       ├── controller/
│   │   │       ├── model/
│   │   │       ├── repository/
│   │   │       └── service/
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       └── java/
│           └── com/tiendapc/notificaciones/
│               ├── MsNotificacionesApplicationTests.java
│               └── NotificacionServiceTest.java
├── Dockerfile
├── pom.xml
└── README.md
```

### Responsabilidades

- controller: administración de los endpoints REST.
- model: definición de la entidad Notificacion.
- repository: acceso a los registros de MySQL.
- service: lógica de negocio y prevención de duplicados.
- test: pruebas automatizadas del servicio y del contexto de Spring Boot.

## 6. Modelo de datos

La entidad Notificacion contiene los siguientes atributos:

| Campo | Tipo | Descripción |
|---|---|---|
| id | Long | Identificador de la notificación |
| pedidoId | Long | Identificador del pedido asociado |
| destinatario | String | Correo electrónico del destinatario |
| mensaje | String | Contenido de la notificación |
| tipo | String | Tipo de notificación |
| estado | String | Estado de la notificación |
| fechaCreacion | LocalDateTime | Fecha de creación |

El identificador de la notificación se genera automáticamente.

El estado inicial es PENDIENTE y la fecha de creación se establece al almacenar el registro.

El campo pedidoId incorpora una restricción de unicidad para prevenir duplicados.

## 7. Endpoints REST

| Método | Endpoint | Descripción |
|---|---|---|
| POST | /api/notificaciones | Crear notificación |
| GET | /api/notificaciones | Listar notificaciones |
| GET | /api/notificaciones/{id} | Buscar por ID |
| GET | /api/notificaciones/pedido/{pedidoId} | Buscar por pedido |
| GET | /api/notificaciones/destinatario/{destinatario} | Buscar por destinatario |
| GET | /api/notificaciones/tipo/{tipo} | Buscar por tipo |
| GET | /api/notificaciones/estado/{estado} | Buscar por estado |
| GET | /api/notificaciones/destinatario/{destinatario}/estado/{estado} | Filtrar por destinatario y estado |
| PUT | /api/notificaciones/{id}/estado | Actualizar estado |
| DELETE | /api/notificaciones/{id} | Eliminar notificación |

## 8. Ejemplo de creación de una notificación

POST /api/notificaciones

```json
{
    "pedidoId": 3,
    "destinatario": "prueba.ev3@example.com",
    "mensaje": "Su pedido Nro. 3 ha sido creado correctamente. Total: 300000. Estado: PENDIENTE",
    "tipo": "PEDIDO_CREADO"
}
```

Respuesta obtenida durante las pruebas de integración:

```json
{
    "id": 2,
    "pedidoId": 3,
    "destinatario": "prueba.ev3@example.com",
    "mensaje": "Su pedido Nro. 3 ha sido creado correctamente. Total: 300000. Estado: PENDIENTE",
    "tipo": "PEDIDO_CREADO",
    "estado": "PENDIENTE",
    "fechaCreacion": "2026-12-02T17:24:01.572087"
}
```

Código HTTP: 201 Created.

Los identificadores y las fechas pueden variar en nuevas ejecuciones.

## 9. Consultar una notificación por pedido

GET /api/notificaciones/pedido/3

En el entorno local:

```powershell
curl.exe -i http://localhost:8088/api/notificaciones/pedido/3
```

Desde Azure, utilizando el API Gateway:

```powershell
az vm run-command invoke `
    -g rg-tiendapc-ep3 `
    -n vm-tiendapc-manager `
    --command-id RunShellScript `
    --scripts "curl -sS -i --max-time 15 http://127.0.0.1:8080/api/notificaciones/pedido/3" `
    --query "value[].message" `
    -o tsv
```

Resultados posibles:

- HTTP 200: notificación encontrada.
- HTTP 400: identificador de pedido no válido.
- HTTP 404: notificación no encontrada.

## 10. Actualización del estado

PUT /api/notificaciones/2/estado

```json
{
    "estado": "ENVIADA"
}
```

Este endpoint modifica el estado almacenado en MySQL.

La actualización del estado no implica el envío real de un correo electrónico.

## 11. Base de datos

El microservicio utiliza una base de datos independiente:

```sql
CREATE DATABASE IF NOT EXISTS tienda_notificaciones_db;
```

Spring Data JPA y Hibernate administran la persistencia de las notificaciones.

La configuración principal utiliza:

```properties
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
```

Las credenciales de conexión se administran mediante variables de entorno en el entorno local y Docker Secrets en Azure.

## 12. Prevención de notificaciones duplicadas

Durante la Evaluación Parcial 3 se incorporó el campo pedidoId para identificar el pedido asociado a cada notificación.

```java
@Column(name = "pedido_id", unique = true)
private Long pedidoId;
```

El servicio verifica si existe una notificación asociada al pedido antes de almacenar un nuevo registro.

Si existe, devuelve la notificación previamente registrada.

Si no existe, almacena una nueva notificación.

También incorpora manejo de DataIntegrityViolationException para solicitudes simultáneas que intenten insertar una notificación para el mismo pedido.

### Flujo de idempotencia

```mermaid
flowchart TD
    A[Solicitud de notificacion] --> B{Existe pedidoId?}
    B -->|Si| C{Notificacion registrada?}
    B -->|No| D[Guardar notificacion]
    C -->|Si| E[Retornar registro existente]
    C -->|No| D
    D --> F[(MySQL)]
```

La restricción de unicidad y la lógica de negocio permiten mantener una sola notificación asociada a cada pedido no nulo.

Las notificaciones anteriores a esta actualización pueden conservar el campo pedidoId con valor null.

Actualmente, el controlador devuelve HTTP 201 tanto cuando crea una notificación como cuando retorna una notificación existente.

## 13. Integración con Azure Functions

El microservicio forma parte del procesamiento asíncrono de pedidos.

```mermaid
flowchart TD
    A[ms-pedidos] -->|PEDIDO_CREADO| B[Azure Queue Storage]
    B --> C[Azure Functions]
    C --> D[API Gateway NGINX]
    D --> E[ms-usuarios]
    D --> F[ms-notificaciones]
    F --> G[(MySQL)]
    C --> H[Application Insights]
```

Cuando se registra un pedido:

1. ms-pedidos publica un evento en Azure Queue Storage.
2. Azure Functions recibe y valida el evento.
3. La función consulta el correo electrónico del usuario.
4. La función solicita el registro de la notificación mediante el API Gateway.
5. ms-notificaciones verifica si el pedido ya tiene una notificación asociada.
6. Se registra una nueva notificación solamente cuando corresponde.
7. Application Insights registra el resultado de la ejecución.

Este mecanismo permite desacoplar la creación del pedido de la generación de notificaciones.

## 14. Ejecución local

Configurar las variables de entorno correspondientes a MySQL.

```powershell
$env:DB_USERNAME = "tiendapc"
$env:DB_PASSWORD = Read-Host "Contraseña MySQL" -MaskInput
```

La opción -MaskInput requiere PowerShell 7.

La base de datos MySQL debe encontrarse disponible y contar con los permisos correspondientes.

Desde la carpeta ms-notificaciones:

```powershell
mvn spring-boot:run
```

Verificar el endpoint:

```powershell
curl.exe -i http://localhost:8088/api/notificaciones
```

## 15. Dockerización

El Dockerfile utiliza una construcción de múltiples etapas.

### Etapa de compilación

Utiliza Maven y Java 21 para generar el archivo JAR.

### Etapa de ejecución

Utiliza Eclipse Temurin Java 21 JRE.

La aplicación se ejecuta mediante un usuario no privilegiado denominado spring.

Esta configuración permite reducir los componentes innecesarios y mejorar la seguridad del contenedor.

Construir la imagen desde la carpeta ms-notificaciones:

```powershell
docker build -t ms-notificaciones:1.0 .
```

Desde la raíz del repositorio, iniciar el entorno Docker Compose previamente configurado:

```powershell
docker compose up -d
```

Consultar los registros:

```powershell
docker compose logs --tail 50 ms-notificaciones
```

## 16. Pruebas automatizadas

El microservicio cuenta con dos clases de pruebas:

- NotificacionServiceTest.java.
- MsNotificacionesApplicationTests.java.

Las pruebas permiten verificar la lógica de creación de notificaciones, el tratamiento de identificadores de pedido y la prevención de duplicados.

### 16.1. Configuración de H2

Se incorporó H2 Database como dependencia exclusiva para pruebas.

```xml
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>test</scope>
</dependency>
```

La prueba de carga del contexto utiliza una base de datos temporal en memoria.

```java
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:notificaciones_test;MODE=MySQL",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.show-sql=false"
})
```

Esta configuración permite ejecutar la prueba contextLoads sin depender de una instancia MySQL local.

H2 se utiliza exclusivamente durante las pruebas automatizadas.

MySQL 8.4 continúa siendo la base de datos utilizada en el entorno desplegado.

### 16.2. Ejecutar las pruebas

Desde la carpeta ms-notificaciones:

```powershell
mvn clean test
```

Ejecutar solamente las pruebas unitarias del servicio:

```powershell
mvn "-Dtest=NotificacionServiceTest" clean test
```

### 16.3. Resultados obtenidos

```text
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| Prueba | Resultado |
|---|---|
| Pruebas unitarias del servicio | 5 aprobadas |
| Carga del contexto Spring Boot | 1 aprobada |
| Total | 6 aprobadas |
| Fallos | 0 |
| Errores | 0 |
| Pruebas omitidas | 0 |

Las seis pruebas automatizadas también fueron aprobadas como parte del pipeline CI.

## 17. Despliegue en Microsoft Azure

El microservicio se encuentra desplegado mediante Docker Swarm.

| Recurso | Configuración |
|---|---|
| Grupo de recursos | rg-tiendapc-ep3 |
| Registro de imágenes | acrtiendapcep3.azurecr.io |
| Servicio Swarm | tiendapc_ms-notificaciones |
| Red overlay | tiendapc-cloud |
| Puerto interno | 8088 |
| Réplicas iniciales | 1 |

El despliegue se realiza automáticamente mediante GitHub Actions.

Las imágenes se identifican mediante el SHA del commit correspondiente.

El microservicio no publica directamente su puerto hacia Internet.

La comunicación se realiza mediante la red privada y el API Gateway NGINX.

## 18. Prueba de integración e idempotencia en Azure

Durante las pruebas realizadas el 2 de diciembre de 2026 se registró un pedido con los siguientes datos:

| Campo | Valor |
|---|---|
| Pedido | ID 3 |
| Usuario | ID 1 |
| Total | 300000 |
| Evento | PEDIDO_CREADO |
| Notificación generada | ID 2 |

Azure Functions procesó correctamente el evento y registró la notificación correspondiente.

Posteriormente se publicó nuevamente un evento equivalente para el mismo pedido.

### Resultados

| Verificación | Resultado |
|---|---|
| Creación automática de notificación | Correcta |
| Consulta por pedidoId | HTTP 200 |
| Notificaciones antes del evento repetido | 2 |
| Notificaciones después del evento repetido | 2 |
| Nuevas notificaciones duplicadas | 0 |
| Identificador de la notificación conservado | 2 |
| Fecha de creación conservada | Sí |
| Procesamiento del evento repetido | Success |
| Mensajes visibles pendientes en la cola | 0 |
| Cola de mensajes fallidos | No existente |

Application Insights confirmó que la ejecución correspondiente al evento repetido finalizó exitosamente.

La duración registrada de dicha ejecución fue aproximadamente 537 milisegundos.

## 19. Seguridad

Las medidas utilizadas incluyen:

- Usuario no privilegiado en el contenedor.
- Credenciales administradas mediante Docker Secrets.
- Comunicación interna mediante una red overlay.
- Acceso a los endpoints mediante API Gateway.
- Restricciones de acceso mediante Network Security Groups de Azure.
- Control de duplicados mediante restricciones de base de datos.

No se deben publicar contraseñas, claves, tokens ni cadenas de conexión en el repositorio.

## 20. Alcance y limitaciones

Las notificaciones son almacenadas en MySQL.

El envío real de correos electrónicos no forma parte del alcance actual del proyecto.

La integración automática demostrada corresponde a los eventos de creación de pedidos.

La idempotencia se aplica a las notificaciones que incluyen un identificador de pedido.

La prueba realizada demuestra el procesamiento exitoso de un evento repetido de forma secuencial. Las pruebas adicionales de concurrencia y carga permitirían ampliar la validación del sistema.

## 21. Documentación general

Consultar el [README principal](../README.md) para obtener información sobre:

- Arquitectura general.
- Docker Compose.
- Docker Swarm.
- Infraestructura Azure.
- Pipelines CI/CD.
- API Gateway.
- Azure Queue Storage.
- Azure Functions.
- Pruebas de integración y seguridad.

---

Proyecto académico TiendaPC - Evaluación Parcial 3.

Asignatura: JVY0101.

Java: Diseño y Construcción de Soluciones Nativas en Nube.
