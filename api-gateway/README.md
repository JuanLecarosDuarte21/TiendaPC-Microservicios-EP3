
# API Gateway NGINX - TiendaPC

## 1. Descripción

Durante la Evaluación Parcial 3 se implementó un API Gateway utilizando NGINX para centralizar las solicitudes HTTP hacia los ocho microservicios que forman parte del sistema TiendaPC.

El API Gateway funciona como un intermediario entre los clientes autorizados y los microservicios desplegados en Docker Swarm dentro de Microsoft Azure.

Su implementación permite centralizar las rutas, reducir la exposición directa de los componentes del backend y facilitar la comunicación entre Azure Functions y los microservicios.

## 2. Tecnologías utilizadas

- NGINX.
- Docker.
- Docker Swarm.
- Microsoft Azure.
- Azure Virtual Network.
- Network Security Groups.
- Docker Configs.
- Redes Docker Overlay.
- Azure Functions.
- HTTP y JSON.

## 3. Configuración general

| Parámetro | Valor |
|---|---|
| Servicio Swarm | tiendapc_api-gateway |
| Imagen Docker | nginx:stable-alpine |
| Puerto interno | 80 |
| Puerto publicado en Manager | 8080 |
| IP privada del Manager | 10.0.1.4 |
| Red overlay | tiendapc-cloud |
| Docker Config | tiendapc-nginx-v1 |
| Nodo de ejecución | vm-tiendapc-manager |
| Réplicas | 1 |
| Endpoint de verificación | /health |
| Grupo de recursos | rg-tiendapc-ep3 |

## 4. Estructura del componente

```text
api-gateway/
├── nginx.conf
└── README.md
```

- nginx.conf: configuración de NGINX, rutas y redireccionamiento de solicitudes.
- README.md: documentación técnica, configuración, despliegue y pruebas.

No se requiere construir una imagen Docker personalizada para el Gateway, ya que se utiliza la imagen nginx:stable-alpine y una configuración administrada mediante Docker Configs.

## 5. Arquitectura del API Gateway

```mermaid
flowchart TD
    F[Azure Functions] -->|Red privada| G[API Gateway NGINX]
    M[VM Manager] -->|Localhost 8080| G
    W[VM Worker] -.->|Acceso bloqueado por NSG| G

    subgraph SW[Docker Swarm - Red Overlay]
        G --> U[ms-usuarios 8081]
        G --> P[ms-productos 8082]
        G --> I[ms-inventario 8083]
        G --> C[ms-carrito 8084]
        G --> PE[ms-pedidos 8085]
        G --> PA[ms-pagos 8086]
        G --> E[ms-envios 8087]
        G --> N[ms-notificaciones 8088]

        U --> DB[(MySQL)]
        P --> DB
        I --> DB
        C --> DB
        PE --> DB
        PA --> DB
        E --> DB
        N --> DB
    end
```

NGINX recibe las solicitudes autorizadas y las redirige hacia el microservicio correspondiente utilizando los nombres internos de los servicios Docker Swarm.

El cliente no necesita conocer la dirección IP individual de cada contenedor.

## 6. Responsabilidades del API Gateway

Las principales responsabilidades son:

- Centralizar las solicitudes HTTP.
- Redirigir solicitudes hacia los microservicios correspondientes.
- Mantener una dirección de acceso común.
- Facilitar la comunicación entre Azure Functions y el backend.
- Evitar la exposición directa de los puertos individuales de los microservicios.
- Gestionar rutas desconocidas.
- Proporcionar un endpoint de verificación.
- Facilitar la administración y mantenibilidad del sistema.

El control de acceso de red se realiza mediante los Network Security Groups de Microsoft Azure.

## 7. Rutas configuradas

| Ruta | Servicio interno | Puerto |
|---|---|---:|
| /api/usuarios | tiendapc_ms-usuarios | 8081 |
| /api/productos | tiendapc_ms-productos | 8082 |
| /api/inventarios | tiendapc_ms-inventario | 8083 |
| /api/carritos | tiendapc_ms-carrito | 8084 |
| /api/pedidos | tiendapc_ms-pedidos | 8085 |
| /api/pagos | tiendapc_ms-pagos | 8086 |
| /api/envios | tiendapc_ms-envios | 8087 |
| /api/notificaciones | tiendapc_ms-notificaciones | 8088 |
| /health | API Gateway | 80 |

Las solicitudes conservan sus rutas originales al ser enviadas hacia los microservicios.

Por ejemplo:

```text
http://127.0.0.1:8080/api/productos
```

NGINX redirige internamente la solicitud hacia:

```text
http://tiendapc_ms-productos:8082/api/productos
```

## 8. Configuración de NGINX

El archivo nginx.conf contiene la configuración del servidor y las reglas de redireccionamiento.

### 8.1. Configuración general

```nginx
events {
    worker_connections 1024;
}
```

Este parámetro establece el número máximo de conexiones simultáneas que puede gestionar cada proceso worker de NGINX.

### 8.2. Configuración del servidor

```nginx
server_tokens off;

server {
    listen 80;
    server_name _;

    proxy_http_version 1.1;

    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
}
```

La configuración permite transmitir información de la solicitud original hacia los microservicios.

La directiva server_tokens off reduce la información sobre la versión de NGINX incluida en las respuestas.

### 8.3. Ejemplo de redireccionamiento

```nginx
location ~ ^/api/productos(/|$) {
    proxy_pass http://tiendapc_ms-productos:8082;
}
```

Las solicitudes relacionadas con productos se redirigen hacia el microservicio correspondiente.

Este mecanismo se aplica a los ocho microservicios.

### 8.4. Endpoint de verificación

```nginx
location = /health {
    default_type application/json;

    return 200 '{"status":"UP","service":"api-gateway"}';
}
```

Respuesta esperada:

```json
{
    "status": "UP",
    "service": "api-gateway"
}
```

Código HTTP: 200 OK.

Este endpoint permite comprobar que NGINX está operativo.

No comprueba por sí solo el estado individual de los microservicios.

### 8.5. Manejo de rutas desconocidas

```nginx
location / {
    default_type application/json;

    return 404 '{"error":"Ruta no encontrada"}';
}
```

Las solicitudes que no coinciden con las rutas configuradas reciben una respuesta HTTP 404.

## 9. Despliegue mediante Docker Swarm

### 9.1. Requisitos previos

Para desplegar el API Gateway se requiere:

- Docker Swarm inicializado.
- Nodo Manager disponible.
- Microservicios desplegados.
- Red overlay tiendapc-cloud disponible.
- Archivo nginx.conf disponible en el Manager.
- Puerto 8080 disponible.
- Permisos administrativos sobre Docker.

### 9.2. Verificación de la red

Desde la consola Linux del Manager:

```bash
sudo docker network ls
```

Consultar la red utilizada:

```bash
sudo docker network inspect tiendapc-cloud
```

La red permite la comunicación entre NGINX y los microservicios del clúster.

### 9.3. Crear Docker Config

Desde la ubicación que contiene la carpeta api-gateway:

```bash
sudo docker config create \
    tiendapc-nginx-v1 \
    api-gateway/nginx.conf
```

Docker Configs permite administrar el archivo de configuración de NGINX dentro del clúster.

Verificar la configuración:

```bash
sudo docker config ls
```

### 9.4. Crear el servicio

```bash
sudo docker service create \
    --name tiendapc_api-gateway \
    --constraint 'node.hostname==vm-tiendapc-manager' \
    --network tiendapc-cloud \
    --publish published=8080,target=80,mode=host \
    --config source=tiendapc-nginx-v1,target=/etc/nginx/nginx.conf \
    nginx:stable-alpine
```

El servicio se ejecuta en el nodo Manager y publica el puerto 8080 mediante el modo host.

Este modo permite mantener la exposición del Gateway asociada al nodo donde se ejecuta el servicio.

### 9.5. Verificar el servicio

```bash
sudo docker service ls
```

```bash
sudo docker service ps tiendapc_api-gateway
```

Consultar los registros:

```bash
sudo docker service logs --tail 50 tiendapc_api-gateway
```

Los comandos de creación corresponden al procedimiento para reconstruir el Gateway en un entorno nuevo.

No deben ejecutarse nuevamente sobre el servicio existente sin verificar previamente su configuración.

## 10. Seguridad mediante Microsoft Azure

La infraestructura utiliza Network Security Groups para administrar el tráfico de red.

El Gateway se encuentra desplegado en el Manager y recibe solicitudes autorizadas desde Azure Functions mediante la red privada.

### 10.1. Configuración de red

| Recurso | Configuración |
|---|---|
| Red virtual | vnet-tiendapc-ep3 |
| Subred de Azure Functions | subnet-functions |
| Rango de Azure Functions | 10.0.2.0/26 |
| IP privada Manager | 10.0.1.4 |
| IP privada Worker | 10.0.1.5 |
| Puerto Gateway | TCP 8080 |
| NSG Manager | vm-tiendapc-manager-nsg |
| NSG Worker | vm-tiendapc-worker-nsg |

### 10.2. Reglas de seguridad del Gateway

| Prioridad | Regla | Origen | Destino | Puerto | Acción |
|---:|---|---|---|---|---|
| 1100 | Allow-Functions-Gateway | 10.0.2.0/26 | 10.0.1.4 | 8080 | Allow |
| 1101 | Deny-Other-Gateway | Cualquier origen | 10.0.1.4 | 8080 | Deny |

La regla de prioridad 1100 permite el acceso desde la subred de Azure Functions.

La regla de prioridad 1101 restringe las demás conexiones entrantes hacia el puerto privado del Gateway.

La comunicación desde localhost del Manager no atraviesa las reglas de entrada de Azure de la misma forma que una conexión desde otra máquina.

El acceso SSH administrativo también se encuentra restringido a un origen autorizado.

### 10.3. Protección de los microservicios

Los ocho microservicios desplegados en Azure no publican directamente sus puertos hacia Internet.

Las solicitudes se procesan mediante la red overlay y el API Gateway.

MySQL tampoco dispone de un puerto publicado directamente hacia Internet.

Esta configuración reduce la exposición de los servicios del backend.

### 10.4. Verificación de reglas NSG

Desde PowerShell, utilizando Azure CLI:

```powershell
az network nsg rule list `
    -g rg-tiendapc-ep3 `
    --nsg-name vm-tiendapc-manager-nsg `
    --query "[].{Nombre:name,Prioridad:priority,Acceso:access,Origen:sourceAddressPrefix,Destino:destinationAddressPrefix,Puerto:destinationPortRange}" `
    -o table
```

La consulta permite comprobar las reglas configuradas sin modificar la infraestructura.

## 11. Integración con Azure Functions

Azure Functions utiliza el API Gateway para comunicarse con los microservicios.

La variable de configuración utilizada es:

```text
GATEWAY_BASE_URL=http://10.0.1.4:8080
```

La función ProcesarPedidoCreado realiza dos operaciones principales mediante el Gateway.

### 11.1. Consultar información del usuario

```text
GET /api/usuarios/{usuarioId}
```

NGINX redirige la solicitud hacia ms-usuarios.

La función obtiene el correo electrónico del usuario asociado al pedido.

### 11.2. Registrar una notificación

```text
POST /api/notificaciones
```

NGINX redirige la solicitud hacia ms-notificaciones.

El microservicio almacena la notificación en MySQL y verifica que no exista otra asociada al mismo identificador de pedido.

### 11.3. Flujo de integración

```mermaid
sequenceDiagram
    participant P as ms-pedidos
    participant Q as Azure Queue
    participant F as Azure Functions
    participant G as API Gateway
    participant U as ms-usuarios
    participant N as ms-notificaciones

    P->>Q: Publicar PEDIDO_CREADO
    Q->>F: Entregar mensaje
    F->>G: GET /api/usuarios/{id}
    G->>U: Consultar usuario
    U-->>G: HTTP 200
    G-->>F: Informacion del usuario
    F->>G: POST /api/notificaciones
    G->>N: Registrar notificacion
    N-->>G: HTTP 201
    G-->>F: Registro exitoso
```

La integración permite que Azure Functions utilice una dirección centralizada sin acceder directamente a los puertos individuales de los microservicios.

## 12. Pruebas de funcionamiento

### 12.1. Verificar Gateway desde Manager

Desde PowerShell:

```powershell
az vm run-command invoke `
    -g rg-tiendapc-ep3 `
    -n vm-tiendapc-manager `
    --command-id RunShellScript `
    --scripts "curl -sS -i --max-time 15 http://127.0.0.1:8080/health" `
    --query "value[].message" `
    -o tsv
```

Resultado obtenido:

```text
HTTP/1.1 200 OK
Server: nginx
Content-Type: application/json
```

```json
{
    "status": "UP",
    "service": "api-gateway"
}
```

La prueba confirma que el Gateway se encuentra disponible desde el Manager.

### 12.2. Verificar endpoint de productos

```powershell
az vm run-command invoke `
    -g rg-tiendapc-ep3 `
    -n vm-tiendapc-manager `
    --command-id RunShellScript `
    --scripts "curl -sS -i --max-time 15 http://127.0.0.1:8080/api/productos" `
    --query "value[].message" `
    -o tsv
```

Resultado esperado:

```text
HTTP/1.1 200 OK
```

Esta prueba verifica tanto la disponibilidad del Gateway como la comunicación con ms-productos.

### 12.3. Verificar todos los microservicios

Desde la consola Linux del Manager:

```bash
for ruta in usuarios productos inventarios carritos pedidos pagos envios notificaciones
do
    echo "Verificando /api/$ruta"

    curl -sS \
        --max-time 15 \
        -o /dev/null \
        -w "HTTP %{http_code}\n" \
        "http://127.0.0.1:8080/api/$ruta"
done
```

El resultado esperado es HTTP 200 para los ocho endpoints.

### 12.4. Verificar rutas desconocidas

```bash
curl -i http://127.0.0.1:8080/api/ruta-inexistente
```

Resultado esperado:

```text
HTTP/1.1 404 Not Found
```

```json
{
    "error": "Ruta no encontrada"
}
```

## 13. Pruebas de restricciones de seguridad

### 13.1. Intento de acceso desde Worker

Desde PowerShell:

```powershell
az vm run-command invoke `
    -g rg-tiendapc-ep3 `
    -n vm-tiendapc-worker `
    --command-id RunShellScript `
    --scripts "curl -sS -i --connect-timeout 5 --max-time 10 http://10.0.1.4:8080/health" `
    --query "value[].message" `
    -o tsv
```

Resultado obtenido:

```text
curl: (28) Failed to connect to 10.0.1.4 port 8080
Timeout was reached
```

Este resultado corresponde al comportamiento esperado de las restricciones de seguridad.

El Worker no dispone de autorización para acceder al puerto 8080 del Manager mediante esa conexión.

El mensaje de error demuestra que el intento de acceso no autorizado fue bloqueado.

### 13.2. Acceso autorizado desde Azure Functions

La ejecución de ProcesarPedidoCreado permitió comprobar la comunicación con:

- ms-usuarios.
- ms-notificaciones.

Azure Functions logró obtener los datos del usuario y registrar correctamente la notificación correspondiente al pedido.

Application Insights confirmó que las ejecuciones finalizaron exitosamente.

### 13.3. Resultados de seguridad

| Origen | Resultado obtenido |
|---|---|
| Manager mediante localhost | HTTP 200 |
| Azure Functions mediante red privada | Comunicación exitosa |
| Worker mediante IP privada del Manager | Conexión bloqueada |

Las pruebas demuestran que el Gateway se encuentra operativo y que las restricciones de acceso verificadas funcionan correctamente.

## 14. Pruebas de integración realizadas

El 2 de diciembre de 2026 se realizaron pruebas sobre la infraestructura desplegada en Microsoft Azure.

| Prueba | Resultado |
|---|---|
| Despliegue de NGINX | Correcto |
| Estado del servicio Docker Swarm | 1/1 |
| Endpoint /health | HTTP 200 |
| Endpoint de usuarios | HTTP 200 |
| Endpoint de productos | HTTP 200 |
| Endpoint de inventarios | HTTP 200 |
| Endpoint de carritos | HTTP 200 |
| Endpoint de pedidos | HTTP 200 |
| Endpoint de pagos | HTTP 200 |
| Endpoint de envíos | HTTP 200 |
| Endpoint de notificaciones | HTTP 200 |
| Ruta desconocida | HTTP 404 |
| Comunicación con Azure Functions | Correcta |
| Registro automático de notificación | Correcto |
| Acceso desde Manager | Permitido |
| Acceso desde Worker hacia Gateway | Bloqueado |

La última verificación del endpoint /health fue realizada a las 17:40:24 UTC, obteniendo HTTP 200 OK.

## 15. Administración y mantenibilidad

La utilización de un API Gateway permite centralizar la configuración de las rutas del sistema.

Cuando se incorpora un nuevo microservicio, es posible agregar una ruta correspondiente dentro de nginx.conf.

Los Docker Configs utilizados por Swarm son inmutables.

Para actualizar una configuración se recomienda crear una nueva versión y actualizar el servicio de forma controlada.

Por ejemplo, una configuración futura podría utilizar el nombre tiendapc-nginx-v2.

Los cambios deben validarse antes de aplicarse sobre el entorno operativo.

La configuración del Gateway se encuentra versionada en GitHub.

Actualmente su despliegue se administra de manera independiente del pipeline CD de los ocho microservicios.

## 16. Ventajas de la solución

### Seguridad

Reduce la exposición directa de los componentes del backend y permite restringir el acceso mediante reglas de red.

### Mantenibilidad

Centraliza las rutas y simplifica la administración de las conexiones hacia los microservicios.

### Escalabilidad

Los microservicios pueden aumentar o disminuir sus réplicas sin modificar necesariamente la dirección de acceso utilizada por los clientes.

Docker Swarm administra el descubrimiento de servicios y la distribución interna de solicitudes hacia las tareas disponibles.

### Desacoplamiento

Azure Functions utiliza una dirección común para comunicarse con los microservicios, evitando depender de las direcciones IP individuales de los contenedores.

### Disponibilidad

Docker Swarm administra el servicio y puede reiniciar sus tareas cuando se producen determinados fallos.

Sin embargo, la configuración actual utiliza una única réplica del Gateway asociada al Manager.

## 17. Alcance y limitaciones

El API Gateway implementado proporciona centralización de rutas y protección mediante aislamiento de red.

La configuración actual presenta las siguientes limitaciones:

- No incorpora autenticación JWT para clientes.
- No incorpora limitación de solicitudes por usuario.
- No incorpora terminación HTTPS en NGINX.
- Utiliza una única réplica del Gateway.
- No proporciona alta disponibilidad completa.
- No está expuesto como API pública de Internet.
- Su despliegue no forma parte del pipeline CD de los microservicios.
- El endpoint /health verifica NGINX, pero no la disponibilidad completa del backend.

La protección implementada corresponde principalmente a las restricciones NSG, el aislamiento de red y la ausencia de puertos publicados directamente por los microservicios.

La validación complementaria desde un cliente externo autorizado y las pruebas bajo diferentes niveles de carga quedan pendientes como evidencia adicional de la evaluación.

Estas limitaciones representan posibles mejoras futuras para una implementación empresarial de mayor alcance.

## 18. Documentación relacionada

- [README principal](../README.md)
- [Configuración NGINX](nginx.conf)
- [Docker Stack Azure](../docker-stack-azure.yml)
- [Azure Functions](../function-pedidos/README.md)
- [Microservicio de pedidos](../ms-pedidos/README.md)
- [Microservicio de notificaciones](../ms-notificaciones/README.md)

---

Proyecto académico TiendaPC - Evaluación Parcial 3.

Asignatura: JVY0101.

Java: Diseño y Construcción de Soluciones Nativas en Nube.
