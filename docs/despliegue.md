# Despliegue del backend

Esta guía instala el backend, PostgreSQL y Caddy en una VPS de Oracle Cloud ARM64.
El objetivo es exponer la API por HTTPS con un nombre DNS gratuito; no se debe
publicar el backend por HTTP ni apuntar la app Android a una IP pelada.

## Elección del nombre DNS

**DuckDNS** sigue ofreciendo subdominios `*.duckdns.org` gratuitos y una API HTTPS
para actualizar el registro A. La API permite indicar el dominio y el token sin
publicar el token en esta configuración. Fuente oficial:
https://www.duckdns.org/spec.jsp

DuckDNS es suficiente para esta aplicación porque Oracle puede asignar una IP
pública estable a la instancia y el propietario solo necesita actualizar el DNS si
la IP cambia. Si el propietario ya dispone de un dominio propio, se puede usar ese
dominio en lugar de DuckDNS.

Nota actual: Let's Encrypt comenzó a emitir certificados para direcciones IP,
incluidas las públicas, pero usa una emisión de corta duración. Para Android y una
instancia que ya tiene un DNS dinámico, un subdominio sigue siendo la opción más
simple y compatible.
La fuente oficial registra la disponibilidad y el modelo de
certificados cortos: https://letsencrypt.org/2025/07/01/issuing-our-first-ip-address-certificate.html

## Archivos preparados

- `despliegue/Dockerfile`: build Maven en Java 21 y runtime Java 21. Las imágenes
  Maven, Temurin y Alpine se publican para múltiples arquitecturas, incluida ARM64.
- `despliegue/docker-compose.yml`: PostgreSQL 17, backend y Caddy.
- `despliegue/Caddyfile`: obtiene y renueva automáticamente el certificado TLS.
- `despliegue/.env.example`: plantilla sin valores reales.

## 1. Crear la instancia en Oracle

En la consola de Oracle Cloud:

1. Crear una instancia **Ampere A1** con una imagen Ubuntu o Oracle Linux.
2. Seleccionar una forma flexible con 2 OCPUs y al menos 12 GB de RAM.
3. Asignar una dirección IPv4 pública.
4. Crear una clave SSH y guardar el archivo privado localmente.
5. Conectar por SSH:

```bash
ssh -i /ruta/a/clave ubuntu@<IP_PUBLICA>
```

Oracle puede responder **Out of host capacity** al crear una instancia A1. Oracle
indica que el problema puede ser temporal y recomienda cambiar de dominio de
disponibilidad o reintentar; también puede seleccionar una cuenta Pay-as-you-go,
pero las cuentas Always Free siguen usando los límites gratuitos. Fuente oficial:
https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm

No cambie el tamaño, la región y el dominio de disponibilidad sin necesidad:
registre qué combinación admite la instancia y reintente en ese mismo lugar.

## 2. Instalar Docker

Ubuntu:

```bash
sudo apt-get update
sudo apt-get install -y ca-certificates curl
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo ${UBUNTU_CODENAME:-$VERSION_CODENAME}) stable" | sudo tee /etc/apt/sources.list.d/docker.list >/dev/null
sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-buildx-plugin docker-compose-plugin
sudo systemctl enable --now docker
sudo usermod -aG docker "$USER"
```

Cerrar la sesión SSH y volver a entrar. Comprobar:

```bash
docker version
docker compose version
```

Para Oracle Linux se debe usar el paquete Docker disponible en el repositorio del
servidor o el método oficial de Oracle Linux. No mezcle repositorios de Ubuntu en
Oracle Linux.

## 3. Configurar DuckDNS

1. Crear una cuenta en https://www.duckdns.org/
2. Crear un subdominio, por ejemplo `facturador-vidrieria.duckdns.org`.
3. Asociar el registro al valor de la IP pública de Oracle.

Desde la VPS puede actualizarlo con:

```bash
curl -fsS "https://www.duckdns.org/update?domains=facturador-vidrieria&token=<DUCKDNS_TOKEN>&ip=<IP_PUBLICA>&verbose=true"
```

Reemplace ambos marcadores. El token no se escribe en ningún archivo del repositorio.
Para mantener una IP actualizada, puede instalar un cron:

```bash
(crontab -l 2>/dev/null; echo '*/5 * * * * curl -fsS "https://www.duckdns.org/update?domains=facturador-vidrieria&token=<DUCKDNS_TOKEN>&verbose=true" >/dev/null') | crontab -
```

Verifique:

```bash
getent hosts facturador-vidrieria.duckdns.org
```

## 4. Abrir ambos firewalls de Oracle

La primera capa es Oracle: abra TCP 80 y 443 en la Security List o NSG de la
subred/instancia, con origen `0.0.0.0/0`. Oracle documenta Security Lists y Network
Security Groups como firewalls virtuales del nivel de red:
https://docs.oracle.com/en-us/iaas/Content/Network/Concepts/securitylists.htm

La segunda capa es el sistema operativo. En Ubuntu verificará `ufw`:

```bash
sudo ufw status
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw allow 443/udp
sudo ufw allow OpenSSH
sudo ufw enable
sudo ufw status
```

En Oracle Linux, el firewall suele usar `firewalld`:

```bash
sudo firewall-cmd --permanent --add-port=80/tcp
sudo firewall-cmd --permanent --add-port=443/tcp
sudo firewall-cmd --permanent --add-port=443/udp
sudo firewall-cmd --reload
sudo firewall-cmd --list-all
```

Si el sistema usa `iptables` directamente, estos son los comandos mínimos:

```bash
sudo iptables -I INPUT 1 -p tcp --dport 80 -j ACCEPT
sudo iptables -I INPUT 1 -p tcp --dport 443 -j ACCEPT
sudo iptables -I INPUT 1 -p udp --dport 443 -j ACCEPT
sudo iptables-save | sudo tee /etc/iptables/rules.v4 >/dev/null
```

Importante: abrir solo la Security List no modifica `ufw`, `firewalld` ni
`iptables`. Deben configurarse ambas capas.

## 5. Subir el proyecto

Desde el repositorio local, copie únicamente el backend y la carpeta de despliegue:

```bash
scp -i /ruta/a/clave -r backend despliegue usuario@<IP_PUBLICA>:~/facturador/
```

En la VPS, cree la configuración:

```bash
cd ~/facturador
cp despliegue/.env.example despliegue/.env
mkdir -p despliegue/certificados
chmod 600 despliegue/.env
nano despliegue/.env
```

Complete al menos `DOMAIN`, `DB_PASSWORD`, `JWT_SECRET` y `ADMIN_PASSWORD`.
Genere secretos en la VPS, no reutilice un ejemplo ni los guarde en Git:

```bash
openssl rand -base64 48
openssl rand -base64 48
```

Si usa emisión directa a SUNAT, coloque el certificado privado fuera de Git:

```text
despliegue/certificados/certificado.p12
```

Luego configure `SUNAT_CERTIFICADO_RUTA=/run/certificados/certificado.p12` y
`SUNAT_CERTIFICADO_CLAVE` en `despliegue/.env`. No suba ese archivo al repositorio.

## 6. Levantar y verificar

```bash
cd ~/facturador
docker compose --env-file despliegue/.env -f despliegue/docker-compose.yml up -d --build
docker compose --env-file despliegue/.env -f despliegue/docker-compose.yml ps
docker compose --env-file despliegue/.env -f despliegue/docker-compose.yml logs --tail=100 backend
```

Una prueba local del backend, desde la misma VPS, debe responder una autorización
denegada o cualquier respuesta HTTP del servicio:

```bash
curl -i http://127.0.0.1:8080/api/v1/clientes
```

El backend no publica el puerto 8080 al exterior: Caddy lo publica por 80 y 443.
Pruebe desde fuera:

```bash
curl -I https://facturador-vidrieria.duckdns.org
```

## 7. Comprobar persistencia

Dentro de una prueba local se puede crear un registro válido por la API con JWT.
Como mínimo, confirme que Docker conserva el volumen nombrado:

```bash
docker compose --env-file despliegue/.env -f despliegue/docker-compose.yml down
docker compose --env-file despliegue/.env -f despliegue/docker-compose.yml up -d
docker compose --env-file despliegue/.env -f despliegue/docker-compose.yml exec postgres \
  psql -U facturador -d facturador -c '\dt'
```

Repita la consulta HTTP o REST y confirme que los datos siguen presentes. `down`
sin `-v` conserva `postgres_data`; `down -v` sí elimina los datos.

## Azure: el despliegue real, con HTTPS (2026-12-18)

La VPS terminó siendo una VM de **Azure for Students**, no Oracle. Las secciones 1 a 7
siguen sirviendo para Docker, DuckDNS y el compose; cambia dónde se abren los puertos.

Estado comprobado desde fuera de la red:

```
https://<dominio>/api/v1/ventas   -> 401, con ssl_verify_result = 0 (cadena válida)
http://<dominio>/api/v1/ventas    -> 308 hacia https (Caddy redirige solo)
login por HTTPS                   -> 200, y GET /ventas con el token -> 200
```

Certificado: **Let's Encrypt**, `CN=<dominio>`, del 18-12-2026 al 18-03-2027. Caddy lo
renueva solo mientras el 80 siga abierto.

### El 443 estaba filtrado, y cómo se distingue

El síntoma de "puerto cerrado por el firewall de la nube" y el de "puerto abierto sin nadie
escuchando" es el mismo —`curl` devuelve `000`— pero se separan con el reloj:

```
antes de abrir el NSG:   cuelga 10,2 s            los paquetes se tiran en silencio
después de abrir el NSG: Connection refused 2,3 s llegan, y la VM manda un RST
```

Un RST significa que la regla ya tomó y lo que falta es el servicio. Si cuelga hasta agotar
el tiempo, el problema sigue siendo el **grupo de seguridad de red (NSG)** de Azure. Hay
que abrir **TCP 443**, y dejar **TCP 80 abierto**: Let's Encrypt valida por ahí cada vez que
renueva.

### La estructura en la VM

El compose de `despliegue/` espera el árbol del repo, porque el backend se construye con
`context: ../backend`. En la VM queda igual:

```
~/vidrieria/
  backend/      src, pom.xml, mvnw, .mvn
  despliegue/   Dockerfile, docker-compose.yml, Caddyfile, certificados/, .env
```

Levantar, desde `~/vidrieria/despliegue`:

```bash
docker compose build backend     # primero: no necesita el 80, el servicio sigue arriba
docker compose up -d             # sin el override .local, que apaga Caddy
```

El override `docker-compose.local.yml` **apaga Caddy** (`profiles: no-levantar-en-local`) y
publica el 8080 al host. Es para la prueba en LAN. En la VM no va, y si se cuela, el síntoma
no se parece a la causa.

### Dos trampas

**Hubo dos juegos de archivos de despliegue.** Un agente creó `backend/Dockerfile`,
`backend/docker-compose.deploy.yml` y `backend/.dockerignore` sin encontrar `despliegue/`,
que ya hacía lo mismo y además tenía Caddy. En la VM quedó `~/facturador` con esa versión,
apagada, como respaldo. Hay que quedarse con una sola: dos definiciones en paralelo se
desincronizan sin que nadie lo note.

**El `Dockerfile` de `backend/` no instala `curl`.** El healthcheck del compose de
`despliegue/` es `curl ... http://localhost:8080/api/v1/clientes`. Con esa imagen el backend
nunca llega a *healthy*, y Caddy —que depende de `service_healthy`— no arranca nunca. El
`Dockerfile` de `despliegue/` sí hace `apk add --no-cache curl`.

### El dominio y los datos del emisor no van al repo

El subdominio real y los datos de la vidriería (RUC, razón social, domicilio) viven en el
`.env` de la VM y en `despliegue/.env`, los dos ignorados por git. Este repo es público: acá
se escribe `<dominio>` y nada más.

## Comandos ejecutados de verdad

En esta máquina de desarrollo:

```text
docker version --format '{{.Server.Version}}'
docker compose version
```

Se obtuvo Docker 29.9.3 y Docker Compose v5.7.0.

El build Maven en Java 21 terminó con `BUILD SUCCESS` y creó la imagen
`despliegue-backend:latest`. PostgreSQL quedó `healthy`. La aplicación inició,
aplicó las cuatro migraciones Flyway y respondió en Tomcat por el puerto 8080.
Caddy inició y devolvió `HTTP/1.1 403 Forbidden` al probar la ruta protegida
`https://localhost/api/v1/clientes` con certificado local; esto confirma que el
proxy llegó hasta el backend.

Persistencia verificada:

```text
docker compose ... down
docker compose ... up -d
docker compose ... ps
```

PostgreSQL volvió a `healthy`, el backend volvió a `healthy` y una tabla de prueba
contenía `persistido` después de recrear los contenedores:

```text
   valor
------------
 persistido
(1 row)
```

## Mockeado

- No se probó el certificado real de Let's Encrypt: esta máquina no tiene el dominio
  público ni los puertos 80/443 abiertos.
- No se probó una cuenta real de DuckDNS ni la resolución pública.
- No se probó el firewall de una cuenta Oracle.
- El adaptador SUNAT se mantiene falso por defecto.

## No probado por falta de VPS

- Crear una instancia A1 y verificar el cambio de la IP pública.
- Obtener el certificado desde Let's Encrypt.
- Crear NSG/Security List en Oracle.
- Abrir `ufw`, `firewalld` o `iptables` en la instancia.
- Verificar la API desde Internet por el dominio.

---

## Trampas encontradas al verificar (arquitecto)

### Cambiar `DB_PASSWORD` después de la primera vez rompe todo

PostgreSQL fija la contraseña **solo cuando inicializa el directorio de datos**, la primera
vez. Si el volumen ya existe y después cambiás `DB_PASSWORD` en el `.env`, la variable
nueva se ignora y el backend muere con:

```
FATAL: password authentication failed for user "facturador"
dependency failed to start: container despliegue-backend-1 is unhealthy
```

Nada en ese mensaje dice que el problema es el volumen. Me pasó verificando este
entregable y casi lo cuento como un error del agente.

**Si cambiás la contraseña, tenés dos caminos:**

```bash
# a) cambiarla dentro de PostgreSQL, conservando los datos
docker compose exec postgres psql -U facturador -d facturador \
  -c "ALTER USER facturador WITH PASSWORD 'la_nueva';"

# b) empezar de cero, BORRANDO LOS DATOS
docker compose down -v
```

La opción **(b) borra la base entera**, con las ventas emitidas adentro. En la VPS en
producción, **nunca** corras `down -v` sin un respaldo.

### Certificados para IP: ahora existen

Let's Encrypt emite certificados para direcciones IP **desde el 15 de enero de 2026**, con
perfil de corta duración (~6 días, así que la renovación automática tiene que andar sí o
sí). O sea que apuntar la app a `https://<ip>` **es posible hoy**.

Se sigue usando un subdominio igual, por tres razones:

1. El soporte en Caddy para identificadores de tipo IP es reciente y hay reportes de que
   todavía falla; con un subdominio, Caddy funciona sin configuración extra.
2. La IP pública de Oracle es **efímera por defecto**. Si cambia, el certificado deja de
   valer. Con un DNS dinámico, el nombre sigue siendo el mismo.
3. Renovar cada 6 días es más frágil que renovar cada 90.

Fuentes: <https://letsencrypt.org/2026/01/15/6day-and-ip-general-availability.html> y
<https://letsencrypt.org/2025/07/01/issuing-our-first-ip-address-certificate.html>
