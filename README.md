
# TiendaPC – Microservicios EP3

Proyecto académico de la asignatura JVY0101 – Java: Diseño y Construcción de Soluciones Nativas en Nube.

## 1. Presentación del proyecto

TiendaPC representa una tienda de componentes de computadores mediante una arquitectura distribuida de ocho microservicios independientes, desarrollados con Java y Spring Boot.

Durante la Evaluación Parcial 3 se incorporaron tecnologías de contenedores, orquestación, automatización de despliegues, infraestructura cloud y procesamiento asíncrono de eventos.

### 1.1. Objetivos

- Implementar una arquitectura de microservicios.
- Dockerizar las aplicaciones.
- Facilitar la ejecución mediante Docker Compose.
- Administrar servicios distribuidos mediante Docker Swarm.
- Desplegar la infraestructura en Microsoft Azure.
- Automatizar la integración y el despliegue continuo.
- Implementar infraestructura como código.
- Centralizar las solicitudes mediante un API Gateway.
- Incorporar procesamiento asíncrono mediante Azure Queue Storage.
- Implementar una solución serverless mediante Azure Functions.
- Aplicar mecanismos de seguridad e idempotencia.
- Demostrar escalabilidad horizontal.

### 1.2. Tecnologías utilizadas

| Componente | Tecnología |
|---|---|
| Lenguaje de programación | Java 21 |
| Framework | Spring Boot 4.0.8 |
| Persistencia | Spring Data JPA |
| Base de datos | MySQL 8.4 |
| Compilación | Maven |
| Pruebas | JUnit, Mockito y H2 |
| Contenedores | Docker |
| Ejecución local | Docker Compose |
| Orquestación | Docker Swarm |
| Plataforma cloud | Microsoft Azure |
| Registro de imágenes | Azure Container Registry |
| CI/CD | GitHub Actions |
| Infraestructura como código | Azure Bicep |
| API Gateway | NGINX |
| Mensajería asíncrona | Azure Queue Storage |
| Serverless | Azure Functions |
| Identidad | Microsoft Entra ID |
| Autenticación federada | OpenID Connect |
| Seguridad | RBAC, Docker Secrets, VNet y NSG |
| Monitorización | Application Insights |

## 2. Estructura del repositorio

```text
TiendaPC-Microservicios-EP3/
├── .github/
│   └── workflows/
│       ├── ci.yml
│       ├── cd.yml
│       └── infra.yml
├── api-gateway/
│   ├── nginx.conf
│   └── README.md
├── function-pedidos/
│   ├── src/
│   ├── host.json
│   ├── pom.xml
│   └── README.md
├── infra/
│   └── main.bicep
├── ms-usuarios/
├── ms-productos/
├── ms-inventario/
├── ms-carrito/
├── ms-pedidos/
├── ms-pagos/
├── ms-envios/
├── ms-notificaciones/
├── docker-compose.yml
├── docker-stack.yml
├── docker-stack-azure.yml
├── .gitignore
└── README.md
```

Cada microservicio cuenta con código fuente, configuración, archivo pom.xml, Dockerfile y documentación independiente.

## 3. Microservicios del sistema

| Microservicio | Puerto | Base de datos | Endpoint principal |
|---|---:|---|---|
| Usuarios | 8081 | tienda_usuarios_db | /api/usuarios |
| Productos | 8082 | tienda_productos_db | /api/productos |
| Inventario | 8083 | tienda_inventario_db | /api/inventarios |
| Carrito | 8084 | tienda_carrito_db | /api/carritos |
| Pedidos | 8085 | tienda_pedidos_db | /api/pedidos |
| Pagos | 8086 | tienda_pagos_db | /api/pagos |
| Envíos | 8087 | tienda_envios_db | /api/envios |
| Notificaciones | 8088 | tienda_notificaciones_db | /api/notificaciones |

### 3.1. Responsabilidades

- **ms-usuarios:** administración de usuarios y sus datos personales.
- **ms-productos:** administración del catálogo de componentes de computadores.
- **ms-inventario:** gestión de existencias.
- **ms-carrito:** administración de productos agregados al carrito.
- **ms-pedidos:** creación y administración de pedidos, incluyendo publicación de eventos.
- **ms-pagos:** administración de registros de pagos.
- **ms-envios:** administración de información y estados de envío.
- **ms-notificaciones:** registro de notificaciones y prevención de duplicados asociados a pedidos.

Cada microservicio dispone de una base de datos lógica independiente dentro de una instancia MySQL compartida.

En Azure, los puertos de los microservicios no se publican directamente hacia Internet.

### 3.2. Documentación individual

- [Microservicio de usuarios](ms-usuarios/README.md)
- [Microservicio de productos](ms-productos/README.md)
- [Microservicio de inventario](ms-inventario/README.md)
- [Microservicio de carrito](ms-carrito/README.md)
- [Microservicio de pedidos](ms-pedidos/README.md)
- [Microservicio de pagos](ms-pagos/README.md)
- [Microservicio de envíos](ms-envios/README.md)
- [Microservicio de notificaciones](ms-notificaciones/README.md)
- [API Gateway](api-gateway/README.md)
- [Azure Functions](function-pedidos/README.md)

## 4. Arquitectura del sistema

```mermaid
flowchart TD
    GH[GitHub Actions CI/CD] --> ACR[Azure Container Registry]
    ACR --> SW

    C[Cliente autorizado] --> GW

    subgraph SW[Docker Swarm en Azure]
        GW[API Gateway NGINX]

        GW --> U[ms-usuarios]
        GW --> PR[ms-productos]
        GW --> I[ms-inventario]
        GW --> CA[ms-carrito]
        GW --> P[ms-pedidos]
        GW --> PA[ms-pagos]
        GW --> E[ms-envios]
        GW --> N[ms-notificaciones]

        U --> DB[(MySQL)]
        PR --> DB
        I --> DB
        CA --> DB
        P --> DB
        PA --> DB
        E --> DB
        N --> DB
    end

    P -->|PEDIDO_CREADO| Q[Azure Queue Storage]
    Q -->|Queue Trigger| F[Azure Functions]
    F -->|Red privada| GW
    F --> AI[Application Insights]
```

La arquitectura permite separar las responsabilidades del sistema y administrar los componentes de manera independiente.

### 4.1. Flujo de procesamiento de pedidos

1. Un cliente autorizado realiza una solicitud al API Gateway.
2. NGINX redirige la solicitud hacia ms-pedidos.
3. El microservicio registra el pedido en MySQL.
4. Se genera el evento PEDIDO_CREADO.
5. El evento se publica en Azure Queue Storage.
6. Azure Functions consume el mensaje mediante Queue Trigger.
7. La función valida los datos recibidos.
8. Azure Functions consulta los datos del usuario mediante el API Gateway.
9. La función solicita la creación de una notificación.
10. ms-notificaciones almacena el registro correspondiente en MySQL.
11. Application Insights registra el resultado del procesamiento.

```mermaid
sequenceDiagram
    participant C as Cliente
    participant G as API Gateway
    participant P as ms-pedidos
    participant Q as Azure Queue
    participant F as Azure Functions
    participant U as ms-usuarios
    participant N as ms-notificaciones

    C->>G: POST /api/pedidos
    G->>P: Crear pedido
    P->>P: Guardar pedido en MySQL
    P->>Q: Publicar PEDIDO_CREADO
    P-->>G: HTTP 201
    G-->>C: Pedido creado

    Q->>F: Entregar evento
    F->>G: Consultar usuario
    G->>U: GET usuario
    U-->>G: Datos del usuario
    G-->>F: HTTP 200

    F->>G: POST notificacion
    G->>N: Registrar notificacion
    N-->>G: HTTP 201
    G-->>F: Registro exitoso
```

Las notificaciones se almacenan en la base de datos. El envío real de correos electrónicos no forma parte del alcance actual.

La creación de un pedido tampoco ejecuta automáticamente pagos, envíos o descuentos de inventario.

## 5. Ejecución local con Docker

### 5.1. Requisitos

- Java 21.
- Maven.
- Git.
- Docker Desktop con motor Linux.
- PowerShell.
- Puertos 8081 al 8088 disponibles.

### 5.2. Clonar el repositorio

```powershell
git clone https://github.com/JuanLecarosDuarte21/TiendaPC-Microservicios-EP3.git

cd TiendaPC-Microservicios-EP3
```

Los comandos de esta documentación se ejecutan desde la raíz del proyecto, salvo que se indique lo contrario.

### 5.3. Dockerización

Cada microservicio utiliza una construcción Docker de múltiples etapas.

La primera etapa utiliza Maven y Java 21 para compilar la aplicación.

La segunda etapa utiliza Eclipse Temurin Java 21 JRE para ejecutar el archivo JAR generado.

Esta separación permite reducir los componentes innecesarios de la imagen final.

Entre las optimizaciones incorporadas se encuentran:

- Construcción multi-stage.
- Separación de compilación y ejecución.
- Utilización de imágenes JRE para ejecución.
- Aprovechamiento de caché durante la construcción.
- Ejecución mediante usuario no privilegiado.
- Configuración mediante variables de entorno.
- Separación de las credenciales del código fuente.

Construir las ocho imágenes:

```powershell
$servicios = @(
    "usuarios",
    "productos",
    "inventario",
    "carrito",
    "pedidos",
    "pagos",
    "envios",
    "notificaciones"
)

foreach ($ms in $servicios) {
    docker build -t "ms-${ms}:1.0" "./ms-$ms"

    if ($LASTEXITCODE -ne 0) {
        throw "Error construyendo ms-$ms"
    }
}
```

Verificar las imágenes:

```powershell
docker images
```

### 5.4. Configuración de variables de entorno

Configurar las contraseñas en PowerShell:

```powershell
$env:MYSQL_ROOT_PASSWORD = Read-Host "Contraseña root de MySQL" -MaskInput

$env:DB_PASSWORD = Read-Host "Contraseña del usuario tiendapc" -MaskInput
```

La opción MaskInput requiere PowerShell 7.

Las contraseñas deben coincidir con las credenciales existentes si se reutiliza un volumen MySQL.

No se deben almacenar contraseñas reales en GitHub.

### 5.5. Volumen persistente de MySQL

Crear el volumen externo:

```powershell
docker volume create mysql-carrito-ep3-data
```

Iniciar MySQL:

```powershell
docker compose up -d mysql
```

Verificar su estado:

```powershell
docker compose ps
```

Ingresar a MySQL:

```powershell
docker compose exec mysql mysql -u root -p
```

### 5.6. Creación de bases de datos

En una instalación nueva, ejecutar:

```sql
CREATE DATABASE IF NOT EXISTS tienda_usuarios_db;
CREATE DATABASE IF NOT EXISTS tienda_productos_db;
CREATE DATABASE IF NOT EXISTS tienda_inventario_db;
CREATE DATABASE IF NOT EXISTS tienda_carrito_db;
CREATE DATABASE IF NOT EXISTS tienda_pedidos_db;
CREATE DATABASE IF NOT EXISTS tienda_pagos_db;
CREATE DATABASE IF NOT EXISTS tienda_envios_db;
CREATE DATABASE IF NOT EXISTS tienda_notificaciones_db;
```

Crear el usuario de aplicación:

```sql
CREATE USER IF NOT EXISTS 'tiendapc'@'%'
IDENTIFIED BY 'CONTRASENA_APP';
```

Reemplazar CONTRASENA_APP por la contraseña configurada de manera privada.

Si el usuario ya existe, verificar que su contraseña coincida con la configuración actual.

Asignar permisos:

```sql
GRANT ALL PRIVILEGES ON tienda_usuarios_db.* TO 'tiendapc'@'%';
GRANT ALL PRIVILEGES ON tienda_productos_db.* TO 'tiendapc'@'%';
GRANT ALL PRIVILEGES ON tienda_inventario_db.* TO 'tiendapc'@'%';
GRANT ALL PRIVILEGES ON tienda_carrito_db.* TO 'tiendapc'@'%';
GRANT ALL PRIVILEGES ON tienda_pedidos_db.* TO 'tiendapc'@'%';
GRANT ALL PRIVILEGES ON tienda_pagos_db.* TO 'tiendapc'@'%';
GRANT ALL PRIVILEGES ON tienda_envios_db.* TO 'tiendapc'@'%';
GRANT ALL PRIVILEGES ON tienda_notificaciones_db.* TO 'tiendapc'@'%';

FLUSH PRIVILEGES;

SHOW DATABASES;
```

Salir de MySQL:

```sql
EXIT;
```

### 5.7. Docker Compose

El archivo docker-compose.yml permite ejecutar los ocho microservicios y MySQL mediante una configuración centralizada.

```powershell
docker compose up -d
```

Consultar los contenedores:

```powershell
docker compose ps
```

Consultar los registros:

```powershell
docker compose logs --tail 50 ms-productos
```

La configuración utiliza:

- Red bridge.
- Volumen persistente para MySQL.
- Variables de entorno.
- Healthcheck de MySQL.
- Puertos publicados en localhost.
- Dependencias de inicio de los servicios.

La publicación de eventos hacia Azure Queue Storage permanece deshabilitada por defecto en el entorno local.

### 5.8. Verificación de endpoints locales

| Microservicio | URL |
|---|---|
| Usuarios | http://localhost:8081/api/usuarios |
| Productos | http://localhost:8082/api/productos |
| Inventario | http://localhost:8083/api/inventarios |
| Carrito | http://localhost:8084/api/carritos |
| Pedidos | http://localhost:8085/api/pedidos |
| Pagos | http://localhost:8086/api/pagos |
| Envíos | http://localhost:8087/api/envios |
| Notificaciones | http://localhost:8088/api/notificaciones |

Verificar todos los endpoints:

```powershell
$rutas = @(
    "usuarios",
    "productos",
    "inventarios",
    "carritos",
    "pedidos",
    "pagos",
    "envios",
    "notificaciones"
)

for ($i = 0; $i -lt $rutas.Count; $i++) {
    $url = "http://127.0.0.1:$((8081 + $i))/api/$($rutas[$i])"

    Write-Host $url

    curl.exe -sS -o NUL -w "%{http_code}\n" $url
}
```

El resultado esperado es HTTP 200 para los ocho endpoints cuando los servicios se encuentran disponibles.

### 5.9. Detener Docker Compose

```powershell
docker compose down
```

El volumen externo de MySQL conserva los datos registrados.

Docker Compose y Docker Swarm local no deben ejecutarse simultáneamente utilizando los mismos puertos y volumen MySQL.

## 6. Docker Swarm local

Docker Swarm permite administrar servicios, distribuir contenedores y ajustar el número de réplicas de los microservicios.

### 6.1. Inicialización

Verificar el estado de Swarm:

```powershell
docker info --format '{{.Swarm.LocalNodeState}}'
```

Si se encuentra inactivo:

```powershell
docker swarm init
```

Consultar los nodos:

```powershell
docker node ls
```

### 6.2. Despliegue del Stack

Con las imágenes construidas, las variables configuradas y el volumen disponible:

```powershell
docker stack deploy -c docker-stack.yml tiendapc
```

Consultar los servicios:

```powershell
docker stack services tiendapc
```

Consultar las tareas:

```powershell
docker service ls
```

El Stack local utiliza una red overlay denominada tiendapc-overlay.

MySQL se encuentra asociado al nodo docker-desktop. Si se utiliza otro entorno, debe adaptarse la restricción correspondiente.

### 6.3. Escalabilidad local

Aumentar las réplicas:

```powershell
docker service scale tiendapc_ms-productos=3
```

Verificar las tareas:

```powershell
docker service ps tiendapc_ms-productos
```

Comprobar el endpoint:

```powershell
curl.exe -i http://localhost:8082/api/productos
```

Restaurar la configuración inicial:

```powershell
docker service scale tiendapc_ms-productos=1
```

El procedimiento corresponde a escalabilidad horizontal manual.

### 6.4. Detener el Stack local

```powershell
docker stack rm tiendapc
```

Este comando debe ejecutarse únicamente sobre el entorno local cuando corresponda.

No debe ejecutarse sobre el clúster Azure operativo.

## 7. Infraestructura en Microsoft Azure

### 7.1. Recursos utilizados

| Recurso | Nombre |
|---|---|
| Grupo de recursos | rg-tiendapc-ep3 |
| Región | North Central US |
| Máquina virtual Manager | vm-tiendapc-manager |
| Máquina virtual Worker | vm-tiendapc-worker |
| Azure Container Registry | acrtiendapcep3 |
| Red virtual | vnet-tiendapc-ep3 |
| Subred de Functions | subnet-functions |
| Storage Account de eventos | stpcshl27mrqr3bcw |
| Azure Queue | pedidos-creados |
| Azure Function App | func-tiendapc-pedidos-ep3 |
| Application Insights | func-tiendapc-pedidos-ep3 |

### 7.2. Infraestructura como código

La plantilla se encuentra en:

[infra/main.bicep](infra/main.bicep)

La automatización permite crear:

- Azure Storage Account.
- Servicio Queue Storage.
- Cola pedidos-creados.
- Configuraciones de seguridad.
- Metadatos asociados al proyecto.

Medidas de seguridad:

- HTTPS obligatorio.
- TLS 1.2 como versión mínima.
- Acceso público a blobs deshabilitado.
- Autenticación mediante claves compartidas deshabilitada.
- Autorización mediante Microsoft Entra ID y RBAC.

El pipeline de infraestructura se encuentra en:

[.github/workflows/infra.yml](.github/workflows/infra.yml)

El pipeline permite compilar la plantilla, desplegar los recursos y verificar el aprovisionamiento.

Validación previa:

```powershell
az deployment group what-if `
    -g rg-tiendapc-ep3 `
    --template-file infra/main.bicep
```

Despliegue:

```powershell
az deployment group create `
    -g rg-tiendapc-ep3 `
    -n tiendapc-infra `
    --template-file infra/main.bicep `
    --mode Incremental
```

La plantilla Bicep actual automatiza Storage Account y Queue Storage.

Las máquinas virtuales, ACR, redes, identidades, MySQL, Gateway y Function App requieren configuraciones adicionales.

Por lo tanto, la automatización de infraestructura no abarca todavía la totalidad de los recursos cloud.

### 7.3. Docker Swarm en Azure

El clúster dispone de dos máquinas virtuales Linux.

| Nodo | Rol | IP privada | CPU | RAM |
|---|---|---|---|---|
| vm-tiendapc-manager | Manager | 10.0.1.4 | 2 vCPU | 7,7 GiB |
| vm-tiendapc-worker | Worker | 10.0.1.5 | 2 vCPU | 7,7 GiB |

El Manager administra los servicios y coordina la ejecución del clúster.

El Worker permite distribuir la ejecución de los contenedores.

Para crear un clúster nuevo:

```bash
sudo docker swarm init --advertise-addr 10.0.1.4
```

Obtener el comando de incorporación:

```bash
sudo docker swarm join-token worker
```

Desde el Worker:

```bash
sudo docker swarm join --token TOKEN_WORKER 10.0.1.4:2377
```

El token debe permanecer privado.

Verificar los nodos:

```bash
sudo docker node ls
```

Resultado comprobado:

| Nodo | Estado | Disponibilidad | Rol |
|---|---|---|---|
| Manager | Ready | Active | Leader |
| Worker | Ready | Active | Worker |

Las comunicaciones internas de Swarm requieren TCP 2377, TCP/UDP 7946 y UDP 4789, restringidos a los nodos autorizados.

Estos puertos no deben exponerse directamente a Internet.

El clúster existente ya se encuentra inicializado.

### 7.4. Red overlay

Nombre de la red:

```text
tiendapc-cloud
```

Para un nuevo entorno:

```bash
sudo docker network create \
    --driver overlay \
    --attachable \
    tiendapc-cloud
```

La red permite la comunicación entre los contenedores distribuidos en ambos nodos.

### 7.5. MySQL en Azure

MySQL 8.4 se ejecuta como servicio independiente.

Características:

- Nombre interno mysql.
- Red tiendapc-cloud.
- Volumen persistente.
- Bases de datos lógicas independientes.
- Usuario de aplicación tiendapc.
- Puerto 3306 sin publicación directa hacia Internet.

MySQL permanece asociado al nodo que conserva su volumen de datos.

### 7.6. Docker Secrets

La contraseña de MySQL se administra mediante:

```text
mysql_app_password
```

Para crear el secreto en un entorno nuevo:

```bash
sudo docker secret create \
    mysql_app_password \
    /ruta/protegida/password
```

El archivo que contiene la contraseña debe mantenerse fuera del repositorio.

Spring Boot utiliza:

```yaml
SPRING_CONFIG_IMPORT: "configtree:/run/secrets/"
```

El secreto se monta con el nombre:

```text
spring.datasource.password
```

Esto permite evitar contraseñas escritas directamente en los archivos Docker Stack.

### 7.7. Azure Container Registry

Registro utilizado:

```text
acrtiendapcep3.azurecr.io
```

Cada imagen publicada por el pipeline CD utiliza como etiqueta el SHA del commit.

Ejemplo de versión desplegada y comprobada:

```text
acrtiendapcep3.azurecr.io/ms-productos:472ba02a3c77e8bb059ff710f94077de08876586
```

Esto permite identificar la versión desplegada de cada microservicio.

### 7.8. Despliegue cloud

El archivo correspondiente es:

[docker-stack-azure.yml](docker-stack-azure.yml)

Características:

- Imágenes alojadas en ACR.
- Docker Secrets.
- Red overlay externa.
- Variables de entorno.
- Políticas de reinicio.
- Una réplica inicial por microservicio.

El despliegue se realiza automáticamente mediante el pipeline CD.

Para un despliegue manual deben utilizarse las etiquetas correctas de las imágenes y una autenticación vigente en ACR.

```bash
sudo docker stack deploy \
    --with-registry-auth \
    -c docker-stack-azure.yml \
    tiendapc
```

Verificar los servicios desde PowerShell:

```powershell
az vm run-command invoke `
    -g rg-tiendapc-ep3 `
    -n vm-tiendapc-manager `
    --command-id RunShellScript `
    --scripts "docker service ls" `
    --query "value[].message" `
    -o tsv
```

El entorno Azure dispone de diez servicios:

| Servicio | Réplicas finales |
|---|---|
| mysql | 1/1 |
| tiendapc_api-gateway | 1/1 |
| tiendapc_ms-usuarios | 1/1 |
| tiendapc_ms-productos | 1/1 |
| tiendapc_ms-inventario | 1/1 |
| tiendapc_ms-carrito | 1/1 |
| tiendapc_ms-pedidos | 1/1 |
| tiendapc_ms-pagos | 1/1 |
| tiendapc_ms-envios | 1/1 |
| tiendapc_ms-notificaciones | 1/1 |

MySQL y NGINX se administran independientemente del Stack cloud de los ocho microservicios.

## 8. API Gateway NGINX

El API Gateway centraliza las solicitudes hacia los microservicios.

Archivo de configuración:

[api-gateway/nginx.conf](api-gateway/nginx.conf)

Imagen utilizada:

```text
nginx:stable-alpine
```

### 8.1. Rutas

| Ruta | Microservicio | Puerto interno |
|---|---|---:|
| /api/usuarios | ms-usuarios | 8081 |
| /api/productos | ms-productos | 8082 |
| /api/inventarios | ms-inventario | 8083 |
| /api/carritos | ms-carrito | 8084 |
| /api/pedidos | ms-pedidos | 8085 |
| /api/pagos | ms-pagos | 8086 |
| /api/envios | ms-envios | 8087 |
| /api/notificaciones | ms-notificaciones | 8088 |
| /health | NGINX | 80 |

El Gateway utiliza el puerto 80 dentro del contenedor y el puerto 8080 del Manager.

### 8.2. Despliegue

Crear el Docker Config:

```bash
sudo docker config create \
    tiendapc-nginx-v1 \
    api-gateway/nginx.conf
```

Crear el servicio:

```bash
sudo docker service create \
    --name tiendapc_api-gateway \
    --constraint 'node.hostname==vm-tiendapc-manager' \
    --network tiendapc-cloud \
    --publish published=8080,target=80,mode=host \
    --config source=tiendapc-nginx-v1,target=/etc/nginx/nginx.conf \
    nginx:stable-alpine
```

Estos comandos corresponden a la recreación del servicio en un entorno nuevo.

No deben repetirse si el Gateway ya se encuentra operativo.

### 8.3. Seguridad del Gateway

Se implementaron restricciones mediante Network Security Groups.

| Prioridad | Regla | Origen | Destino | Puerto | Acción |
|---|---|---|---|---|---|
| 1100 | Allow-Functions-Gateway | 10.0.2.0/26 | 10.0.1.4 | 8080 | Allow |
| 1101 | Deny-Other-Gateway | Cualquier origen | 10.0.1.4 | 8080 | Deny |

Azure Functions puede comunicarse con el Gateway mediante la subred autorizada.

El acceso SSH administrativo se encuentra restringido a un origen autorizado.

Los microservicios y MySQL no publican directamente sus puertos hacia Internet.

La protección corresponde principalmente a aislamiento de red y control de acceso mediante NSG.

No se implementó JWT ni terminación HTTPS en NGINX.

### 8.4. Verificación desde Manager

```powershell
az vm run-command invoke `
    -g rg-tiendapc-ep3 `
    -n vm-tiendapc-manager `
    --command-id RunShellScript `
    --scripts "curl -sS -i --max-time 15 http://127.0.0.1:8080/health" `
    --query "value[].message" `
    -o tsv
```

Resultado comprobado:

```json
{
    "status": "UP",
    "service": "api-gateway"
}
```

Código HTTP 200.

### 8.5. Verificación desde Worker

```powershell
az vm run-command invoke `
    -g rg-tiendapc-ep3 `
    -n vm-tiendapc-worker `
    --command-id RunShellScript `
    --scripts "curl -sS -i --connect-timeout 5 --max-time 10 http://10.0.1.4:8080/health" `
    --query "value[].message" `
    -o tsv
```

Resultado comprobado:

```text
curl: (28) Failed to connect
Timeout was reached
```

El intento de conexión desde Worker fue bloqueado.

Azure Functions logró comunicarse correctamente mediante la red privada autorizada.

Los comandos Azure VM Run Command ejecutan las solicitudes desde las máquinas virtuales y no corresponden a solicitudes directas desde un cliente externo.

## 9. Integración y despliegue continuo CI/CD

La automatización utiliza GitHub Actions.

### 9.1. Pipeline CI

Archivo:

[.github/workflows/ci.yml](.github/workflows/ci.yml)

El pipeline se ejecuta mediante:

- Push a main.
- Pull request hacia main.
- Ejecución manual.

Utiliza una matriz de ocho microservicios.

Etapas:

1. Descargar el código.
2. Configurar Java 21.
3. Preparar MySQL para pruebas.
4. Compilar las aplicaciones.
5. Ejecutar pruebas automatizadas.
6. Construir las imágenes Docker.

Comando utilizado:

```bash
mvn -B clean verify -DfailIfNoTests=true
```

El microservicio de notificaciones utiliza H2 en memoria para sus pruebas de contexto.

### 9.2. Pipeline CD

Archivo:

[.github/workflows/cd.yml](.github/workflows/cd.yml)

El pipeline CD se activa automáticamente después de una ejecución exitosa de CI correspondiente a un push a main del propio repositorio.

Etapas:

1. Descargar el código validado.
2. Construir las ocho imágenes Docker.
3. Autenticarse en Azure mediante OIDC.
4. Autenticarse en ACR.
5. Publicar las imágenes.
6. Actualizar las etiquetas del Stack.
7. Desplegar los microservicios en Azure Swarm.
8. Verificar las versiones desplegadas.
9. Comprobar los ocho endpoints.

El pipeline verifica que el commit destinado al despliegue corresponda a la versión más reciente de main.

```mermaid
flowchart LR
    A[Git push] --> B[GitHub Actions CI]
    B --> C[Compilacion]
    C --> D[Pruebas automatizadas]
    D --> E[Docker build]
    E --> F[GitHub Actions CD]
    F --> G[Azure Container Registry]
    G --> H[Docker Swarm Azure]
    H --> I[Verificacion HTTP]
```

### 9.3. Autenticación OIDC

GitHub Actions utiliza OpenID Connect para autenticarse con Microsoft Azure.

Los identificadores correspondientes se configuran mediante secretos del repositorio:

```text
AZURE_CLIENT_ID
AZURE_TENANT_ID
AZURE_SUBSCRIPTION_ID
```

Los valores reales no se encuentran publicados en el código.

La identidad federada dispone de permisos para las operaciones autorizadas de publicación y despliegue.

### 9.4. Resultados de CI/CD

Ejecuciones del 2 de diciembre de 2026:

| Pipeline | Commit | Resultado | Duración |
|---|---|---|---|
| CI #6 | 268ad36 | Success | 6m 11s |
| CD #5 | 268ad36 | Success | 3m 54s |
| CI #7 | 472ba02 | Success | 2m 30s |
| CD #6 | 472ba02 | Success | 3m 52s |

El pipeline CI #7 completó correctamente sus ocho trabajos.

El pipeline CD #6 completó la publicación de ocho imágenes y el despliegue correspondiente.

Los ocho microservicios utilizaron las imágenes del commit:

```text
472ba02a3c77e8bb059ff710f94077de08876586
```

Después del despliegue se comprobaron diez servicios operativos.

Evidencias:

- [CI #6](https://github.com/JuanLecarosDuarte21/TiendaPC-Microservicios-EP3/actions/runs/46906920509)
- [CD #5](https://github.com/JuanLecarosDuarte21/TiendaPC-Microservicios-EP3/actions/runs/46908157546)
- [CI #7](https://github.com/JuanLecarosDuarte21/TiendaPC-Microservicios-EP3/actions/runs/46936228102)
- [Historial de despliegues CD](https://github.com/JuanLecarosDuarte21/TiendaPC-Microservicios-EP3/actions/workflows/cd.yml)

El pipeline CD no utiliza la opción prune, conservando los servicios MySQL y NGINX administrados separadamente.

Actualmente Azure Functions y el API Gateway se despliegan mediante procedimientos independientes.

## 10. Azure Queue Storage y Azure Functions

### 10.1. Azure Queue Storage

Cola utilizada:

```text
pedidos-creados
```

Productor:

```text
ms-pedidos
```

Consumidor:

```text
Azure Functions
```

Evento:

```text
PEDIDO_CREADO
```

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

Los mensajes se publican mediante codificación Base64.

La comunicación asíncrona permite desacoplar la creación del pedido del procesamiento de notificaciones.

### 10.2. Configuración del productor

Variables utilizadas:

```text
AZURE_QUEUE_ENABLED=true
AZURE_QUEUE_ENDPOINT
AZURE_QUEUE_NAME=pedidos-creados
AZURE_CLIENT_ID
```

El productor utiliza una identidad administrada con permisos para enviar mensajes a la cola.

Rol:

```text
Storage Queue Data Message Sender
```

La autenticación se realiza mediante Microsoft Entra ID y RBAC.

### 10.3. Azure Functions

Componente:

[function-pedidos/](function-pedidos/)

Nombre:

```text
ProcesarPedidoCreado
```

Trigger utilizado:

```java
@QueueTrigger(
    name = "mensaje",
    queueName = "pedidos-creados",
    connection = "PedidosStorage"
)
```

La función realiza las siguientes operaciones:

1. Consume el mensaje de la cola.
2. Interpreta el contenido JSON.
3. Valida el tipo de evento.
4. Verifica el identificador del pedido.
5. Verifica el identificador del usuario.
6. Valida el total.
7. Consulta los datos del usuario.
8. Obtiene el correo electrónico.
9. Solicita el registro de una notificación.
10. Registra el resultado en Application Insights.

Cuando ocurre un error, la función lanza una excepción para permitir los reintentos correspondientes.

### 10.4. Configuración del procesamiento

Archivo:

[function-pedidos/host.json](function-pedidos/host.json)

| Parámetro | Valor |
|---|---|
| Tamaño de lote | 1 |
| Máximo intervalo de consulta | 10 segundos |
| Visibilidad de reintento | 30 segundos |
| Máximo número de intentos | 5 |
| Codificación | Base64 |

Los mensajes que superan el máximo de intentos pueden ser enviados a:

```text
pedidos-creados-poison
```

Azure Queue Storage puede entregar nuevamente un mensaje.

Por esta razón, ms-notificaciones incorpora idempotencia asociada al identificador del pedido.

### 10.5. Compilación y pruebas

Desde la raíz del proyecto:

```powershell
mvn -f function-pedidos/pom.xml clean test
```

Compilar:

```powershell
mvn -f function-pedidos/pom.xml clean package
```

Resultado comprobado:

- 5 pruebas aprobadas.
- 0 errores.
- Compilación correcta.

Paquete generado:

```text
function-pedidos/target/azure-functions/func-tiendapc-pedidos-ep3
```

### 10.6. Configuración de Function App

Características:

- Runtime Java 21.
- Azure Functions Runtime 4.
- Sistema operativo Linux.
- Almacenamiento de host.
- Integración con Application Insights.
- Integración con red virtual.
- Acceso autorizado a Azure Queue Storage.

Variable de acceso al Gateway:

```text
GATEWAY_BASE_URL=http://10.0.1.4:8080
```

La conexión PedidosStorage debe configurarse con los permisos necesarios.

No deben publicarse cadenas de conexión ni credenciales.

### 10.7. Empaquetado y despliegue

Generar el paquete ZIP desde PowerShell:

```powershell
$stage = (
    Resolve-Path ".\function-pedidos\target\azure-functions\func-tiendapc-pedidos-ep3"
).Path

$zip = Join-Path (
    Resolve-Path ".\function-pedidos\target"
).Path "function-pedidos-linux.zip"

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
}
finally {
    $archive.Dispose()
}
```

Desplegar:

```powershell
az functionapp deployment source config-zip `
    -g rg-tiendapc-ep3 `
    -n func-tiendapc-pedidos-ep3 `
    --src "$zip"
```

Verificar las funciones:

```powershell
az functionapp function list `
    -g rg-tiendapc-ep3 `
    -n func-tiendapc-pedidos-ep3 `
    --query "[].{Nombre:name,Deshabilitada:isDisabled}" `
    -o table
```

No es necesario repetir el despliegue si no existen modificaciones en el código de Azure Functions.

### 10.8. Application Insights

Consultar las ejecuciones:

```powershell
az monitor app-insights query `
    --app func-tiendapc-pedidos-ep3 `
    -g rg-tiendapc-ep3 `
    --analytics-query "requests | where name contains 'ProcesarPedidoCreado' | project timestamp, name, success, resultCode, duration, operation_Id | order by timestamp desc | take 10" `
    --offset 24h `
    -o json
```

El comando requiere la extensión application-insights de Azure CLI.

Resultados comprobados:

| Ejecución UTC | Resultado | Duración aproximada |
|---|---|---:|
| 02/12/2026 14:15:58 | Success | 964,54 ms |
| 02/12/2026 17:24:00 | Success | 1280,41 ms |
| 02/12/2026 17:31:40 | Success | 537,18 ms |

Las ejecuciones asociadas a los pedidos y al evento repetido finalizaron correctamente.

## 11. Pruebas de integración e idempotencia

### 11.1. Datos utilizados

Usuario de prueba:

| Campo | Valor |
|---|---|
| ID | 1 |
| Nombre | Usuario Prueba |
| Correo | prueba.ev3@example.com |

Producto de prueba:

| Campo | Valor |
|---|---|
| ID | 1 |
| Nombre | RTX 3060 |
| Marca | NVIDIA |
| Precio | 150000 |

Pedido comprobado:

| Campo | Valor |
|---|---|
| ID | 3 |
| Usuario | 1 |
| Cantidad | 2 |
| Total | 300000 |
| Estado | PENDIENTE |

### 11.2. Creación del pedido

Endpoint:

```text
POST /api/pedidos
```

La estructura del cuerpo de la solicitud se encuentra documentada en el microservicio de pedidos.

Resultado comprobado:

```text
HTTP 201 Created
```

El pedido fue registrado correctamente y se publicó el evento correspondiente en Azure Queue Storage.

### 11.3. Verificación de la cola

```powershell
az storage message peek `
    --account-name stpcshl27mrqr3bcw `
    --queue-name pedidos-creados `
    --num-messages 32 `
    --auth-mode login `
    -o json
```

Durante una prueba controlada se deshabilitó temporalmente Azure Functions para observar el evento publicado.

Posteriormente, la función fue habilitada y procesó los mensajes.

La Function App permanece habilitada después de las pruebas.

### 11.4. Verificación de la notificación

Endpoint:

```text
GET /api/notificaciones/pedido/{pedidoId}
```

Consultar la notificación asociada al pedido 3:

```powershell
az vm run-command invoke `
    -g rg-tiendapc-ep3 `
    -n vm-tiendapc-manager `
    --command-id RunShellScript `
    --scripts "curl -sS -i --max-time 15 http://127.0.0.1:8080/api/notificaciones/pedido/3" `
    --query "value[].message" `
    -o tsv
```

Resultado comprobado:

| Campo | Valor |
|---|---|
| ID notificación | 2 |
| pedidoId | 3 |
| Destinatario | prueba.ev3@example.com |
| Tipo | PEDIDO_CREADO |
| Estado | PENDIENTE |
| Fecha de creación | 2026-12-02T17:24:01.572087 |

Mensaje generado:

```text
Su pedido Nro. 3 ha sido creado correctamente. Total: 300000. Estado: PENDIENTE
```

### 11.5. Idempotencia

El microservicio de notificaciones incorpora una restricción de unicidad:

```java
@Column(name = "pedido_id", unique = true)
private Long pedidoId;
```

Antes de registrar una notificación, el servicio verifica si existe un registro asociado al mismo pedido.

Si existe, devuelve el registro anterior.

También incorpora manejo de excepciones de integridad de datos.

La restricción permite prevenir duplicados, aunque las condiciones de concurrencia elevada requieren pruebas adicionales.

### 11.6. Simulación de evento duplicado

Construir un evento equivalente al pedido procesado:

```powershell
$eventoDuplicado = @{
    evento = "PEDIDO_CREADO"
    pedidoId = 3
    usuarioId = 1
    total = 300000
    estado = "PENDIENTE"
    fechaEvento = [DateTime]::UtcNow.ToString("o")
} | ConvertTo-Json -Compress

$eventoDuplicadoBase64 = [Convert]::ToBase64String(
    [System.Text.Encoding]::UTF8.GetBytes(
        $eventoDuplicado
    )
)
```

Enviar el evento:

```powershell
az storage message put `
    --account-name stpcshl27mrqr3bcw `
    --queue-name pedidos-creados `
    --content "$eventoDuplicadoBase64" `
    --auth-mode login `
    -o json
```

Esta operación requiere autorización sobre la cola.

Durante las pruebas se asignó temporalmente el rol Storage Queue Data Message Sender al usuario administrativo, limitado a la cola pedidos-creados.

El permiso se conservará hasta finalizar la grabación demostrativa.

Posteriormente se retirará únicamente el permiso temporal.

Los permisos de las identidades administradas utilizadas por los servicios deben conservarse.

### 11.7. Resultados de idempotencia

| Indicador | Resultado |
|---|---|
| Notificaciones antes del evento repetido | 2 |
| Notificaciones después del evento repetido | 2 |
| Notificaciones duplicadas generadas | 0 |
| Identificador de la notificación | Conservado |
| Fecha de creación | Conservada |
| Ejecución Azure Functions | Success |
| Mensajes visibles pendientes | 0 |

La notificación ID 1 corresponde a una prueba anterior a la actualización del modelo y conserva pedidoId=null.

La notificación ID 2 corresponde al pedido ID 3.

### 11.8. Verificación de mensajes fallidos

```powershell
az storage queue exists `
    --account-name stpcshl27mrqr3bcw `
    --name pedidos-creados-poison `
    --auth-mode login `
    -o json
```

Resultado comprobado:

```json
{
    "exists": false
}
```

La ausencia de mensajes visibles no demuestra por sí sola el procesamiento correcto.

Por este motivo también se verificaron los registros de MySQL y Application Insights.

### 11.9. Resumen de pruebas realizadas

| Prueba | Resultado |
|---|---|
| Compilación de microservicios | Correcta |
| Pruebas de notificaciones | 6 aprobadas |
| Pruebas de Azure Functions | 5 aprobadas |
| Creación de producto | HTTP 201 |
| Creación de pedido ID 3 | HTTP 201 |
| Publicación del evento | Correcta |
| Consumo del evento | Correcto |
| Registro de notificación | Correcto |
| Consulta de notificación por pedido | HTTP 200 |
| Procesamiento de evento duplicado | Success |
| Notificaciones duplicadas | 0 |
| API Gateway desde Manager | HTTP 200 |
| API Gateway desde Worker | Acceso bloqueado |
| Pipeline CI | Success |
| Pipeline CD | Success |
| Servicios operativos | 10/10 |

Durante una prueba del microservicio de usuarios se comprobó que la restricción de MySQL impide registrar correos duplicados.

Actualmente esa situación devuelve HTTP 500. La implementación de una respuesta HTTP 409 queda como mejora futura.

### 11.10. Validación desde cliente externo autorizado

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

## 12. Escalabilidad, disponibilidad y mantenibilidad

### 12.1. Escalabilidad

Docker Swarm permite aumentar y disminuir las réplicas de los microservicios de manera independiente.

Por ejemplo, ms-productos puede aumentar su número de instancias cuando se necesita distribuir una mayor cantidad de consultas al catálogo.

La escalabilidad implementada corresponde a escalado horizontal manual.

### 12.2. Escalabilidad en Azure

El 2 de diciembre de 2026 se realizaron pruebas de escalabilidad y carga sobre ms-productos.

#### Estado inicial

| Característica | Manager | Worker |
|---|---|---|
| Estado | Ready | Ready |
| Disponibilidad | Active | Active |
| Docker Engine | 29.10.1 | 29.10.1 |
| CPU | 2 vCPU | 2 vCPU |
| RAM total | 7,7 GiB | 7,7 GiB |
| RAM disponible | 5,8 GiB | 5,8 GiB |

Inicialmente los diez servicios disponían de una réplica cada uno.

ms-productos se encontraba ejecutándose en el Worker.

#### Escalado ascendente

Desde el Manager se ejecutó:

```bash
docker service scale --detach=true tiendapc_ms-productos=3
```

Verificar servicios:

```bash
docker service ls
```

Verificar distribución:

```bash
docker service ps tiendapc_ms-productos --filter desired-state=running
```

Resultado comprobado:

| Réplica | Nodo | Estado |
|---|---|---|
| ms-productos.1 | vm-tiendapc-worker | Running |
| ms-productos.2 | vm-tiendapc-manager | Running |
| ms-productos.3 | vm-tiendapc-worker | Running |

El servicio alcanzó correctamente el estado 3/3.

Docker Swarm distribuyó automáticamente las réplicas entre los dos nodos.

```mermaid
flowchart TD
    G[API Gateway NGINX] --> S[Servicio ms-productos]

    S --> P1
    S --> P2
    S --> P3

    subgraph M[VM Manager]
        P2[ms-productos.2]
        DB[(MySQL)]
    end

    subgraph W[VM Worker]
        P1[ms-productos.1]
        P3[ms-productos.3]
    end

    P1 --> DB
    P2 --> DB
    P3 --> DB
```

#### Verificación del Gateway

```bash
curl -i http://127.0.0.1:8080/api/productos
```

Resultado:

```text
HTTP 200
```

La consulta recuperó correctamente el producto RTX 3060.

No fue necesario modificar la configuración de NGINX.

#### Pruebas de carga

| Parámetro | Valor |
|---|---|
| Método | GET |
| Endpoint | /api/productos |
| Solicitudes por escenario | 100 |
| Concurrencia máxima | 10 |
| Tiempo máximo por solicitud | 15 segundos |
| Origen | VM Manager |
| Acceso | API Gateway |
| Escenarios | Una y tres réplicas |

Script utilizado:

```bash
#!/bin/bash

set -euo pipefail

echo "=== PRUEBA DE CARGA TIENDAPC ==="
echo "Solicitudes: 100"
echo "Concurrencia: 10"
echo "Endpoint: /api/productos"

RESULTADOS=$(mktemp)
trap 'rm -f "$RESULTADOS"' EXIT

INICIO=$(date +%s%N)

seq 1 100 | xargs -P 10 -I '{}' curl -s \
    --max-time 15 \
    -o /dev/null \
    -w "%{http_code} %{time_total}\n" \
    http://127.0.0.1:8080/api/productos \
    > "$RESULTADOS"

FIN=$(date +%s%N)

echo "=== CODIGOS HTTP ==="

awk '{print $1}' "$RESULTADOS" | sort | uniq -c

echo "=== ESTADISTICAS ==="

awk '
{
    total += $2
    if (NR == 1 || $2 < minimo) minimo = $2
    if ($2 > maximo) maximo = $2
    if ($1 == 200) exitosas++
}
END {
    printf "Solicitudes totales: %d\n", NR
    printf "Solicitudes exitosas: %d\n", exitosas
    printf "Solicitudes fallidas: %d\n", NR-exitosas
    printf "Tasa de exito: %.2f%%\n", exitosas*100/NR
    printf "Tiempo promedio: %.2f ms\n", total/NR*1000
    printf "Tiempo minimo: %.2f ms\n", minimo*1000
    printf "Tiempo maximo: %.2f ms\n", maximo*1000
}' "$RESULTADOS"

awk -v inicio="$INICIO" -v fin="$FIN" \
    'BEGIN {printf "Duracion total: %.2f segundos\n", (fin-inicio)/1000000000}'
```

La prueba se realizó mediante consultas GET para evitar modificaciones de los datos.

El script corresponde al utilizado en las pruebas exitosas. Ante errores de transporte, su configuración puede interrumpir la ejecución antes de producir las estadísticas completas.

#### Resultados con tres réplicas

```text
Solicitudes totales: 100
Solicitudes exitosas: 100
Solicitudes fallidas: 0
Tasa de exito: 100.00%
Tiempo promedio: 89.04 ms
Tiempo minimo: 9.19 ms
Tiempo maximo: 690.93 ms
Duracion total: 1.27 segundos
```

#### Consumo de recursos

Se verificaron los recursos mediante:

```bash
hostname
free -h
uptime
docker stats --no-stream
```

| Indicador | Manager | Worker |
|---|---:|---:|
| RAM total | 7,7 GiB | 7,7 GiB |
| RAM utilizada antes | 1,9 GiB | 1,9 GiB |
| RAM utilizada después | 2,2 GiB | 2,2 GiB |
| RAM disponible después | 5,5 GiB | 5,6 GiB |
| Carga promedio de 1 minuto | 0,05 | 0,12 |
| Réplicas de productos | 1 | 2 |

Consumo individual:

| Réplica | Nodo | Memoria | CPU |
|---|---|---:|---:|
| ms-productos.1 | Worker | 261,7 MiB | 0,07% |
| ms-productos.2 | Manager | 252,6 MiB | 0,08% |
| ms-productos.3 | Worker | 259,2 MiB | 0,10% |
| Total memoria | | 773,5 MiB | |

No se observó saturación en las mediciones posteriores a las pruebas.

Estos valores no representan necesariamente el consumo máximo durante la ejecución de las solicitudes.

#### Escalado descendente

Se restauró la configuración original:

```bash
docker service scale --detach=true tiendapc_ms-productos=1
```

Verificar:

```bash
docker service ls
```

```bash
docker service ps tiendapc_ms-productos --filter desired-state=running
```

El servicio regresó correctamente al estado 1/1.

La réplica restante continuó ejecutándose en Worker.

El endpoint volvió a responder con HTTP 200.

#### Resultados con una réplica

Se ejecutó nuevamente la misma prueba:

```text
Solicitudes totales: 100
Solicitudes exitosas: 100
Solicitudes fallidas: 0
Tasa de exito: 100.00%
Tiempo promedio: 25.63 ms
Tiempo minimo: 10.49 ms
Tiempo maximo: 50.02 ms
Duracion total: 0.55 segundos
```

#### Comparación de rendimiento

| Indicador | Una réplica | Tres réplicas |
|---|---:|---:|
| Solicitudes | 100 | 100 |
| Concurrencia máxima | 10 | 10 |
| Solicitudes exitosas | 100 | 100 |
| Solicitudes fallidas | 0 | 0 |
| Tasa de éxito | 100% | 100% |
| Tiempo promedio | 25,63 ms | 89,04 ms |
| Tiempo mínimo | 10,49 ms | 9,19 ms |
| Tiempo máximo | 50,02 ms | 690,93 ms |
| Duración total | 0,55 s | 1,27 s |
| Solicitudes por segundo aproximadas | 181,82 | 78,74 |

#### Análisis de resultados

Las dos configuraciones procesaron correctamente todas las solicitudes.

En esta prueba, la configuración de una réplica presentó un menor tiempo promedio de respuesta.

Entre los factores que podrían influir se encuentran:

- Volumen reducido de solicitudes.
- Calentamiento de las nuevas instancias.
- Utilización de caché.
- Comunicación entre nodos.
- Uso de una instancia MySQL compartida.
- Distribución de conexiones.

No se realizaron suficientes mediciones para determinar la causa exacta de las diferencias.

Tampoco se alcanzaron condiciones de saturación que permitan establecer la capacidad máxima del sistema.

La escalabilidad horizontal permite distribuir las tareas y aumentar la capacidad potencial de procesamiento, pero no garantiza menores tiempos de respuesta bajo cualquier condición.

#### Resultado final

| Verificación | Resultado |
|---|---|
| Escalado de 1 a 3 réplicas | Exitoso |
| Distribución entre nodos | Exitosa |
| Tres réplicas operativas | Correcto |
| API Gateway después del escalado | HTTP 200 |
| Prueba con tres réplicas | 100% de éxito |
| Escalado de 3 a 1 réplica | Exitoso |
| API Gateway después del escalado descendente | HTTP 200 |
| Prueba con una réplica | 100% de éxito |
| Solicitudes totales | 200 |
| Solicitudes fallidas | 0 |
| Servicios operativos al finalizar | 10/10 |
| Configuración original restaurada | Correctamente |

Las pruebas aportan evidencia para los indicadores IE8 e IE15 de la Evaluación Parcial 3.

El escalado corresponde a un procedimiento manual. No se implementó un autoscaler basado en métricas.

Las pruebas verificaron el funcionamiento después de cada modificación, pero no midieron continuamente las solicitudes durante la transición.

### 12.3. Disponibilidad

Docker Swarm permite:

- Distribuir contenedores entre nodos.
- Reiniciar tareas ante determinados errores.
- Administrar servicios de manera centralizada.
- Ajustar la cantidad de réplicas.
- Mantener nombres internos estables.

La persistencia de MySQL permite conservar los datos ante reinicios de contenedores.

El clúster dispone de un Manager y un Worker.

Un único Manager no proporciona alta disponibilidad del plano de control.

MySQL y el API Gateway también utilizan una única réplica.

Por lo tanto, la arquitectura demuestra distribución y escalabilidad, pero no corresponde a una solución completamente tolerante a fallos.

### 12.4. Mantenibilidad

La mantenibilidad se facilita mediante:

- Separación del código por microservicio.
- Dockerfiles independientes.
- Configuración centralizada.
- Pruebas automatizadas.
- Automatización mediante GitHub Actions.
- Control de versiones con Git.
- Etiquetado de imágenes mediante SHA.
- Documentación individual.
- Monitorización con Application Insights.

### 12.5. Justificación de decisiones técnicas

Microsoft Azure permite integrar infraestructura, almacenamiento, registro de contenedores y servicios serverless.

Docker Swarm permite administrar microservicios distribuidos utilizando herramientas Docker.

NGINX centraliza las solicitudes y reduce la exposición directa de los microservicios.

Azure Queue Storage permite desacoplar el productor y consumidor de eventos.

Azure Functions permite procesar eventos sin administrar un servidor dedicado para dicha función.

La idempotencia evita registros duplicados cuando un evento es entregado nuevamente.

GitHub Actions permite automatizar la integración y el despliegue, facilitando la trazabilidad de las versiones.

## 13. Estado del proyecto y entrega

### 13.1. Funcionalidades implementadas

- [x] Ocho microservicios Java.
- [x] Dockerfiles multi-stage.
- [x] Docker Compose.
- [x] Docker Swarm local.
- [x] Infraestructura Microsoft Azure.
- [x] Clúster Manager y Worker.
- [x] Azure Container Registry.
- [x] Pipeline CI.
- [x] Pipeline CD.
- [x] Infraestructura como código para Storage y Queue.
- [x] Docker Secrets.
- [x] API Gateway NGINX.
- [x] Azure Queue Storage.
- [x] Azure Functions.
- [x] Procesamiento asíncrono de pedidos.
- [x] Generación automática de notificaciones.
- [x] Prevención de notificaciones duplicadas.
- [x] Monitorización mediante Application Insights.
- [x] Restricciones mediante NSG.
- [x] Pruebas de integración.
- [x] Escalabilidad horizontal en Azure.
- [x] Escalado de una a tres réplicas.
- [x] Escalado de tres a una réplica.
- [x] Pruebas de carga con una y tres réplicas.
- [x] 200 solicitudes exitosas sin errores.
- [x] Restauración de los diez servicios.
- [x] Validación desde cliente externo autorizado.
- [ ] Grabación del
