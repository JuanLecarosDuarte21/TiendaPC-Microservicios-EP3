
# Azure Functions - Procesamiento de Pedidos TiendaPC

## 1. Descripción

Componente serverless desarrollado con Java 21 y Azure Functions para procesar de manera asíncrona los eventos generados por el microservicio de pedidos.

Durante la Evaluación Parcial 3 se implementó una función que consume mensajes desde Azure Queue Storage, consulta la información del usuario y solicita el registro automático de una notificación asociada al pedido.

Esta solución permite desacoplar la creación de pedidos del procesamiento de notificaciones, aplicando conceptos de arquitectura distribuida y Function as a Service (FaaS).

## 2. Tecnologías utilizadas

- Java 21.
- Azure Functions Runtime 4.
- Azure Functions Java Library.
- Azure Queue Storage.
- Maven.
- Jackson.
- Java HTTP Client.
- JUnit 5.
- Mockito.
- API Gateway NGINX.
- Azure Virtual Network.
- Application Insights.

## 3. Configuración general

| Parámetro | Valor |
|---|---|
| Function App | func-tiendapc-pedidos-ep3 |
| Nombre de la función | ProcesarPedidoCreado |
| Grupo de recursos | rg-tiendapc-ep3 |
| Región | North Central US |
| Sistema operativo | Linux |
| Runtime | Java 21 |
| Tipo de trigger | Queue Trigger |
| Cuenta de almacenamiento de eventos | stpcshl27mrqr3bcw |
| Cola | pedidos-creados |
| Evento | PEDIDO_CREADO |
| Conexión de la cola | PedidosStorage |
| API Gateway | http://10.0.1.4:8080 |
| Monitorización | Application Insights |

## 4. Estructura del proyecto

```text
function-pedidos/
├── src/
│   ├── main/
│   │   └── java/
│   │       └── com/tiendapc/functions/
│   │           └── Function.java
│   └── test/
│       └── java/
│           └── com/tiendapc/functions/
│               └── FunctionTest.java
├── host.json
├── pom.xml
└── README.md
```

### Responsabilidades de los archivos

- Function.java: lógica de procesamiento de eventos y comunicación con los microservicios.
- FunctionTest.java: pruebas automatizadas de la función.
- host.json: configuración del runtime, procesamiento de mensajes y monitorización.
- pom.xml: dependencias, compilación, pruebas y empaquetado.
- README.md: documentación técnica de la función serverless.

El archivo local.settings.json, cuando se utiliza, debe mantenerse fuera del control de versiones porque puede contener información confidencial.

## 5. Arquitectura e integración

```mermaid
flowchart TD
    A[Cliente autorizado] --> B[API Gateway NGINX]
    B --> C[ms-pedidos]
    C --> D[(MySQL)]
    C -->|PEDIDO_CREADO| E[Azure Queue Storage]
    E -->|Queue Trigger| F[Azure Functions]
    F -->|GET usuario| B
    B --> G[ms-usuarios]
    F -->|POST notificacion| B
    B --> H[ms-notificaciones]
    H --> D
    F --> I[Application Insights]
```

### 5.1. Componentes participantes

| Componente | Responsabilidad |
|---|---|
| ms-pedidos | Productor de eventos |
| Azure Queue Storage | Almacenamiento temporal de mensajes |
| Azure Functions | Consumidor y procesamiento de eventos |
| API Gateway NGINX | Centralización de solicitudes HTTP |
| ms-usuarios | Consulta de información del usuario |
| ms-notificaciones | Registro y prevención de duplicados |
| MySQL | Persistencia de información |
| Application Insights | Monitorización de ejecuciones |

## 6. Configuración del Queue Trigger

La función utiliza las anotaciones proporcionadas por Azure Functions Java Library.

```java
@FunctionName("ProcesarPedidoCreado")
public void run(
        @QueueTrigger(
                name = "mensaje",
                queueName = "pedidos-creados",
                connection = "PedidosStorage"
        ) String mensaje,
        final ExecutionContext context) throws Exception {
```

Esta configuración permite ejecutar automáticamente la función cuando existe un mensaje disponible en la cola pedidos-creados.

La función no necesita permanecer ejecutándose continuamente en un servidor administrado por los estudiantes.

Azure Functions administra la activación y ejecución del componente serverless.

## 7. Evento recibido

El microservicio de pedidos publica eventos de tipo PEDIDO_CREADO.

Ejemplo:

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

### Descripción de los campos

| Campo | Descripción |
|---|---|
| evento | Tipo de evento generado |
| pedidoId | Identificador del pedido |
| usuarioId | Identificador del usuario |
| total | Monto total del pedido |
| estado | Estado actual del pedido |
| fechaEvento | Fecha y hora de generación del evento |

Los mensajes se publican utilizando codificación Base64.

Azure Functions decodifica el mensaje según la configuración definida en host.json.

## 8. Flujo de procesamiento

La función realiza las siguientes operaciones:

1. Recibe el mensaje desde Azure Queue Storage.
2. Interpreta el contenido JSON mediante Jackson.
3. Verifica que el mensaje corresponda al evento PEDIDO_CREADO.
4. Valida que los identificadores del pedido y usuario sean mayores que cero.
5. Valida que el total corresponda a un número positivo.
6. Obtiene la dirección del API Gateway.
7. Consulta la información del usuario.
8. Obtiene el correo electrónico del usuario.
9. Construye el contenido de la notificación.
10. Solicita el registro de la notificación.
11. Comprueba la respuesta del microservicio.
12. Registra el resultado de la ejecución.

Si ocurre un error durante el procesamiento, la función lanza una excepción para permitir que Azure Functions realice los reintentos correspondientes.

## 9. Comunicación con los microservicios

La comunicación se realiza mediante Java HTTP Client y el API Gateway NGINX.

### 9.1. Consulta del usuario

Método:

GET /api/usuarios/{usuarioId}

Ejemplo:

```text
http://10.0.1.4:8080/api/usuarios/1
```

La función espera una respuesta HTTP 200 y verifica que exista un correo electrónico válido en el campo correo.

Si el usuario no se encuentra o se produce un error HTTP, la función interrumpe el procesamiento mediante una excepción.

### 9.2. Registro de la notificación

Método:

POST /api/notificaciones

Ejemplo del cuerpo de la solicitud:

```json
{
    "pedidoId": 3,
    "destinatario": "prueba.ev3@example.com",
    "mensaje": "Su pedido Nro. 3 ha sido creado correctamente. Total: 300000. Estado: PENDIENTE",
    "tipo": "PEDIDO_CREADO"
}
```

La función considera correctas las respuestas HTTP 200 y HTTP 201.

El microservicio de notificaciones administra la persistencia de la información en MySQL.

El envío real de correos electrónicos no se encuentra implementado.

### 9.3. Tiempos de espera

La configuración de Java HTTP Client establece los siguientes límites:

| Operación | Tiempo máximo |
|---|---:|
| Establecimiento de conexión | 10 segundos |
| Consulta al microservicio de usuarios | 15 segundos |
| Solicitud al microservicio de notificaciones | 15 segundos |

Estos límites permiten evitar que una solicitud HTTP permanezca esperando indefinidamente.

## 10. Variables de configuración

Las variables se administran mediante la configuración de Azure Function App.

| Configuración | Descripción |
|---|---|
| GATEWAY_BASE_URL | Dirección privada del API Gateway |
| PedidosStorage | Prefijo de configuración de la conexión con la cola |
| FUNCTIONS_WORKER_RUNTIME | Runtime Java |
| FUNCTIONS_EXTENSION_VERSION | Versión del runtime de Azure Functions |
| AzureWebJobs.ProcesarPedidoCreado.Disabled | Control de habilitación de la función |

Configuración del Gateway:

```text
GATEWAY_BASE_URL=http://10.0.1.4:8080
```

Configuración del runtime:

```text
FUNCTIONS_WORKER_RUNTIME=java
FUNCTIONS_EXTENSION_VERSION=~4
```

Estado operativo de la función:

```text
AzureWebJobs.ProcesarPedidoCreado.Disabled=false
```

La conexión PedidosStorage debe configurarse mediante un mecanismo autorizado y seguro.

También se requiere la configuración del almacenamiento utilizado por el host de Azure Functions.

Las claves, cadenas de conexión y otros valores confidenciales no deben almacenarse en GitHub.

## 11. Configuración de host.json

El archivo host.json configura el comportamiento de la función.

```json
{
    "version": "2.0",
    "logging": {
        "applicationInsights": {
            "samplingSettings": {
                "isEnabled": true,
                "excludedTypes": "Request"
            }
        },
        "logLevel": {
            "default": "Information",
            "Function.ProcesarPedidoCreado": "Information"
        }
    },
    "extensionBundle": {
        "id": "Microsoft.Azure.Functions.ExtensionBundle",
        "version": "[4.0.0, 5.0.0)"
    },
    "extensions": {
        "queues": {
            "batchSize": 1,
            "newBatchThreshold": 0,
            "maxPollingInterval": "00:00:10",
            "visibilityTimeout": "00:00:30",
            "maxDequeueCount": 5,
            "messageEncoding": "base64"
        }
    }
}
```

### Parámetros principales

| Parámetro | Valor | Descripción |
|---|---|---|
| batchSize | 1 | Cantidad de mensajes por lote |
| newBatchThreshold | 0 | Umbral para obtener nuevos mensajes |
| maxPollingInterval | 10 segundos | Intervalo máximo de consulta |
| visibilityTimeout | 30 segundos | Tiempo de visibilidad asociado a reintentos |
| maxDequeueCount | 5 | Máximo número de intentos |
| messageEncoding | base64 | Codificación de mensajes |

La configuración reduce la concurrencia por instancia durante las pruebas académicas.

No garantiza que exista una única instancia de ejecución de Azure Functions.

## 12. Manejo de errores y reintentos

La función contempla situaciones como:

- Mensajes JSON incorrectos.
- Eventos no reconocidos.
- Identificadores de pedidos inválidos.
- Identificadores de usuarios inválidos.
- Totales incorrectos.
- Usuarios inexistentes.
- Errores HTTP de los microservicios.
- Ausencia de la configuración del Gateway.
- Errores durante el registro de notificaciones.

Cuando el procesamiento falla, Azure Functions puede volver a intentar consumir el mensaje.

Si se supera el máximo de intentos, el mensaje puede trasladarse a la cola de mensajes fallidos:

```text
pedidos-creados-poison
```

Esto facilita la identificación de eventos que no pudieron procesarse correctamente.

La entrega de mensajes no garantiza un procesamiento exactamente una vez.

Por esta razón, el sistema incorpora idempotencia en el microservicio de notificaciones.

## 13. Prevención de notificaciones duplicadas

Azure Queue Storage puede entregar nuevamente un mensaje debido a reintentos u otras situaciones de procesamiento.

Para evitar registros duplicados, la función incluye el identificador pedidoId dentro de la solicitud enviada a ms-notificaciones.

El microservicio utiliza una restricción de unicidad:

```java
@Column(name = "pedido_id", unique = true)
private Long pedidoId;
```

Cuando existe una notificación asociada al pedido, se devuelve el registro existente.

La función acepta la respuesta exitosa del microservicio y finaliza el procesamiento.

De esta manera, un evento repetido no genera una nueva notificación para el mismo pedido.

## 14. Compilación y pruebas automatizadas

### 14.1. Requisitos locales

- Java 21.
- Maven.
- Git.
- PowerShell.
- Azure CLI para operaciones sobre el entorno cloud.

Verificar Java y Maven:

```powershell
java -version
mvn -version
```

### 14.2. Ejecutar pruebas

Desde la carpeta function-pedidos:

```powershell
mvn clean test
```

Las pruebas utilizan JUnit y un servidor HTTP local de prueba para simular las respuestas de los microservicios.

### 14.3. Casos de prueba

| Caso | Resultado obtenido |
|---|---|
| Procesamiento correcto del evento | Aprobado |
| Tipo de evento inválido | Aprobado |
| Campos obligatorios incorrectos o ausentes | Aprobado |
| Usuario no encontrado | Aprobado |
| Error del microservicio de notificaciones | Aprobado |

Resultado registrado:

```text
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Estas pruebas no requieren acceder a los microservicios desplegados en Azure.

### 14.4. Generar el paquete

```powershell
mvn clean package
```

El plugin de Azure Functions genera el contenido necesario para desplegar la aplicación.

Ruta del paquete:

```text
target/azure-functions/func-tiendapc-pedidos-ep3/
```

## 15. Despliegue en Microsoft Azure

La Function App debe encontrarse previamente creada y configurada con:

- Sistema operativo Linux.
- Java 21.
- Almacenamiento del host.
- Conexión autorizada con Azure Queue Storage.
- Application Insights.
- Integración con la red virtual.
- Configuración privada del API Gateway.

El despliegue de la función fue realizado mediante un archivo ZIP.

### 15.1. Preparar archivo ZIP compatible con Linux

Desde la carpeta function-pedidos:

```powershell
$stage = (
    Resolve-Path ".\target\azure-functions\func-tiendapc-pedidos-ep3"
).Path

$zip = Join-Path (
    Resolve-Path ".\target"
).Path "function-pedidos-linux.zip"

Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem

if (Test-Path $zip) {
    Remove-Item $zip
}

$archive = [System.IO.Compression.ZipFile]::Open(
    $zip,
    [System.IO.Compression.ZipArchiveMode]::Create
)

try {

    Get-ChildItem -LiteralPath $stage -Recurse -File |
    Where-Object Name -ne "local.settings.json" |
    ForEach-Object {

        $entry = $_.FullName.Substring(
            $stage.Length + 1
        ).Replace('\','/')

        [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
            $archive,
            $_.FullName,
            $entry
        ) | Out-Null
    }

} finally {

    $archive.Dispose()
}
```

Este procedimiento genera rutas internas compatibles con Linux y mantiene los archivos de la función en la estructura esperada.

### 15.2. Desplegar el paquete

Iniciar sesión en Azure:

```powershell
az login
```

Desplegar:

```powershell
az functionapp deployment source config-zip `
    -g rg-tiendapc-ep3 `
    -n func-tiendapc-pedidos-ep3 `
    --src "$zip"
```

### 15.3. Verificar la función desplegada

```powershell
az functionapp function list `
    -g rg-tiendapc-ep3 `
    -n func-tiendapc-pedidos-ep3 `
    --query "[].{Nombre:name,Deshabilitada:isDisabled}" `
    -o table
```

La función ProcesarPedidoCreado debe aparecer registrada y habilitada.

Estos comandos corresponden al procedimiento de despliegue y no necesitan ejecutarse nuevamente si el código no ha sido modificado.

## 16. Integración con la red privada

Azure Functions se encuentra integrada con la red virtual de TiendaPC.

| Recurso | Configuración |
|---|---|
| Red virtual | vnet-tiendapc-ep3 |
| Subred | subnet-functions |
| Rango de subred | 10.0.2.0/26 |
| IP privada del Manager | 10.0.1.4 |
| Puerto del Gateway | 8080 |
| Protocolo de aplicación interno | HTTP |

La comunicación entre Azure Functions y los microservicios se realiza mediante el Gateway NGINX.

El grupo de seguridad de red del Manager contiene reglas que permiten el acceso al Gateway desde la subred de Functions y restringen otros orígenes.

### Pruebas de comunicación

| Origen | Resultado |
|---|---|
| Azure Functions | Comunicación exitosa |
| VM Manager mediante localhost | HTTP 200 |
| VM Worker hacia el puerto 8080 del Manager | Conexión bloqueada |

Esta configuración evita exponer directamente los microservicios hacia Internet.

La protección implementada corresponde principalmente al aislamiento de red y al control de acceso mediante NSG.

## 17. Monitorización con Application Insights

Application Insights permite revisar las ejecuciones y registros generados por la función.

Consultar las últimas ejecuciones:

```powershell
az monitor app-insights query `
    --app func-tiendapc-pedidos-ep3 `
    -g rg-tiendapc-ep3 `
    --analytics-query "requests | where name contains 'ProcesarPedidoCreado' | project timestamp, name, success, resultCode, duration, operation_Id | order by timestamp desc | take 10" `
    --offset 24h `
    -o json
```

Este comando requiere la extensión application-insights de Azure CLI.

### Información disponible

- Fecha y hora de ejecución.
- Nombre de la función.
- Estado de ejecución.
- Código de resultado.
- Duración en milisegundos.
- Identificador de operación.

Consultar los registros de procesamiento:

```powershell
az monitor app-insights query `
    --app func-tiendapc-pedidos-ep3 `
    -g rg-tiendapc-ep3 `
    --analytics-query "traces | where message contains 'PEDIDO_CREADO' or message contains 'Pedido ID' | project timestamp, message, operation_Id | order by timestamp desc | take 30" `
    --offset 24h `
    -o json
```

Los registros permiten comprobar la recepción de eventos y el procesamiento de pedidos.

## 18. Pruebas de integración realizadas

El 2 de diciembre de 2026 se realizaron pruebas de integración sobre el entorno desplegado en Microsoft Azure.

### 18.1. Procesamiento de un nuevo pedido

| Campo | Resultado |
|---|---|
| Pedido | ID 3 |
| Usuario | ID 1 |
| Total | 300000 |
| Estado | PENDIENTE |
| Notificación generada | ID 2 |
| Fecha de ejecución UTC | 17:24:00 |
| Duración | 1280,4083 ms |
| Resultado | Success |

La función consumió el evento, consultó los datos del usuario y solicitó el registro de la notificación.

### 18.2. Procesamiento de un evento repetido

Posteriormente se publicó un evento equivalente asociado al mismo pedido.

| Campo | Resultado |
|---|---|
| Pedido asociado | ID 3 |
| Fecha de ejecución UTC | 17:31:40 |
| Duración | 537,1763 ms |
| Resultado | Success |
| Notificaciones antes | 2 |
| Notificaciones después | 2 |
| Notificaciones duplicadas | 0 |

El microservicio de notificaciones conservó el registro existente.

### 18.3. Resultados registrados en Application Insights

| Hora UTC | Duración | Success | ResultCode |
|---|---:|---|---|
| 17:31:40 | 537,1763 ms | True | 0 |
| 17:24:00 | 1280,4083 ms | True | 0 |
| 14:15:58 | 964,5417 ms | True | 0 |
| 04:43:32 | 129,4602 ms | True | 0 |

Todas las ejecuciones consultadas finalizaron exitosamente.

### 18.4. Verificación de la cola

Consultar los mensajes visibles:

```powershell
az storage message peek `
    --account-name stpcshl27mrqr3bcw `
    --queue-name pedidos-creados `
    --num-messages 32 `
    --auth-mode login `
    -o json
```

Resultado obtenido después del procesamiento:

```json
[]
```

Verificar la existencia de la cola de mensajes fallidos:

```powershell
az storage queue exists `
    --account-name stpcshl27mrqr3bcw `
    --name pedidos-creados-poison `
    --auth-mode login `
    -o json
```

Resultado obtenido:

```json
{
    "exists": false
}
```

Los resultados fueron complementados con la consulta de notificaciones y los registros de Application Insights.

## 19. Ventajas del procesamiento serverless

### Escalabilidad

Azure Functions administra la ejecución del componente según la configuración y el plan de alojamiento utilizado.

El procesamiento mediante cola permite separar la recepción de pedidos del registro de notificaciones.

### Desacoplamiento

El microservicio de pedidos no necesita esperar la finalización del procesamiento de Azure Functions para recibir la notificación.

Los componentes productor y consumidor pueden operar de manera independiente.

### Mantenibilidad

La lógica de procesamiento se encuentra en un componente separado de los microservicios principales.

Esto permite modificar y probar la función de manera independiente.

### Tolerancia a errores

Los mensajes pueden ser procesados nuevamente cuando ocurre un error.

La idempotencia permite evitar registros duplicados durante el procesamiento repetido de eventos.

### Monitorización

Application Insights permite identificar ejecuciones correctas, errores y tiempos de respuesta.

## 20. Seguridad

Las medidas implementadas incluyen:

- Integración de Azure Functions con la red privada.
- Acceso restringido mediante NSG.
- Centralización de solicitudes mediante NGINX.
- Configuración de credenciales fuera del código fuente.
- Validación del contenido de los mensajes.
- Límites de tiempo para solicitudes HTTP.
- Prevención de notificaciones duplicadas.
- Monitorización de ejecuciones.

No se deben publicar:

- Cadenas de conexión.
- Contraseñas.
- Tokens de acceso.
- Claves de almacenamiento.
- Archivos local.settings.json con información confidencial.

## 21. Alcance y limitaciones

La función implementada responde al evento PEDIDO_CREADO.

El procesamiento genera un registro de notificación, pero no envía correos electrónicos reales.

La función no realiza automáticamente operaciones de pago, envío o actualización de inventario.

El despliegue de los ocho microservicios se encuentra automatizado mediante GitHub Actions.

La compilación, las pruebas y el despliegue de Azure Functions se realizan actualmente mediante un procedimiento independiente.

Las pruebas efectuadas permiten comprobar el procesamiento asíncrono y la prevención de duplicados secuenciales.

Las pruebas adicionales bajo concurrencia y diferentes niveles de carga permitirían ampliar la validación de la solución.

## 22. Documentación relacionada

- [README principal](../README.md)
- [Microservicio de pedidos](../ms-pedidos/README.md)
- [Microservicio de notificaciones](../ms-notificaciones/README.md)
- [Configuración del API Gateway](../api-gateway/nginx.conf)
- [Infraestructura Bicep](../infra/main.bicep)
- [Pipeline de infraestructura](../.github/workflows/infra.yml)

---

Proyecto académico TiendaPC - Evaluación Parcial 3.

Asignatura: JVY0101.

Java: Diseño y Construcción de Soluciones Nativas en Nube.
