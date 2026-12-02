
# TiendaPC – Microservicios EP3

Proyecto académico de la asignatura JVY0101 – Java: Diseño y Construcción de Soluciones Nativas en Nube.

TiendaPC representa una tienda de componentes de computadores mediante ocho microservicios independientes. En la Evaluación Parcial 3 se incorporaron contenedores Docker, orquestación con Docker Swarm, automatización CI/CD, infraestructura como código y procesamiento asíncrono de pedidos mediante Azure Queue Storage y Azure Functions.

## 1. Tecnologías utilizadas

| Componente | Tecnología |
|---|---|
| Backend | Java 21, Spring Boot 4.0.8 |
| Persistencia | MySQL 8.4, Spring Data JPA |
| Compilación | Maven |
| Pruebas | JUnit, Mockito y H2 |
| Contenedores | Docker y Docker Compose |
| Orquestación | Docker Swarm |
| Plataforma cloud | Microsoft Azure |
| Registro de imágenes | Azure Container Registry |
| Integración continua | GitHub Actions |
| Despliegue continuo | GitHub Actions |
| Infraestructura como código | Azure Bicep |
| API Gateway | NGINX |
| Mensajería asíncrona | Azure Queue Storage |
| Serverless | Azure Functions con Java 21 |
| Seguridad | Microsoft Entra ID, OIDC, RBAC, Docker Secrets, VNet y NSG |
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
│   └── nginx.conf
├── function-pedidos/
│   ├── src/
│   ├── host.json
│   └── pom.xml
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

Cada microservicio cuenta con su propio código fuente, configuración, Dockerfile y documentación individual.

## 3. Microservicios del sistema

| Microservicio | Puerto | Base de datos | Endpoint principal |
|---|---:|---|---|
| [Usuarios](ms-usuarios/) | 8081 | tienda_usuarios_db | /api/usuarios |
| [Productos](ms-productos/) | 8082 | tienda_productos_db | /api/productos |
| [Inventario](ms-inventario/) | 8083 | tienda_inventario_db | /api/inventarios |
| [Carrito](ms-carrito/) | 8084 | tienda_carrito_db | /api/carritos |
| [Pedidos](ms-pedidos/) | 8085 | tienda_pedidos_db | /api/pedidos |
| [Pagos](ms-pagos/) | 8086 | tienda_pagos_db | /api/pagos |
| [Envíos](ms-envios/) | 8087 | tienda_envios_db | /api/envios |
| [Notificaciones](ms-notificaciones/) | 8088 | tienda_notificaciones_db | /api/notificaciones |

### Responsabilidades

- **ms-usuarios:** administración de usuarios y sus datos personales.
- **ms-productos:** administración del catálogo de componentes de computadores.
- **ms-inventario:** gestión de existencias de productos.
- **ms-carrito:** administración de productos agregados al carrito de compras.
- **ms-pedidos:** creación y administración de pedidos, incluyendo la publicación de eventos.
- **ms-pagos:** registro y administración de pagos.
- **ms-envios:** administración de información y estados de envío.
- **ms-notificaciones:** registro de notificaciones y prevención de duplicados asociados a pedidos.

Los microservicios utilizan bases de datos lógicas independientes dentro de una instancia MySQL compartida.

En Azure, los puertos individuales de los microservicios no se encuentran publicados directamente. Las solicitudes autorizadas se realizan mediante el API Gateway.

## 4. Arquitectura del sistema

```mermaid
flowchart TD
    GH[GitHub Actions CI/CD] --> ACR[Azure Container Registry]
    ACR --> SW
    CLI[Cliente autorizado / VM Manager] --> GW

    subgraph SW[Docker Swarm en Azure]
        GW[API Gateway NGINX]

        GW --> U[ms-usuarios]
        GW --> PR[ms-productos]
        GW --> I[ms-inventario]
        GW --> C[ms-carrito]
        GW --> P[ms-pedidos]
        GW --> PA[ms-pagos]
        GW --> E[ms-envios]
        GW --> N[ms-notificaciones]

        U --> DB[(MySQL 8.4)]
        PR --> DB
        I --> DB
        C --> DB
        P --> DB
        PA --> DB
        E --> DB
        N --> DB
    end

    P -->|PEDIDO_CREADO| Q[Azure Queue Storage]
    Q -->|QueueTrigger| F[Azure Functions]
    F -->|Red privada| GW
    F --> AI[Application Insights]
```

### 4.1. Flujo de procesamiento de pedidos

1. Un cliente autorizado realiza una solicitud al endpoint `/api/pedidos`.
2. El microservicio de pedidos registra la información en MySQL.
3. Cuando la integración cloud está habilitada, se genera el evento `PEDIDO_CREADO`.
4. El evento se publica en la cola `pedidos-creados` de Azure Queue Storage.
5. Azure Functions consume automáticamente el mensaje mediante un Queue Trigger.
6. La función valida los datos del pedido.
7. Azure Functions consulta el correo electrónico del usuario mediante el API Gateway.
8. La función solicita la creación de una notificación a `ms-notificaciones`.
9. El microservicio registra la notificación en MySQL.
10. Application Insights registra el resultado de la ejecución.

El sistema incorpora idempotencia mediante el identificador del pedido para evitar la creación de notificaciones duplicadas.

Las notificaciones se almacenan en la base de datos. El envío real de correos electrónicos no forma parte del alcance actual del proyecto.

Tampoco se implementa una ejecución automática de pagos, envíos o descuentos de inventario como consecuencia de la creación de un pedido.

## 5. Ejecución local con Docker

### 5.1. Requisitos

Para ejecutar el proyecto en un entorno local se requiere:

- Java 21.
- Maven.
- Docker Desktop con motor Linux.
- Git.
- PowerShell.
- Puertos 8081 al 8088 disponibles.

### 5.2. Clonar el repositorio

```powershell
git clone https://github.com/JuanLecarosDuarte21/TiendaPC-Microservicios-EP3.git

cd TiendaPC-Microservicios-EP3
```

Los comandos de esta documentación se ejecutan desde la raíz del repositorio, salvo que se indique lo contrario.

### 5.3. Construcción de imágenes Docker

Cada microservicio dispone de su propio Dockerfile.

Los Dockerfile utilizan una construcción de múltiples etapas, separando el entorno de compilación Maven del entorno de ejecución Java.

Esto permite reducir los componentes innecesarios dentro de las imágenes finales.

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

Verificar las imágenes generadas:

```powershell
docker images
```

El Dockerfile de notificaciones utiliza un usuario no privilegiado llamado `spring` para ejecutar la aplicación.

Las pruebas automatizadas se ejecutan en el pipeline CI antes de la construcción de las imágenes destinadas al despliegue.

### 5.4. Configuración de variables de entorno

Configurar las siguientes variables en la sesión de PowerShell:

```powershell
$env:MYSQL_ROOT_PASSWORD = Read-Host "Contraseña root de MySQL" -MaskInput

$env:DB_PASSWORD = Read-Host "Contraseña del usuario tiendapc" -MaskInput
```

La opción `-MaskInput` requiere PowerShell 7. En versiones anteriores debe utilizarse un mecanismo seguro equivalente.

Las contraseñas deben coincidir con las credenciales existentes si se reutiliza un volumen MySQL.

No se deben publicar contraseñas reales en el repositorio.

### 5.5. Crear el volumen persistente de MySQL

```powershell
docker volume create mysql-carrito-ep3-data
```

El volumen permite conservar la información de MySQL después de detener o eliminar los contenedores.

Iniciar MySQL:

```powershell
docker compose up -d mysql
```

Verificar su estado:

```powershell
docker compose ps
```

Cuando MySQL esté disponible, ingresar a su consola:

```powershell
docker compose exec mysql mysql -u root -p
```

### 5.6. Creación de las bases de datos

Para una instalación nueva, ejecutar las siguientes instrucciones SQL:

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

Reemplazar `CONTRASENA_APP` por la contraseña configurada de manera privada en la variable `DB_PASSWORD`.

Si el usuario ya existe, comprobar que su contraseña coincide con la configuración, ya que `CREATE USER IF NOT EXISTS` no modifica una contraseña anterior.

Asignar permisos sobre las bases correspondientes:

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

### 5.7. Ejecución mediante Docker Compose

El archivo `docker-compose.yml` permite levantar los ocho microservicios y MySQL mediante una configuración centralizada.

```powershell
docker compose up -d
```

Verificar los contenedores:

```powershell
docker compose ps
```

Consultar los registros de un microservicio:

```powershell
docker compose logs --tail 50 ms-productos
```

La configuración utiliza:

- Red Docker de tipo bridge.
- Volumen persistente para MySQL.
- Variables de entorno para las credenciales.
- Comprobaciones de salud de MySQL.
- Puertos de los microservicios publicados en localhost.
- Dependencia del inicio saludable de MySQL.

La publicación de eventos en Azure Queue Storage permanece deshabilitada por defecto en el entorno local.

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

También se pueden comprobar mediante PowerShell:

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

El resultado esperado es HTTP 200 en cada endpoint cuando los servicios se encuentren disponibles.

### 5.9. Detener el entorno local

```powershell
docker compose down
```

El volumen externo de MySQL se conserva.

No se debe eliminar el volumen si se desea mantener la información registrada.

Docker Compose y el Stack local no deben ejecutarse simultáneamente utilizando los mismos puertos y el mismo volumen MySQL.

## 6. Docker Swarm local

Docker Swarm permite administrar servicios distribuidos y ajustar el número de réplicas de los microservicios.

El archivo `docker-stack.yml` contiene la definición de los servicios para el entorno local.

### 6.1. Inicialización de Docker Swarm

Verificar el estado actual:

```powershell
docker info --format '{{.Swarm.LocalNodeState}}'
```

Si el estado es `inactive`, inicializar Swarm:

```powershell
docker swarm init
```

Consultar los nodos:

```powershell
docker node ls
```

### 6.2. Desplegar el Stack

Con las imágenes construidas, las variables de entorno configuradas y el volumen disponible:

```powershell
docker stack deploy -c docker-stack.yml tiendapc
```

Verificar los servicios:

```powershell
docker stack services tiendapc
```

El Stack utiliza una red overlay denominada `tiendapc-overlay`.

MySQL se encuentra restringido al nodo con hostname `docker-desktop` en la configuración local. Si se utiliza otro entorno, debe ajustarse esa restricción.

En un clúster multinodo, las imágenes deben estar disponibles para todos los nodos que ejecuten las tareas.

### 6.3. Escalabilidad de microservicios

Aumentar las réplicas de `ms-productos`:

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

Después de verificar que las tres réplicas están disponibles, restaurar la configuración inicial:

```powershell
docker service scale tiendapc_ms-productos=1
```

Esta configuración permite realizar escalado horizontal manual de los microservicios.

No se encuentra implementado un autoscaler que modifique automáticamente las réplicas según el consumo de recursos.

### 6.4. Detener el Stack local

Cuando ya no sea necesario utilizar el entorno Swarm local:

```powershell
docker stack rm tiendapc
```

Este comando debe ejecutarse únicamente sobre el entorno local cuando corresponda, no sobre el clúster Azure operativo.

## 7. Infraestructura en Microsoft Azure

El entorno cloud utiliza los siguientes recursos:

| Recurso | Nombre |
|---|---|
| Grupo de recursos | rg-tiendapc-ep3 |
| Región | North Central US |
| Máquina virtual Manager | vm-tiendapc-manager |
| Máquina virtual Worker | vm-tiendapc-worker |
| Azure Container Registry | acrtiendapcep3 |
| Red virtual | vnet-tiendapc-ep3 |
| Subred de Azure Functions | subnet-functions |
| Azure Storage Account | stpcshl27mrqr3bcw |
| Azure Queue | pedidos-creados |
| Azure Function App | func-tiendapc-pedidos-ep3 |
| Application Insights | func-tiendapc-pedidos-ep3 |

### 7.1. Infraestructura como código

La plantilla de infraestructura se encuentra en:

[infra/main.bicep](infra/main.bicep)

La plantilla Bicep permite automatizar la creación de:

- Cuenta de Azure Storage.
- Servicio Queue Storage.
- Cola `pedidos-creados`.
- Configuraciones de seguridad de almacenamiento.
- Metadatos asociados al proyecto.

Entre las configuraciones de seguridad se incluye:

- HTTPS obligatorio.
- TLS 1.2 como versión mínima.
- Deshabilitación del acceso público a blobs.
- Deshabilitación de la autenticación mediante claves compartidas.

El acceso de red al servicio de almacenamiento se encuentra habilitado, pero las operaciones sobre los mensajes requieren autenticación y permisos RBAC.

La automatización se ejecuta mediante:

[.github/workflows/infra.yml](.github/workflows/infra.yml)

El pipeline compila la plantilla Bicep, despliega los recursos y verifica el resultado del aprovisionamiento.

Ejemplo de validación previa:

```powershell
az deployment group what-if `
    -g rg-tiendapc-ep3 `
    --template-file infra/main.bicep
```

Ejemplo de aprovisionamiento:

```powershell
az deployment group create `
    -g rg-tiendapc-ep3 `
    -n tiendapc-infra `
    --template-file infra/main.bicep `
    --mode Incremental
```

Estos comandos requieren un grupo de recursos existente y los permisos correspondientes.

La plantilla actual automatiza Storage Account y Queue Storage. Las máquinas virtuales, ACR, red virtual, identidades, Function App, Gateway y MySQL requieren configuraciones adicionales que fueron realizadas durante el desarrollo de la evaluación.

### 7.2. Configuración del clúster Docker Swarm

El clúster está compuesto por dos máquinas virtuales Linux.

| Nodo | Rol | IP privada |
|---|---|---|
| vm-tiendapc-manager | Manager | 10.0.1.4 |
| vm-tiendapc-worker | Worker | 10.0.1.5 |

El Manager se encarga de administrar y coordinar los servicios del clúster.

El Worker permite distribuir la ejecución de los contenedores.

Para crear un nuevo clúster, ejecutar en la consola Linux del Manager:

```bash
sudo docker swarm init --advertise-addr 10.0.1.4
```

Obtener el comando de incorporación del Worker:

```bash
sudo docker swarm join-token worker
```

Desde la máquina Worker, ejecutar el comando generado:

```bash
sudo docker swarm join --token TOKEN_WORKER 10.0.1.4:2377
```

El token debe mantenerse privado y no debe incluirse en GitHub.

Verificar los nodos desde el Manager:

```bash
sudo docker node ls
```

Resultado esperado:

- Manager en estado Ready, Active y Leader.
- Worker en estado Ready y Active.

Las comunicaciones internas de Docker Swarm requieren los puertos TCP 2377, TCP/UDP 7946 y UDP 4789, restringidos a los nodos autorizados.

Estos puertos no deben exponerse directamente a Internet.

El clúster existente ya está configurado, por lo que no es necesario volver a inicializarlo.

### 7.3. Red overlay en Azure

Los servicios se comunican mediante una red overlay externa denominada:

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

Esta red permite la comunicación interna entre contenedores ejecutados en diferentes nodos del clúster.

### 7.4. MySQL en Azure

MySQL 8.4 se ejecuta como un servicio independiente de Docker Swarm.

El servicio utiliza:

- Nombre interno `mysql`.
- Red overlay `tiendapc-cloud`.
- Volumen persistente.
- Bases de datos independientes para cada microservicio.
- Usuario de aplicación `tiendapc`.

El servicio MySQL debe permanecer asociado al nodo que conserva su volumen de datos.

El puerto 3306 no se encuentra publicado directamente hacia Internet.

### 7.5. Docker Secrets

Para proteger las credenciales de la base de datos se utiliza un Docker Secret denominado:

```text
mysql_app_password
```

En un entorno nuevo, el secreto puede crearse desde un archivo temporal protegido:

```bash
sudo docker secret create \
    mysql_app_password \
    /ruta/protegida/password
```

El archivo que contiene la contraseña debe mantenerse fuera del repositorio.

Los microservicios reciben el secreto mediante:

```yaml
SPRING_CONFIG_IMPORT: "configtree:/run/secrets/"
```

El secreto se monta como:

```text
spring.datasource.password
```

De esta manera, la contraseña de MySQL no necesita estar escrita directamente en el archivo Docker Stack.

### 7.6. Azure Container Registry

Las imágenes Docker se almacenan en:

```text
acrtiendapcep3.azurecr.io
```

Cada imagen publicada por el pipeline CD utiliza como etiqueta el SHA del commit de GitHub.

Ejemplo:

```text
acrtiendapcep3.azurecr.io/ms-notificaciones:268ad36e2b7a1a11ba49dad96851c06ac5e9ee95
```

Esto facilita la identificación de la versión del código desplegada.

El acceso al registro requiere autenticación y permisos correspondientes.

### 7.7. Despliegue en Azure Swarm

La configuración del despliegue cloud se encuentra en:

[docker-stack-azure.yml](docker-stack-azure.yml)

Este archivo utiliza:

- Imágenes alojadas en Azure Container Registry.
- Docker Secrets.
- Red overlay externa.
- Variables de entorno.
- Políticas de reinicio.
- Una réplica inicial por microservicio.

El despliegue se realiza mediante el pipeline CD.

Para un despliegue manual en un entorno previamente configurado, con acceso al registro e imágenes etiquetadas correctamente:

```bash
sudo docker stack deploy \
    --with-registry-auth \
    -c docker-stack-azure.yml \
    tiendapc
```

Verificar los servicios:

```bash
sudo docker service ls
```

También se puede consultar el entorno desde PowerShell mediante Azure CLI:

```powershell
az vm run-command invoke `
    -g rg-tiendapc-ep3 `
    -n vm-tiendapc-manager `
    --command-id RunShellScript `
    --scripts "docker service ls" `
    --query "value[].message" `
    -o tsv
```

El entorno operativo cuenta con diez servicios:

- Ocho microservicios.
- MySQL.
- API Gateway NGINX.

MySQL y NGINX se administran de forma separada al Stack cloud de los ocho microservicios.

## 8. API Gateway NGINX

El API Gateway centraliza las solicitudes hacia los ocho microservicios.

El archivo de configuración se encuentra en:

[api-gateway/nginx.conf](api-gateway/nginx.conf)

NGINX se ejecuta como servicio Docker Swarm mediante la imagen:

```text
nginx:stable-alpine
```

El Gateway utiliza el puerto 80 dentro del contenedor y el puerto 8080 del Manager.

### 8.1. Rutas configuradas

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

El Gateway también dispone del endpoint:

```text
/health
```

Respuesta esperada:

```json
{
    "status": "UP",
    "service": "api-gateway"
}
```

Las rutas desconocidas devuelven HTTP 404.

### 8.2. Creación del servicio NGINX

Para recrear el Gateway en un nuevo entorno, primero se requiere que los microservicios estén desplegados y que el archivo `nginx.conf` esté disponible en el Manager.

Crear la configuración Docker:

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

Estos comandos son instrucciones de recreación y no deben ejecutarse nuevamente si el servicio ya se encuentra disponible.

### 8.3. Seguridad del API Gateway

Se implementaron restricciones de acceso mediante Network Security Groups de Azure.

La configuración permite que Azure Functions se comunique con el Gateway utilizando la red privada.

Características:

- Los microservicios no publican directamente sus puertos en Azure.
- El acceso SSH se encuentra restringido al origen administrativo autorizado.
- Azure Functions utiliza la subred `subnet-functions`.
- La subred de Functions tiene el rango `10.0.2.0/26`.
- El Gateway utiliza la dirección privada `10.0.1.4:8080`.
- El acceso entrante al puerto 8080 desde otros orígenes queda restringido.

La protección actual se realiza mediante aislamiento de red y reglas NSG.

No se implementó autenticación JWT de clientes ni terminación HTTPS en NGINX.

El Gateway no se encuentra expuesto como una API pública de Internet.

### 8.4. Verificación del Gateway desde Manager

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

```text
HTTP/1.1 200 OK
```

```json
{
    "status": "UP",
    "service": "api-gateway"
}
```

### 8.5. Verificación de acceso restringido desde Worker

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
curl: (28) Failed to connect to 10.0.1.4 port 8080
Timeout was reached
```

Este resultado demuestra que el acceso desde el Worker fue bloqueado.

Azure Functions, por su parte, logró comunicarse exitosamente con el Gateway mediante la red privada.

Los comandos de Azure VM Run Command requieren autorización sobre las máquinas virtuales y ejecutan las solicitudes desde ellas, no desde un cliente externo público.

## 9. Integración y despliegue continuo CI/CD

La automatización del proyecto se implementó utilizando GitHub Actions.

### 9.1. Pipeline CI

Archivo:

[.github/workflows/ci.yml](.github/workflows/ci.yml)

El pipeline se ejecuta cuando se realiza:

- Push a la rama `main`.
- Pull request hacia `main`.
- Ejecución manual.

El pipeline utiliza una matriz de ocho microservicios.

Sus etapas son:

1. Descargar el código fuente.
2. Configurar Java 21.
3. Preparar MySQL 8.4 para pruebas.
4. Compilar los microservicios.
5. Ejecutar pruebas automatizadas.
6. Construir imágenes Docker.

El comando de compilación y pruebas utilizado es:

```bash
mvn -B clean verify -DfailIfNoTests=true
```

Las pruebas de arranque del microservicio de notificaciones utilizan H2 en memoria, permitiendo ejecutarse sin depender de una base de datos MySQL local.

### 9.2. Pipeline CD

Archivo:

[.github/workflows/cd.yml](.github/workflows/cd.yml)

El pipeline CD se ejecuta automáticamente después de que el pipeline CI finaliza exitosamente para un push a `main` del propio repositorio.

Sus etapas son:

1. Descargar el código validado.
2. Construir las imágenes Docker.
3. Autenticarse en Azure mediante OIDC.
4. Iniciar sesión en Azure Container Registry.
5. Publicar las ocho imágenes.
6. Actualizar las etiquetas del Docker Stack.
7. Desplegar los microservicios en Azure Swarm.
8. Verificar las versiones desplegadas.
9. Verificar los endpoints de los ocho microservicios.

El pipeline comprueba que el commit que se va a desplegar sea el más reciente de la rama principal.

Esto permite evitar despliegues de versiones desactualizadas.

### 9.3. Autenticación segura mediante OIDC

GitHub Actions utiliza autenticación federada mediante OpenID Connect.

Los identificadores de Azure se configuran como secretos del repositorio:

```text
AZURE_CLIENT_ID
AZURE_TENANT_ID
AZURE_SUBSCRIPTION_ID
```

Los valores correspondientes no se encuentran publicados en el código fuente.

La identidad federada requiere los permisos necesarios para publicar imágenes, desplegar recursos y ejecutar las operaciones autorizadas sobre las máquinas virtuales.

### 9.4. Resultados de CI/CD

Ejecuciones correspondientes al commit `268ad36`, realizadas el 2 de diciembre de 2026:

| Pipeline | Resultado | Duración |
|---|---|---|
| CI | Success | 6 minutos y 11 segundos |
| CD | Success | 3 minutos y 54 segundos |

Evidencias:

- [Ejecución CI #6](https://github.com/JuanLecarosDuarte21/TiendaPC-Microservicios-EP3/actions/runs/46906920509)
- [Ejecución CD #5](https://github.com/JuanLecarosDuarte21/TiendaPC-Microservicios-EP3/actions/runs/46908157546)

Los ocho microservicios fueron compilados, probados, publicados y desplegados correctamente.

Después del despliegue se comprobaron los diez servicios del entorno con una réplica operativa cada uno.

El pipeline CD no utiliza la opción `--prune`, por lo que no elimina los servicios que se administran separadamente del Stack.

La Function App y el API Gateway fueron desplegados de forma independiente. El pipeline CI/CD actual no incluye la compilación y publicación automática de Azure Functions.

## 10. Azure Queue Storage y Azure Functions

### 10.1. Azure Queue Storage

Se implementó una cola de mensajes denominada:

```text
pedidos-creados
```

La cola permite separar la creación de pedidos del procesamiento de notificaciones.

El productor de mensajes es `ms-pedidos`.

El consumidor de mensajes es Azure Functions.

El evento utilizado por el sistema es:

```text
PEDIDO_CREADO
```

Ejemplo de mensaje:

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

El mensaje se publica utilizando codificación Base64.

La comunicación asíncrona permite desacoplar la creación del pedido del procesamiento de su notificación.

### 10.2. Configuración del productor

El microservicio de pedidos utiliza las siguientes variables en Azure:

```text
AZURE_QUEUE_ENABLED=true
AZURE_QUEUE_ENDPOINT
AZURE_QUEUE_NAME=pedidos-creados
AZURE_CLIENT_ID
```

La identidad administrada utilizada por el productor requiere permisos para enviar mensajes a la cola.

El rol utilizado para esta operación es:

```text
Storage Queue Data Message Sender
```

El acceso se realiza mediante Microsoft Entra ID y RBAC, evitando el uso de claves compartidas de almacenamiento.

### 10.3. Azure Functions

La función serverless desarrollada se encuentra en:

[function-pedidos/](function-pedidos/)

Nombre de la función:

```text
ProcesarPedidoCreado
```

Tecnologías:

- Java 21.
- Azure Functions.
- Maven.
- Jackson.
- JUnit.
- Mockito.

La función utiliza la anotación `@QueueTrigger` para consumir automáticamente mensajes de Azure Queue Storage.

Configuración del trigger:

```java
@QueueTrigger(
    name = "mensaje",
    queueName = "pedidos-creados",
    connection = "PedidosStorage"
)
```

La función realiza las siguientes operaciones:

1. Recibe el mensaje de la cola.
2. Interpreta el contenido JSON.
3. Valida el tipo de evento.
4. Verifica los identificadores del pedido y usuario.
5. Valida el total del pedido.
6. Consulta el microservicio de usuarios mediante NGINX.
7. Obtiene el correo electrónico del usuario.
8. Construye la notificación.
9. Solicita su registro a `ms-notificaciones`.
10. Registra el resultado en Application Insights.

Si se produce un error durante el procesamiento, la función lanza una excepción para permitir que Azure Functions realice los reintentos correspondientes.

### 10.4. Configuración de procesamiento

El archivo:

[function-pedidos/host.json](function-pedidos/host.json)

Configura los siguientes parámetros:

| Parámetro | Valor |
|---|---|
| Tamaño de lote | 1 |
| Máximo intervalo de consulta | 10 segundos |
| Visibilidad de reintento | 30 segundos |
| Máximo número de intentos | 5 |
| Codificación | Base64 |

Si un mensaje supera el máximo de intentos de procesamiento, puede ser enviado a:

```text
pedidos-creados-poison
```

La utilización de una cola no garantiza que los mensajes se entreguen una única vez. Por este motivo se incorporó idempotencia en el microservicio de notificaciones.

### 10.5. Compilación y pruebas de Azure Functions

Desde la raíz del proyecto:

```powershell
mvn -f function-pedidos/pom.xml clean test
```

Compilar la función:

```powershell
mvn -f function-pedidos/pom.xml clean package
```

El paquete generado se encuentra en:

```text
function-pedidos/target/azure-functions/func-tiendapc-pedidos-ep3
```

### 10.6. Configuración de la Function App

La aplicación utiliza:

- Sistema operativo Linux.
- Runtime Java 21.
- Azure Functions Runtime 4.
- Almacenamiento de host.
- Application Insights.
- Integración con la red virtual.
- Conexión autorizada a Azure Queue Storage.

La variable de entorno utilizada para acceder al Gateway es:

```text
GATEWAY_BASE_URL=http://10.0.1.4:8080
```

La conexión `PedidosStorage` debe configurarse de manera segura y disponer de permisos para consumir y procesar los mensajes de la cola.

Las cadenas de conexión, claves y credenciales no deben incluirse en GitHub.

### 10.7. Empaquetado y despliegue

El despliegue de la función se realizó mediante un archivo ZIP compatible con Linux.

Para generar el archivo desde PowerShell:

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

} finally {

    $archive.Dispose()
}
```

Desplegar el archivo ZIP:

```powershell
az functionapp deployment source config-zip `
    -g rg-tiendapc-ep3 `
    -n func-tiendapc-pedidos-ep3 `
    --src "$zip"
```

Verificar la función:

```powershell
az functionapp function list `
    -g rg-tiendapc-ep3 `
    -n func-tiendapc-pedidos-ep3 `
    --query "[].{Nombre:name,Deshabilitada:isDisabled}" `
    -o table
```

La función debe aparecer habilitada.

No es necesario repetir el despliegue si no se han realizado modificaciones en el código de la función.

### 10.8. Monitorización mediante Application Insights

Application Insights permite consultar los registros de ejecución de Azure Functions.

```powershell
az monitor app-insights query `
    --app func-tiendapc-pedidos-ep3 `
    -g rg-tiendapc-ep3 `
    --analytics-query "requests | where name contains 'ProcesarPedidoCreado' | project timestamp, name, success, resultCode, duration, operation_Id | order by timestamp desc | take 10" `
    --offset 24h `
    -o json
```

Este comando requiere la extensión `application-insights` de Azure CLI.

Los registros permiten comprobar:

- Fecha y hora de ejecución.
- Nombre de la función.
- Resultado del procesamiento.
- Duración.
- Identificador de operación.

Durante las pruebas realizadas, las ejecuciones asociadas a los pedidos y al evento repetido finalizaron correctamente.

## 11. Pruebas de integración e idempotencia

### 11.1. Creación de un pedido

Para realizar la prueba se utiliza un usuario y un producto previamente registrados.

Endpoint:

```text
POST /api/pedidos
```

Ejemplo:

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

En Azure, la solicitud se realiza desde un origen autorizado mediante el API Gateway.

La respuesta esperada es:

```text
HTTP 201 Created
```

El identificador generado por la aplicación debe utilizarse para verificar la notificación correspondiente.

### 11.2. Verificación de Azure Queue Storage

Consultar los mensajes visibles de la cola:

```powershell
az storage message peek `
    --account-name stpcshl27mrqr3bcw `
    --queue-name pedidos-creados `
    --num-messages 32 `
    --auth-mode login `
    -o json
```

Para una prueba controlada, la función puede deshabilitarse temporalmente antes de generar el pedido, siempre que se encuentre en un entorno de pruebas autorizado.

De esta manera es posible observar el mensaje antes de que sea consumido.

Posteriormente debe habilitarse nuevamente la función.

### 11.3. Verificación de la notificación

Endpoint:

```text
GET /api/notificaciones/pedido/{pedidoId}
```

Ejemplo de consulta para el pedido ID 3:

```powershell
az vm run-command invoke `
    -g rg-tiendapc-ep3 `
    -n vm-tiendapc-manager `
    --command-id RunShellScript `
    --scripts "curl -sS -i --max-time 15 http://127.0.0.1:8080/api/notificaciones/pedido/3" `
    --query "value[].message" `
    -o tsv
```

Resultado obtenido:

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

### 11.4. Prevención de notificaciones duplicadas

El microservicio de notificaciones incorpora una restricción de unicidad sobre el campo `pedidoId`.

```java
@Column(name = "pedido_id", unique = true)
private Long pedidoId;
```

Antes de registrar una notificación, el servicio verifica si ya existe otra asociada al mismo pedido.

Si existe, devuelve el registro anterior.

También incorpora manejo de excepciones de integridad de datos para responder ante solicitudes simultáneas que intenten registrar un mismo pedido.

### 11.5. Simulación de evento duplicado

Para comprobar la idempotencia, se reconstruye un evento equivalente al correspondiente al pedido ya procesado.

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

Enviar el evento a Azure Queue Storage:

```powershell
az storage message put `
    --account-name stpcshl27mrqr3bcw `
    --queue-name pedidos-creados `
    --content "$eventoDuplicadoBase64" `
    --auth-mode login `
    -o json
```

Esta operación requiere un usuario autorizado para enviar mensajes a la cola.

Durante las pruebas se asignó temporalmente el rol `Storage Queue Data Message Sender`, limitado a la cola `pedidos-creados`.

El permiso se conservará hasta finalizar la grabación del video demostrativo y se retirará cuando ya no sea necesario.

No deben retirarse los permisos correspondientes a las identidades utilizadas por los microservicios y Azure Functions.

### 11.6. Verificación de mensajes fallidos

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

Una cola sin mensajes visibles no demuestra por sí sola que el procesamiento haya finalizado correctamente.

Por este motivo, las pruebas también verifican las notificaciones almacenadas y las ejecuciones registradas en Application Insights.

### 11.7. Resultados de las pruebas realizadas

| Prueba | Resultado |
|---|---|
| Compilación de microservicios | Correcta |
| Pruebas unitarias de notificaciones | 6 aprobadas |
| Pruebas unitarias de Azure Functions | 5 aprobadas |
| Fallos en pruebas de notificaciones | 0 |
| Creación del usuario de prueba | Correcta |
| Creación del producto de prueba | HTTP 201 |
| Creación del pedido ID 3 | HTTP 201 |
| Publicación del evento | Correcta |
| Consumo del evento | Correcto |
| Generación automática de notificación | Correcta |
| Consulta por pedidoId | HTTP 200 |
| Envío de evento duplicado | Correcto |
| Procesamiento del evento duplicado | Success |
| Notificaciones antes del evento repetido | 2 |
| Notificaciones después del evento repetido | 2 |
| Nuevas notificaciones duplicadas | 0 |
| Mensajes visibles pendientes | 0 |
| Cola de mensajes fallidos | No existente |
| API Gateway desde Manager | HTTP 200 |
| API Gateway desde Worker | Acceso bloqueado |
| Pipeline CI | Success |
| Pipeline CD | Success |
| Servicios operativos en Azure | 10 de 10 |

La notificación ID 1 corresponde a una prueba realizada antes de actualizar el modelo de notificaciones. Se conservó con `pedidoId=null`.

La notificación ID 2 corresponde al pedido ID 3 y conservó su identificador y fecha de creación después de procesar el evento repetido.

Durante una prueba de usuarios se detectó que un correo duplicado es rechazado correctamente por la restricción de MySQL, aunque el controlador devuelve HTTP 500. El manejo de esta situación mediante HTTP 409 queda como una mejora futura.

## 12. Escalabilidad, disponibilidad y mantenibilidad

### 12.1. Escalabilidad

Docker Swarm permite aumentar o disminuir el número de réplicas de los microservicios según las necesidades del sistema.

La utilización de servicios independientes permite escalar componentes específicos sin necesidad de aumentar las réplicas de todos los microservicios.

Por ejemplo, `ms-productos` puede aumentar sus réplicas cuando existe una mayor cantidad de consultas al catálogo.

### 12.2. Escalabilidad en Azure

Ejemplo de prueba desde la consola Linux del Manager:

```bash
sudo docker service scale tiendapc_ms-productos=2
```

Consultar las tareas:

```bash
sudo docker service ps tiendapc_ms-productos
```

Una vez que las réplicas estén disponibles, verificar el endpoint:

```bash
curl -fsS http://127.0.0.1:8080/api/productos
```

Restaurar la configuración inicial:

```bash
sudo docker service scale tiendapc_ms-productos=1
```

Antes de realizar esta prueba debe verificarse que los nodos dispongan de memoria y CPU suficientes.

La prueba de escalabilidad específica en Azure y las pruebas bajo diferentes condiciones de carga deben completarse como evidencia adicional para la presentación.

### 12.3. Disponibilidad

La utilización de Docker Swarm permite:

- Distribuir contenedores entre nodos.
- Reiniciar tareas que presentan errores.
- Administrar servicios de manera centralizada.
- Ajustar el número de réplicas.
- Mantener nombres de servicios internos estables.

El volumen persistente de MySQL permite conservar la información cuando se reinician los contenedores.

El clúster actual dispone de un Manager y un Worker.

Un único Manager no proporciona alta disponibilidad del plano de control. MySQL también dispone de una única réplica persistente.

Por lo tanto, el proyecto demuestra distribución y escalabilidad de los microservicios, pero no una arquitectura completamente tolerante a fallos.

### 12.4. Mantenibilidad

La arquitectura facilita la mantenibilidad mediante:

- Separación del código por microservicio.
- Archivos Dockerfile independientes.
- Configuración centralizada mediante Docker Compose y Docker Stack.
- Automatización de compilaciones y pruebas.
- Despliegue mediante GitHub Actions.
- Control de versiones con Git.
- Identificación de imágenes mediante el SHA del commit.
- Documentación individual de los componentes.
- Monitorización de las funciones serverless.

### 12.5. Decisiones técnicas

Se seleccionó Microsoft Azure como plataforma cloud debido a la disponibilidad de servicios de infraestructura, almacenamiento, registro de contenedores y procesamiento serverless.

Docker Swarm permite gestionar los microservicios distribuidos utilizando herramientas de Docker.

NGINX fue seleccionado como API Gateway para centralizar las solicitudes y evitar la exposición directa de los microservicios.

Azure Queue Storage permite desacoplar el productor del consumidor de mensajes.

Azure Functions permite ejecutar el procesamiento de pedidos sin administrar un servidor dedicado exclusivamente para dicha función.

La idempotencia evita que la entrega repetida de un evento genere registros duplicados.

GitHub Actions permite automatizar las etapas de integración y despliegue continuo, reduciendo la intervención manual y manteniendo la trazabilidad de las versiones.

## 13. Estado del proyecto y entrega

### 13.1. Funcionalidades implementadas

- [x] Ocho microservicios desarrollados con Java y Spring Boot.
- [x] Dockerización de los microservicios.
- [x] Ejecución local mediante Docker Compose.
- [x] Configuración de Docker Swarm.
- [x] Integración de nodos Manager y Worker.
- [x] Despliegue en Microsoft Azure.
- [x] Azure Container Registry.
- [x] Pipeline de integración continua.
- [x] Pipeline de despliegue continuo.
- [x] Infraestructura como código para Storage y Queue.
- [x] Protección de credenciales mediante Docker Secrets.
- [x] API Gateway NGINX.
- [x] Integración con Azure Queue Storage.
- [x] Azure Functions.
- [x] Procesamiento asíncrono de pedidos.
- [x] Generación automática de notificaciones.
- [x] Prevención de notificaciones duplicadas.
- [x] Monitorización mediante Application Insights.
- [x] Restricciones de acceso mediante NSG.
- [x] Pruebas de integración de extremo a extremo.
- [ ] Evidencia complementaria de escalabilidad en Azure.
- [ ] Validación de acceso externo autorizado y pruebas bajo carga.

### 13.2. Seguridad y recomendaciones

No se deben publicar en el repositorio:

- Contraseñas reales.
- Tokens de acceso.
- Tokens de Docker Swarm.
- Claves privadas.
- Cadenas de conexión.
- Archivos `.env` con credenciales.
- Archivos `local.settings.json`.
- Archivos compilados innecesarios.

El archivo `.gitignore` contiene reglas para excluir estos archivos del control de versiones.

Los recursos utilizados en Azure pueden generar costos. Deben administrarse y detenerse cuando corresponda, considerando las necesidades de la demostración y entrega académica.

### 13.3. Repositorio del proyecto

[TiendaPC-Microservicios-EP3](https://github.com/JuanLecarosDuarte21/TiendaPC-Microservicios-EP3)

El proyecto mantiene sus componentes en un único repositorio para facilitar su administración, documentación y despliegue.

### 13.4. Conclusión

Durante la Evaluación Parcial 3 se implementó una arquitectura distribuida basada en microservicios, incorporando tecnologías de contenedores, automatización CI/CD y servicios cloud.

El despliegue realizado en Microsoft Azure permitió integrar Docker Swarm, Azure Container Registry, NGINX, Azure Queue Storage y Azure Functions.

Las pruebas realizadas permitieron comprobar la comunicación entre los componentes, la generación automática de notificaciones, la prevención de duplicados y las restricciones de acceso al backend.

La solución permite aplicar conceptos de escalabilidad, mantenibilidad, seguridad y procesamiento asíncrono dentro de un contexto empresarial de comercio electrónico.

---

Proyecto académico – Evaluación Parcial 3

Asignatura: JVY0101

Java: Diseño y Construcción de Soluciones Nativas en Nube

Duoc UC – 2026
