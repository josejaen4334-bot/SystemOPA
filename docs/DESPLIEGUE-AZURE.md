# Poner SystemOPA en Azure para Estudiantes (siempre encendido, sin tarjeta)

Resultado: el sistema corre 24/7 con HTTPS en un enlace como `https://miagenda.eastus.cloudapp.azure.com`. Tu mamá (o cualquiera con cuenta)
lo abre desde su teléfono, esté donde esté, sin que tu laptop esté encendida.

> Preparado sin poder probarlo en un servidor real: la primera vez puede hacer falta ajustar algo (`docker compose logs -f app`).
> Los programas y créditos de Microsoft cambian; confirma las condiciones en su página.

## 1. Activar Azure para Estudiantes
1. Entra a azure.microsoft.com/free/students y verifica tu correo de la universidad (UTP). Normalmente no pide tarjeta y da un crédito para el año.
2. Entra al portal: portal.azure.com.

## 2. Crear el servidor
1. **Create a resource > Virtual machine**.
2. Región: una cercana (por ejemplo East US o South Central US). Imagen: **Ubuntu Server 22.04 LTS**.
3. Tamaño: uno con **2 GB de RAM o más** (por ejemplo B2s o B1ms; B1s con 1 GB se queda corto para Java + MySQL).
4. Autenticación: **SSH public key**, «Generate new key pair», y descarga el archivo `.pem` cuando te lo ofrezca.
5. Puertos de entrada: marca **SSH (22), HTTP (80) y HTTPS (443)**.
6. Crea la VM. Cuando termine, entra a ella y en **Public IP address > Configuration** pon:
   - Assignment: **Static**
   - **DNS name label**: por ejemplo `miagenda` → tu enlace será `miagenda.<región>.cloudapp.azure.com` (se muestra ahí mismo).
7. Revisa en **Networking** que existan reglas de entrada para 80 y 443.

## 3. Instalar Docker y subir el proyecto
Desde tu laptop (PowerShell; cambia las rutas):
```
scp -i C:\ruta\clave.pem SystemOPA-listo.zip azureuser@TU-ENLACE-O-IP:~
ssh -i C:\ruta\clave.pem azureuser@TU-ENLACE-O-IP
```
Si Windows se queja de permisos del `.pem`, clic derecho > Propiedades > Seguridad y deja solo tu usuario con acceso.

Dentro del servidor:
```
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER && exit        # vuelve a entrar por ssh
sudo apt-get install -y unzip && unzip SystemOPA-listo.zip && cd SystemOPA
cp .env.example .env && nano .env            # cambia TODAS las claves
```
En `.env` pon `DOMINIO=` con tu enlace completo (por ejemplo `miagenda.eastus.cloudapp.azure.com`), una `MYSQL_ROOT_PASSWORD` larga y única,
y tu `ADMIN_CEDULA` / `ADMIN_PASSWORD` (clave temporal).
```
docker compose up -d --build                 # la primera vez tarda varios minutos
docker compose logs -f app                   # espera «Started SystemOpaApplication»
```

## 4. Usarlo
1. Abre `https://TU-ENLACE` y entra con el administrador del `.env` (te pide cambiar la clave).
2. En **Participantes** crea el personal y, con «Crear cuenta», las cuentas (por ejemplo la de tu mamá). Se genera una clave temporal que se muestra una sola vez.
3. Pásales el enlace por WhatsApp. En el teléfono: menú del navegador > «Añadir a pantalla de inicio».

## 5. Mantenimiento
- Reiniciar: `docker compose restart`. Actualizar: sube el zip nuevo, descomprímelo y `docker compose up -d --build`.
- **Respaldo** (hazlo seguido y guárdalo fuera del servidor): `docker compose exec -T mysql sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" OPADATABASE' > respaldo-$(date +%F).sql`
- Vigila el crédito en **Cost Management** del portal: cuando se acabe o venza el año, el servidor se detiene. Descarga un respaldo antes.
- Para ahorrar crédito puedes **detener (Stop/deallocate)** la VM cuando no se use, pero entonces nadie podrá entrar.
