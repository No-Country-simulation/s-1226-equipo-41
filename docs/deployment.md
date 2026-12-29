# Despliegue en Oracle Cloud

Registro de cómo se preparó la VM de producción y qué falta. El código de despliegue está en `infra/` y `backend/Dockerfile`.

El repositorio es **público**: en este documento y en `infra/` nunca van IPs reales, claves ni secretos. La única excepción es la `apiUrl` de `frontend/src/environments/environment.ts`, que incluye el dominio de la VM porque el navegador la necesita y queda visible en el sitio publicado de todos modos.

El frontend no corre en la VM: se publica en **Vercel** (ver [Frontend en Vercel](#frontend-en-vercel)).

## Estado

| Paso | Estado |
|------|--------|
| Cuenta Pay As You Go y alerta de presupuesto | Hecho |
| Compartment `meetflow` | Hecho |
| VCN `meetflow-vcn` y reglas de ingreso | Hecho |
| Instancia Ampere A1 | Hecho |
| IP pública | Efímera (ver [IP pública](#ip-pública)) |
| Acceso SSH | Hecho |
| Firewall de Ubuntu (`iptables`) | Hecho |
| Actualización del sistema | Hecho |
| Docker | Hecho (Compose v5.8.1, imágenes `arm64`) |
| Dominio | Decidido: sslip.io |
| Archivos de `infra/` y workflows de deploy | Subidos a `main`; los deploys fallan hasta cargar los secrets |
| Puesta en marcha en la VM (clonar, `.env`, primer deploy) | Hecho: backend y LiveKit responden por HTTPS desde internet |
| Clave de deploy y secrets de GitHub | Hecho: deploy automático del backend probado desde Actions |
| Frontend en Vercel | Hecho: deploy desde Actions probado, producción en `https://meetflow-team41.vercel.app` |
| `FRONTEND_URL` con el dominio de Vercel | Hecho: el backend lo recibe (la configuración de CORS que lo use está pendiente) |

## Decisiones

| Tema | Decisión |
|------|----------|
| Proveedor | Oracle Cloud Infrastructure (OCI) |
| Media | LiveKit self-hosted en la VM |
| Shape | `VM.Standard.A1.Flex` (ARM): 2 OCPU, 12 GB |
| Sistema operativo | Ubuntu 24.04 LTS `aarch64` |
| Arquitectura de imágenes Docker | `linux/arm64` |
| PostgreSQL | Contenedor en la VM con volumen persistente; backups con `pg_dump` programado |
| Dominio | `<ip-con-guiones>.sslip.io` (sin registro) para la API y `livekit.<ip-con-guiones>.sslip.io` para LiveKit; se cambia después tocando solo `DOMAIN` |
| Build y deploy del backend | GitHub Actions entra por SSH a la VM, que hace `git pull` y construye la imagen del backend (nativa ARM, sin registry) |
| Frontend | Vercel, desplegado desde GitHub Actions con la CLI de Vercel solo si pasan lint, formato, tests y build. Sin integración Git de Vercel |

## Cuenta

- La cuenta es **Pay As You Go**. Los recursos *Always Free* siguen sin costo; la ventaja es prioridad cuando hay poca capacidad de Ampere.
- **Alerta de presupuesto** (Billing & Cost Management → Budgets): presupuesto mensual de 1 USD sobre el root compartment, alerta de *Actual spend* al 1 %. Avisa por correo apenas algo empiece a cobrar.
- Al crear recursos, verificar que digan **"Always Free-eligible"**.

## Red

Compartment `meetflow`, VCN `meetflow-vcn`, subnet pública.

Reglas de ingreso de la Security List (origen `0.0.0.0/0`):

| Puerto | Protocolo | Uso |
|--------|-----------|-----|
| 22 | TCP | SSH |
| 80 | TCP | Caddy: validación de Let's Encrypt y redirección a HTTPS |
| 443 | TCP | Caddy: API y señalización de LiveKit (`wss://`) |
| 7881 | TCP | LiveKit: WebRTC sobre TCP cuando no hay UDP |
| 3478 | UDP | LiveKit: TURN/UDP integrado |
| 50000-60000 | UDP | LiveKit: audio y video |

El 7880 (señalización de LiveKit) **no** se abre: entra por Caddy en el 443.

## Instancia

Compute → Instances → Create instance, en el compartment `meetflow`:

- **Image:** Canonical Ubuntu 24.04, variante `aarch64` (eligiendo primero el shape Ampere, la consola la selecciona sola).
- **Shape:** Ampere A1 Flex, 2 OCPU / 12 GB.
- **Networking:** `meetflow-vcn`, subnet pública, con IPv4 pública asignada.
- **Boot volume:** 50 GB (por defecto).

Problemas que aparecieron al crearla:

| Error | Causa | Solución |
|-------|-------|----------|
| `compartment quotas were exceeded: standard-a1-core-count ... by 2` | Una política de cuota limita los cores A1 | Bajar a 2 OCPU, o ajustar la política en Governance → Quota Policies |
| `Out of capacity for shape VM.Standard.A1.Flex` | La región no tenía Ampere libre | Reintentar en otro horario u otro availability domain, o con menos OCPU |

Para ampliar recursos más adelante no hace falta recrear la VM: detenerla, editar OCPU y memoria, y volver a iniciarla.

## IP pública

La VM usa una IP **efímera**. En OCI se mantiene al reiniciar o detener la VM; solo se pierde si se termina la instancia o se desasigna la IP.

Si hubiera que recrear la VM, la IP cambiaría y habría que actualizar el dominio, el certificado de Caddy, la `apiUrl` de producción del frontend, `FRONTEND_URL` y los webhooks de LiveKit. Para evitarlo se puede usar una **IP reservada** (Networking → IP management → Reserved public IPs, en el compartment `meetflow`). Una efímera no se convierte en reservada: la reservada es una IP nueva, así que conviene decidirlo antes de configurar el dominio.

## Acceso SSH

Oracle generó el par de claves al crear la instancia. La clave privada **nunca** se sube al repo ni se comparte: quien necesite acceso genera su propia clave y se agrega a `~/.ssh/authorized_keys` en la VM.

En Windows, SSH rechaza la clave si otros usuarios pueden leerla (`UNPROTECTED PRIVATE KEY FILE`). Se corrige una vez:

```powershell
icacls "<ruta-a-la-clave>.key" /inheritance:r /grant:r "${env:USERNAME}:R"
ssh -i "<ruta-a-la-clave>.key" ubuntu@<ip-publica>
```

## Firewall de Ubuntu

Las imágenes de Ubuntu en OCI traen reglas de `iptables` que rechazan todo menos SSH, aunque la Security List esté abierta. Hay que abrir los mismos puertos dentro de la VM, **antes** de la regla `REJECT` (línea 5 en la imagen original):

```bash
sudo iptables -I INPUT 5 -p tcp -m state --state NEW --dport 80 -j ACCEPT
sudo iptables -I INPUT 5 -p tcp -m state --state NEW --dport 443 -j ACCEPT
sudo iptables -I INPUT 5 -p tcp -m state --state NEW --dport 7881 -j ACCEPT
sudo iptables -I INPUT 5 -p udp --dport 3478 -j ACCEPT
sudo iptables -I INPUT 5 -p udp --dport 50000:60000 -j ACCEPT
sudo netfilter-persistent save
sudo iptables -L INPUT -n --line-numbers
```

`netfilter-persistent save` guarda las reglas en `/etc/iptables/rules.v4` para que sobrevivan a un reinicio. Para comprobar que quedaron guardadas: `sudo grep dport /etc/iptables/rules.v4`.

Resultado esperado: las cinco reglas nuevas en las posiciones 5 a 9 y el `REJECT` en la 10.

En `rules.v4` también aparecen reglas de la cadena `InstanceServices`: son de Oracle (metadatos, DNS, NTP, almacenamiento en bloque) y **no se tocan**.

## Actualización del sistema

```bash
sudo apt update && sudo apt upgrade -y
```

Si pide reinicio: `sudo reboot` y volver a entrar por SSH. La IP no cambia.

## Docker

Se instala **después** de configurar y guardar el firewall: Docker agrega sus propias reglas a `iptables`, y si se guardan con `netfilter-persistent save` quedan duplicadas al reiniciar.

Desde el repositorio oficial de Docker (el paquete de Ubuntu viene atrasado):

```bash
sudo apt-get install -y ca-certificates curl
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | sudo tee /etc/apt/sources.list.d/docker.list > /dev/null
sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
sudo usermod -aG docker ubuntu
exit
```

Tras volver a entrar por SSH (para que aplique el grupo `docker`), verificar:

```bash
docker run --rm hello-world
docker compose version
```

`hello-world` debe indicar que descargó la variante `arm64v8`, lo que confirma que Docker usa imágenes ARM nativas.

## Servicios en la VM

Definidos en `infra/docker-compose.prod.yml`:

| Servicio | Imagen | Red | Escucha en |
|----------|--------|-----|------------|
| `caddy` | `caddy:2.11.9-alpine` | host | 80, 443 (públicos) |
| `backend` | build de `backend/Dockerfile` (Temurin 25) | host | 8080 (solo vía Caddy) |
| `livekit` | `livekit/livekit-server:v1.13.11` | host | 7880 (solo vía Caddy), 7881/TCP y 50000-60000/UDP (públicos) |
| `postgres` | `postgres:18.7` | bridge | `127.0.0.1:5432` |

- LiveKit, Caddy y el backend usan la red del host: LiveKit necesita un rango de 10.000 puertos UDP que Docker mapea mal, y así Caddy llega al backend y a LiveKit por `127.0.0.1` sin abrir puertos extra.
- 8080 y 7880 escuchan en la VM pero el `REJECT` del firewall los bloquea desde internet.
- Caddy enruta `<DOMAIN>` → backend y `livekit.<DOMAIN>` → LiveKit, y obtiene los certificados HTTPS solo.
- Volúmenes: `postgres-data` (la base) y `caddy-data` (certificados; si se pierde hay que reemitirlos y Let's Encrypt limita las emisiones).
- LiveKit lee sus claves de `LIVEKIT_KEYS`, armada en el compose a partir de `LIVEKIT_API_KEY` y `LIVEKIT_API_SECRET`.

## Puesta en marcha en la VM

Una sola vez, por SSH:

```bash
git clone https://github.com/No-Country-simulation/s-1226-equipo-41.git ~/meetflow
cd ~/meetflow
cat > infra/.env <<EOF
DOMAIN=<ip-con-guiones>.sslip.io
DB_USER=meetflow
DB_PASSWORD=$(openssl rand -hex 24)
LIVEKIT_API_KEY=$(openssl rand -hex 8)
LIVEKIT_API_SECRET=$(openssl rand -hex 32)
JWT_SECRET=$(openssl rand -hex 32)
FRONTEND_URL=https://meetflow-team41.vercel.app
EOF
chmod 600 infra/.env
grep -c '=' infra/.env
git status --short
```

- Los secretos se generan en hexadecimal: base64 puede incluir `/`, `+` o `=`, que pueden romper la interpolación de Docker Compose o `LIVEKIT_KEYS`.
- `grep -c` debe dar 7 y `git status` no debe listar `infra/.env`.
- `FRONTEND_URL` queda provisorio hasta tener la URL de Vercel (ver [Frontend en Vercel](#frontend-en-vercel), paso 5).
- El contenido de `infra/.env` no se muestra ni se comparte.

Primer deploy (la primera vez descarga imágenes y dependencias; el build del backend tardó ~1 minuto):

```bash
bash infra/scripts/deploy.sh
docker compose -f infra/docker-compose.prod.yml ps
docker compose -f infra/docker-compose.prod.yml logs backend --tail 30
docker compose -f infra/docker-compose.prod.yml logs caddy --tail 30
```

En los logs: el backend debe mostrar `Started MeetFlowApplication`, y Caddy `certificate obtained successfully` para `<DOMAIN>` y `livekit.<DOMAIN>`. Flyway avisa `No migrations found` mientras no haya migraciones: es esperado.

Errores `502` con `connection refused` justo después del deploy son normales: Caddy recibe peticiones antes de que el backend termine de arrancar (~8 s). Muchas vienen de **bots** que prueban rutas como `/wp-admin/`, `/.git/HEAD` o `/secrets.json`: los certificados nuevos se publican en registros públicos y los escáneres prueban el dominio en segundos. Con el backend arriba, Spring Security responde `401` a todo lo que no sea público.

Prueba desde afuera:

```powershell
curl.exe -i https://<DOMAIN>/actuator/health
curl.exe -i https://livekit.<DOMAIN>
```

Esperado: `200` con `{"status":"UP"}` del backend (Spring Boot deja `/actuator/health` público por defecto, sin detalles) y `200 OK` de LiveKit. Verificado en el primer deploy.

`infra/.env` queda solo en la VM: el `.gitignore` de la raíz lo excluye.

## Deploy automático

`.github/workflows/deploy.yml` corre en cada push a `main` que toque `backend/`, `infra/` o el propio workflow, y también a mano desde la pestaña Actions (*Run workflow*). Entra por SSH a la VM y ejecuta `infra/scripts/deploy.sh`: `git pull`, build y `docker compose up -d`. Si el build falla, los contenedores anteriores siguen corriendo.

La clave de deploy se genera **en la VM** y se registra en `authorized_keys` **restringida**: con `command=` solo puede ejecutar `deploy.sh` (ignora cualquier otro comando) y no permite terminal ni túneles. Si se filtrara, lo único que permite es redesplegar.

```bash
ssh-keygen -t ed25519 -N "" -C "github-actions-deploy" -f ~/.ssh/meetflow_deploy
echo "command=\"bash /home/ubuntu/meetflow/infra/scripts/deploy.sh\",no-port-forwarding,no-X11-forwarding,no-agent-forwarding,no-pty $(cat ~/.ssh/meetflow_deploy.pub)" >> ~/.ssh/authorized_keys
tail -n 1 ~/.ssh/authorized_keys | cut -c1-60
```

La clave privada se copia al secret `DEPLOY_SSH_KEY` y después se borra de la VM (`rm ~/.ssh/meetflow_deploy`). La pública (`meetflow_deploy.pub`) se conserva para identificar la línea correspondiente en `authorized_keys` si hubiera que revocarla.

Además de la clave, hacen falta cuatro secrets en GitHub (Settings → Secrets and variables → Actions; requiere ser admin del repo):

| Secret | Valor |
|--------|-------|
| `DEPLOY_HOST` | IP pública de la VM |
| `DEPLOY_USER` | `ubuntu` |
| `DEPLOY_SSH_KEY` | Clave privada de deploy completa (`cat ~/.ssh/meetflow_deploy` en la VM, con las líneas `BEGIN` y `END`) |
| `DEPLOY_KNOWN_HOSTS` | En la VM: `ssh-keyscan localhost 2>/dev/null \| sed 's/^localhost/<ip-publica>/'` |

El `ssh-keyscan` de Windows no sirve para `DEPLOY_KNOWN_HOSTS`: es más viejo que el OpenSSH de Ubuntu 24.04, falla con `unsupported KEX method sntrup761x25519-sha512` y no devuelve claves. Por eso se obtienen desde la VM, reemplazando `localhost` por la IP pública. Son las claves públicas del servidor SSH: no son secretas.

## Frontend en Vercel

El job `deploy` de `.github/workflows/frontend.yml` publica en producción después de que el job `build` (lint, formato, tests y build) pasa. Corre en cada push a `main` que toque `frontend/`, y a mano desde la pestaña Actions (*Run workflow*). Los PR solo validan, no despliegan.

- `frontend/vercel.json` desactiva el deploy automático de Vercel (`git.deploymentEnabled: false`), define la carpeta de salida (`dist/meetflow/browser`) y redirige todas las rutas a `index.html` para que funcione el router de Angular.
- La CLI de Vercel se usa con versión fija (`VERCEL_CLI` en el workflow) vía `pnpm dlx`, sin instalarla.

Configuración inicial (una vez):

1. Crear cuenta en Vercel (plan Hobby; *Continue with GitHub* sirve, pero sin importar el repo ni instalar la app de Vercel en GitHub).
2. Vincular el proyecto desde `frontend/` (con Node 24 o 26):

   ```bash
   pnpm dlx vercel@69.2.0 login
   pnpm dlx vercel@69.2.0 link
   ```

   Respuestas: *Create a new project*, nombre `meetflow`, **no** conectar el repositorio de Git, directorio `./`, no modificar la configuración detectada.

   `link` crea el proyecto en Vercel y el archivo `frontend/.vercel/project.json` con `orgId` y `projectId` (no son secretos). `.vercel` ya está en el `.gitignore` del frontend; la CLI igual agrega al final `.vercel` y `.env*` duplicados: borrar esas líneas para no dejar un cambio suelto.
3. Crear el token en **Account Settings → Tokens**: nombre `meetflow-github-actions`, scope de la cuenta personal limitado **solo al proyecto `meetflow`** (la cuenta tiene otros proyectos que el token no debe tocar). Se crea después del `link` porque el proyecto tiene que existir para poder elegirlo. Vercel lo muestra una sola vez: va directo al secret `VERCEL_TOKEN`.
4. Cargar en GitHub (Settings → Secrets and variables → Actions):

   | Secret | Valor |
   |--------|-------|
   | `VERCEL_TOKEN` | El token del paso 3 |
   | `VERCEL_ORG_ID` | `orgId` de `.vercel/project.json` |
   | `VERCEL_PROJECT_ID` | `projectId` de `.vercel/project.json` |

5. Tras el primer deploy, poner el dominio de producción en `FRONTEND_URL` de `infra/.env` en la VM (CORS) y redeployar el backend. El dominio estable está en el proyecto de Vercel → **Domains** (`https://meetflow-team41.vercel.app`; se renombró desde el `meetflow-pi.vercel.app` que asignó Vercel con **Edit** → *Remove old domain*, porque `meetflow.vercel.app` estaba ocupado); la URL que muestra cada run de Actions es la de ese deploy y cambia siempre. Va sin `/` final, porque el navegador manda el `Origin` sin barra:

   ```bash
   cd ~/meetflow
   sed -i 's|^FRONTEND_URL=.*|FRONTEND_URL=https://meetflow-team41.vercel.app|' infra/.env
   grep '^FRONTEND_URL' infra/.env
   bash infra/scripts/deploy.sh
   ```

   `docker compose up` recrea el backend solo porque cambió su entorno. Para verificar que el contenedor recibió el valor:

   ```bash
   docker compose -f infra/docker-compose.prod.yml exec backend printenv FRONTEND_URL
   ```

   Por ahora el backend solo expone el valor como `app.frontend-url`; la configuración de CORS que lo use falta implementarla.

Si cambia la IP de la VM hay que actualizar `apiUrl` en `environment.ts`.

## Pendiente

- **Webhooks de LiveKit** hacia el backend (cuando exista el endpoint).
- **Backups de PostgreSQL** con `pg_dump` programado.
- **CORS en el backend:** configurar Spring Security para aceptar `app.frontend-url` como origen (REST y WebSocket).
- **CORS para previews:** si más adelante se agregan deploys de preview, el backend tendrá que aceptar un patrón de origen (por ejemplo `https://meetflow-*.vercel.app`) además de `FRONTEND_URL`.
- **Tests del backend en CI:** con PostgreSQL decidido en la VM, falta definir la base para los tests (por ejemplo, un servicio `postgres` en el workflow de GitHub Actions).
- **TURN/TLS** (subdominio aparte y puerto 5349/TCP o 443) si la demo se hace desde una red que bloquea UDP.
- **SSH:** limitar el origen del puerto 22 si la IP de quien administra es fija.
- **Protección de `main`:** por ahora no. Si se activa con checks obligatorios, antes hay que sacar el filtro `paths` del trigger `pull_request` de `backend.yml` y `frontend.yml` y darles nombres distintos a sus jobs (los dos se llaman `build`). Si no, un PR que toca una sola app queda esperando para siempre el check de la otra.
