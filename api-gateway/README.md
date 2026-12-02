
# API Gateway NGINX - TiendaPC

## 1. Descripción

Durante la Evaluación Parcial 3 se implementó un API Gateway utilizando NGINX para centralizar las solicitudes HTTP hacia los ocho microservicios que forman parte del sistema TiendaPC.

El API Gateway funciona como intermediario entre los clientes autorizados y los microservicios desplegados mediante Docker Swarm en Microsoft Azure.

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
| IP privada Manager | 10.0.1.4 |
| IP privada Worker | 10.0.1.5 |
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

- nginx.conf: configuración de NGINX y rutas hacia los microservicios.
- README.md: documentación técnica, configuración, despliegue, seguridad y pruebas.

No se requiere construir una imagen Docker personalizada para el Gateway, ya que se utiliza la imagen nginx:stable-alpine y una configuración administrada mediante Docker Configs.

## 5. Arquitectura del API Gateway

```mermaid
flowchart TD
    F[Azure Functions] -->|Red privada autorizada| G[API Gateway NGINX]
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

NGINX recibe las solicitudes autorizadas y las redirige hacia los microservicios correspondientes utilizando los nombres internos de los servicios Docker Swarm.

El cliente no necesita conocer la dirección IP individual de cada contenedor.

## 6. Responsabilidades del API Gateway

Las principales responsabilidades son:

- Centralizar las solicitudes HTTP.
- Redirigir solicitudes hacia los microservicios correspondientes.
- Mantener una dirección común de acceso.
- Facilitar la comunicación con Azure Functions.
- Reducir la exposición directa de los componentes del backend.
- Gestionar rutas desconocidas.
- Proporcionar un endpoint de verificación.
- Facilitar la administración y mantenibilidad.
- Permitir modificaciones del número de réplicas del backend sin cambiar las rutas de acceso.

El control de acceso se realiza principalmente mediante restricciones de red en Microsoft Azure.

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

Ejemplo de solicitud desde el Manager:

```text
http://127.0.0.1:8080/api/productos
```

Destino interno:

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

Ejemplo de las directivas utilizadas:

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

Las cabeceras permiten transmitir información de la solicitud original hacia los microservicios.

La directiva server_tokens off reduce la información sobre la versión de NGINX incluida en las respuestas.

### 8.3. Redireccionamiento

Ejemplo de configuración para productos:

```nginx
location ~ ^/api/productos(/|$) {
    proxy_pass http://tiendapc_ms-productos:8082;
}
```

Esta estrategia se aplica a los ocho microservicios.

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

Código HTTP 200.

Este endpoint permite comprobar que NGINX está operativo.

No verifica por sí solo la disponibilidad completa del backend.

### 8.5. Manejo de rutas desconocidas

```nginx
location / {
    default_type application/json;

    return 404 '{"error":"Ruta no encontrada"}';
}
```

Las solicitudes que no coinciden con las rutas configuradas reciben HTTP 404.

La configuración completa se encuentra en:

[nginx.conf](nginx.conf)

## 9. Despliegue mediante Docker Swarm

### 9.1. Requisitos previos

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
sudo docker network inspect tiendapc-cloud
```

Esta red permite la comunicación entre NGINX y los microservicios distribuidos.

### 9.3. Crear Docker Config

Desde la ubicación que contiene la carpeta api-gateway:

```bash
sudo docker config create \
    tiendapc-nginx-v1 \
    api-gateway/nginx.conf
```

Verificar la configuración:

```bash
sudo docker config ls
```

Docker Configs permite administrar el archivo de configuración de NGINX dentro del clúster.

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

Este modo permite mantener la exposición del Gateway asociada al nodo donde se ejecuta.

### 9.5. Verificar el servicio

```bash
sudo docker service ls
sudo docker service ps tiendapc_api-gateway
sudo docker service logs --tail 50 tiendapc_api-gateway
```

Resultado esperado:

```text
tiendapc_api-gateway    replicated    1/1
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
HTTP/1.1 200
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

Resultado obtenido:

```json
[
    {
        "categoria": "Tarjeta grafica",
        "descripcion": "Producto de prueba EV3",
        "id": 1,
        "imagenes": [],
        "marca": "NVIDIA",
        "nombre": "RTX 3060",
        "precio": 150000.00
    }
]
```

Código HTTP 200.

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
curl: (28) Failed to connect
Timeout was reached
```

Este resultado corresponde al comportamiento esperado de las restricciones de seguridad.

El Worker no dispone de autorización para acceder al puerto 8080 del Manager mediante esa conexión.

### 13.2. Acceso autorizado desde Azure Functions

Azure Functions logró comunicarse correctamente con:

- ms-usuarios.
- ms-notificaciones.

La función obtuvo los datos del usuario y registró correctamente la notificación correspondiente al pedido.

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
| Estado del servicio Swarm | 1/1 |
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
| Acceso desde Worker | Bloqueado |

### 14.1. Escalado ascendente del backend

Se realizó una prueba de escalabilidad horizontal sobre el microservicio ms-productos.

Inicialmente, el servicio disponía de una réplica ejecutándose en el nodo Worker.

Desde el Manager se ejecutó:

```bash
docker service scale --detach=true tiendapc_ms-productos=3
```

Se verificó el estado de los servicios y la distribución de las réplicas:

```bash
docker service ls
docker service ps tiendapc_ms-productos --filter desired-state=running
```

Resultado obtenido:

| Réplica | Nodo | Estado |
|---|---|---|
| ms-productos.1 | vm-tiendapc-worker | Running |
| ms-productos.2 | vm-tiendapc-manager | Running |
| ms-productos.3 | vm-tiendapc-worker | Running |

El servicio alcanzó correctamente el estado 3/3.

Docker Swarm distribuyó automáticamente las réplicas entre las dos máquinas virtuales.

No fue necesario modificar la configuración de NGINX.

Se verificó el funcionamiento del endpoint:

```bash
curl -i http://127.0.0.1:8080/api/productos
```

Resultado obtenido: HTTP 200.

### 14.2. Arquitectura durante el escalado

```mermaid
flowchart TD
    C[Cliente autorizado / Manager] --> G[API Gateway NGINX]
    G --> S[Servicio Docker Swarm ms-productos]

    S --> P1[Replica 1 - Worker]
    S --> P2[Replica 2 - Manager]
    S --> P3[Replica 3 - Worker]

    P1 --> DB[(MySQL)]
    P2 --> DB
    P3 --> DB
```

NGINX utiliza el nombre interno del servicio Docker Swarm como destino de las solicitudes.

Docker Swarm administra la distribución interna de conexiones hacia las tareas disponibles.

Esto permite ajustar el número de réplicas sin modificar la dirección de acceso utilizada por los clientes.

### 14.3. Pruebas de carga

Se realizaron dos pruebas controladas mediante solicitudes HTTP GET.

| Parámetro | Valor |
|---|---|
| Endpoint | /api/productos |
| Método HTTP | GET |
| Solicitudes por escenario | 100 |
| Concurrencia máxima | 10 |
| Tiempo máximo por solicitud | 15 segundos |
| Origen | VM Manager |
| Acceso | API Gateway NGINX |
| Primera prueba | Tres réplicas |
| Segunda prueba | Una réplica |

Comando utilizado para generar las solicitudes:

```bash
seq 1 100 | xargs -P 10 -I '{}' curl -s \
    --max-time 15 \
    -o /dev/null \
    -w "%{http_code} %{time_total}\n" \
    http://127.0.0.1:8080/api/productos
```

Las solicitudes GET permiten verificar el funcionamiento sin modificar los registros almacenados en la base de datos.

El script completo para obtener las estadísticas se encuentra documentado en el README principal.

### 14.4. Resultados con tres réplicas

```text
=== PRUEBA DE CARGA TIENDAPC ===
Solicitudes: 100
Concurrencia: 10
Endpoint: /api/productos

=== CODIGOS HTTP ===
    100 200

=== ESTADISTICAS ===
Solicitudes totales: 100
Solicitudes exitosas: 100
Solicitudes fallidas: 0
Tasa de exito: 100.00%
Tiempo promedio: 89.04 ms
Tiempo minimo: 9.19 ms
Tiempo maximo: 690.93 ms
Duracion total: 1.27 segundos
```

Las 100 solicitudes fueron procesadas correctamente mediante el API Gateway.

### 14.5. Escalado descendente

Después de realizar las pruebas con tres réplicas, se restauró la configuración original del microservicio.

```bash
docker service scale --detach=true tiendapc_ms-productos=1
```

Se verificaron los servicios:

```bash
docker service ls
docker service ps tiendapc_ms-productos --filter desired-state=running
```

El microservicio regresó correctamente al estado 1/1.

La réplica restante continuó ejecutándose en el nodo Worker.

Posteriormente se verificó nuevamente el endpoint:

```bash
curl -i http://127.0.0.1:8080/api/productos
```

Resultado obtenido: HTTP 200.

El producto almacenado en MySQL fue recuperado correctamente.

### 14.6. Resultados con una réplica

Se ejecutó nuevamente el mismo procedimiento de prueba.

```text
=== PRUEBA DE CARGA TIENDAPC ===
Solicitudes: 100
Concurrencia: 10
Endpoint: /api/productos

=== CODIGOS HTTP ===
    100 200

=== ESTADISTICAS ===
Solicitudes totales: 100
Solicitudes exitosas: 100
Solicitudes fallidas: 0
Tasa de exito: 100.00%
Tiempo promedio: 25.63 ms
Tiempo minimo: 10.49 ms
Tiempo maximo: 50.02 ms
Duracion total: 0.55 segundos
```

### 14.7. Comparación de rendimiento

| Indicador | Una réplica | Tres réplicas |
|---|---:|---:|
| Solicitudes realizadas | 100 | 100 |
| Concurrencia máxima | 10 | 10 |
| Solicitudes exitosas | 100 | 100 |
| Solicitudes fallidas | 0 | 0 |
| Respuestas HTTP 200 | 100 | 100 |
| Tasa de éxito | 100% | 100% |
| Tiempo promedio | 25,63 ms | 89,04 ms |
| Tiempo mínimo | 10,49 ms | 9,19 ms |
| Tiempo máximo | 50,02 ms | 690,93 ms |
| Duración total | 0,55 s | 1,27 s |
| Solicitudes por segundo aproximadas | 181,82 | 78,74 |

El API Gateway permitió procesar correctamente las 200 solicitudes realizadas entre ambos escenarios.

No se registraron solicitudes fallidas ni tiempos de espera agotados durante estas pruebas.

### 14.8. Consumo de recursos

Después de las pruebas se verificaron los recursos disponibles de ambas máquinas virtuales.

Comandos utilizados:

```bash
hostname
free -h
uptime
docker stats --no-stream
```

| Indicador | Manager | Worker |
|---|---:|---:|
| CPU | 2 vCPU | 2 vCPU |
| RAM total | 7,7 GiB | 7,7 GiB |
| RAM utilizada antes | 1,9 GiB | 1,9 GiB |
| RAM utilizada después | 2,2 GiB | 2,2 GiB |
| RAM disponible después | 5,5 GiB | 5,6 GiB |
| Carga promedio de 1 minuto | 0,05 | 0,12 |
| Réplicas de productos | 1 | 2 |

Consumo individual de las réplicas:

| Réplica | Nodo | Memoria | CPU |
|---|---|---:|---:|
| ms-productos.1 | Worker | 261,7 MiB | 0,07% |
| ms-productos.2 | Manager | 252,6 MiB | 0,08% |
| ms-productos.3 | Worker | 259,2 MiB | 0,10% |
| Total memoria | | 773,5 MiB | |

El contenedor del API Gateway registró aproximadamente 4,684 MiB de memoria en la medición posterior a la prueba.

No se observó saturación de recursos en las mediciones realizadas.

Estos valores corresponden al estado posterior a las pruebas y no representan necesariamente los máximos alcanzados durante la ejecución.

### 14.9. Análisis de resultados

La configuración de NGINX permaneció sin modificaciones durante las pruebas realizadas con una y tres réplicas.

Ambas configuraciones procesaron correctamente todas las solicitudes.

La configuración de una réplica presentó un menor tiempo promedio de respuesta durante esta prueba particular.

Entre los posibles factores que podrían influir se encuentran:

- El volumen reducido de solicitudes.
- El calentamiento de las aplicaciones.
- La utilización de caché.
- La comunicación entre diferentes nodos.
- La utilización de una instancia MySQL compartida.
- La distribución de conexiones entre contenedores.

Las mediciones realizadas no permiten determinar una causa exacta ni establecer la capacidad máxima del sistema.

La escalabilidad horizontal permite aumentar la capacidad potencial de procesamiento y distribuir las tareas entre diferentes nodos, pero no garantiza menores tiempos de respuesta bajo cualquier condición.

Las pruebas demostraron que es posible modificar el número de réplicas del backend sin cambiar las rutas configuradas en NGINX.

No se realizaron mediciones continuas durante las transiciones entre cantidades de réplicas, por lo que no se afirma que exista ausencia absoluta de interrupciones durante los cambios.

### 14.10. Resultado final

| Verificación | Resultado |
|---|---|
| Gateway con una réplica de productos | Operativo |
| Gateway con tres réplicas de productos | Operativo |
| Escalado ascendente de 1 a 3 | Exitoso |
| Distribución entre Manager y Worker | Exitosa |
| Escalado descendente de 3 a 1 | Exitoso |
| Solicitudes totales | 200 |
| Solicitudes exitosas | 200 |
| Solicitudes fallidas | 0 |
| Tasa de éxito | 100% |
| Modificación de rutas NGINX | No requerida |
| Configuración original restaurada | Correctamente |
| Servicios operativos al finalizar | 10/10 |

Estas pruebas aportan evidencia para los indicadores IE8, IE12 e IE15 de la Evaluación Parcial 3.

Los resultados completos se encuentran en la sección 12.2 del [README principal](../README.md).

### 14.11. Validación desde cliente externo autorizado

El 2 de diciembre de 2026 se realizó una prueba de extremo a extremo desde un computador Windows externo, utilizando un túnel SSH autenticado mediante clave privada.

El acceso se realizó mediante http://127.0.0.1:18080, redirigiendo las solicitudes hacia el API Gateway NGINX desplegado en Azure.

No fue necesario modificar las reglas NSG ni exponer públicamente el puerto 8080.

| Prueba | Resultado |
|---|---|
| Autenticación SSH | Exitosa |
| Túnel SSH | Operativo |
| Endpoint /health | HTTP 200 |
| Usuarios | HTTP 200 |
| Productos | HTTP 200 |
| Inventarios | HTTP 200 |
| Carritos | HTTP 200 |
| Pedidos | HTTP 200 |
| Pagos | HTTP 200 |
| Envíos | HTTP 200 |
| Notificaciones | HTTP 200 |
| Creación de pedido desde Windows | HTTP 201 |
| ID del pedido | 4 |
| ID del usuario | 1 |
| ID del producto | 1 |
| Cantidad | 1 |
| Total del pedido | 150000 |
| Estado del pedido | PENDIENTE |
| Procesamiento mediante Azure Functions | Exitoso |
| ID de la notificación | 3 |
| Consulta de notificación por pedidoId | HTTP 200 |
| Duración de Azure Functions | 1117,61 ms |
| Tiempo entre registros de pedido y notificación | 6,94 segundos |

La función ProcesarPedidoCreado registró una ejecución exitosa en Application Insights a las 20:06:37 UTC.

La notificación asociada al pedido número 4 fue registrada automáticamente con el tipo PEDIDO_CREADO.

El flujo comprobado fue:

Cliente Windows -> Túnel SSH -> API Gateway -> ms-pedidos -> Azure Queue Storage -> Azure Functions -> API Gateway -> ms-notificaciones -> MySQL.

Finalmente, el cliente externo recuperó la notificación mediante GET /api/notificaciones/pedido/4.

Esta prueba complementa las pruebas anteriores de escalabilidad horizontal y carga realizadas con una y tres réplicas de ms-productos.

La validación demuestra el funcionamiento de extremo a extremo mediante acceso autorizado, sin publicar el API Gateway directamente en Internet.

## 15. Administración y mantenibilidad

La utilización de un API Gateway permite centralizar la configuración de las rutas del sistema.

Cuando se incorpora un nuevo microservicio, es posible agregar una ruta correspondiente dentro del archivo nginx.conf.

Los Docker Configs utilizados por Docker Swarm son inmutables.

Para actualizar una configuración se recomienda:

1. Modificar el archivo nginx.conf.
2. Validar la configuración.
3. Crear una nueva versión del Docker Config.
4. Actualizar el servicio NGINX.
5. Verificar el funcionamiento de las rutas.
6. Comprobar el estado del servicio.
7. Revisar los registros de ejecución.

Una configuración futura podría utilizar el nombre:

```text
tiendapc-nginx-v2
```

Los cambios deben validarse antes de aplicarse sobre el entorno operativo.

La configuración del Gateway se encuentra versionada en GitHub.

Actualmente su despliegue se administra independientemente del pipeline CD de los ocho microservicios.

## 16. Ventajas de la solución

### 16.1. Seguridad

Reduce la exposición directa de los componentes del backend y permite restringir los accesos mediante reglas de red.

Los microservicios no requieren publicar individualmente sus puertos hacia Internet.

### 16.2. Mantenibilidad

Centraliza la configuración de rutas y simplifica la administración de las conexiones hacia los microservicios.

Permite incorporar nuevos servicios mediante modificaciones controladas en nginx.conf.

### 16.3. Escalabilidad

Los microservicios pueden aumentar o disminuir sus réplicas sin modificar necesariamente las direcciones utilizadas por los clientes.

Docker Swarm administra el descubrimiento de servicios y la distribución interna de conexiones hacia las tareas disponibles.

Las pruebas realizadas con ms-productos comprobaron el funcionamiento del Gateway con una y tres réplicas.

### 16.4. Desacoplamiento

Azure Functions utiliza una dirección común para comunicarse con los microservicios.

Esto evita depender directamente de las direcciones IP individuales de los contenedores.

### 16.5. Disponibilidad

Docker Swarm administra el servicio y puede reiniciar sus tareas cuando se producen determinados fallos.

Sin embargo, la configuración actual utiliza una única réplica del Gateway asociada al Manager.

Por esta razón, la solución actual no proporciona alta disponibilidad completa.

### 16.6. Integración

El API Gateway facilita la comunicación entre microservicios, componentes de infraestructura y funciones serverless.

La integración con Azure Functions permite consultar los datos de los usuarios y registrar automáticamente las notificaciones asociadas a los pedidos.

## 17. Alcance y limitaciones

El API Gateway implementado proporciona centralización de rutas y protección mediante aislamiento de red.

La configuración actual presenta las siguientes limitaciones:

- No incorpora autenticación JWT para clientes.
- No incorpora limitación de solicitudes por usuario.
- No incorpora terminación HTTPS en NGINX.
- Utiliza una única réplica del Gateway.
- No proporciona alta disponibilidad completa.
- No está expuesto como una API pública de Internet.
- Su despliegue no forma parte del pipeline CD de los microservicios.
- El endpoint /health verifica NGINX, pero no la disponibilidad completa del backend.
- El escalado de los microservicios se realiza manualmente.
- No se implementó un autoscaler basado en métricas.
- No se realizaron pruebas prolongadas hasta alcanzar saturación.

La protección implementada corresponde principalmente a las restricciones NSG, el aislamiento de red y la ausencia de puertos publicados directamente por los microservicios.

Las pruebas de escalabilidad y carga mediante el API Gateway fueron realizadas correctamente con una y tres réplicas del microservicio ms-productos.

La validación desde un cliente externo autorizado fue realizada exitosamente mediante un túnel SSH.

Estas limitaciones representan posibles mejoras futuras para una implementación empresarial de mayor alcance.

## 18. Documentación relacionada

- [README principal](../README.md)
- [Configuración NGINX](nginx.conf)
- [Docker Stack Azure](../docker-stack-azure.yml)
- [Azure Functions](../function-pedidos/README.md)
- [Microservicio de usuarios](../ms-usuarios/README.md)
- [Microservicio de productos](../ms-productos/README.md)
- [Microservicio de inventario](../ms-inventario/README.md)
- [Microservicio de carrito](../ms-carrito/README.md)
- [Microservicio de pedidos](../ms-pedidos/README.md)
- [Microservicio de pagos](../ms-pagos/README.md)
- [Microservicio de envíos](../ms-envios/README.md)
- [Microservicio de notificaciones](../ms-notificaciones/README.md)

---

Proyecto académico TiendaPC – Evaluación Parcial 3.

Asignatura JVY0101 – Java: Diseño y Construcción de Soluciones Nativas en Nube.
