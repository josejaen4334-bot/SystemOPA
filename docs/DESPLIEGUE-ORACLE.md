# Poner SystemOPA en la nube (Oracle Cloud Always Free, siempre encendido)

Resultado: el sistema corre 24/7 en un servidor de Oracle, con HTTPS, y lo abres desde el celular o la laptop con un enlace
como `https://miagenda.duckdns.org`, sin tener nada corriendo en tu computadora.

> Estos archivos (Dockerfile, docker-compose.yml, Caddyfile) se prepararon sin poder probarlos en un servidor real.
> La primera vez puede hacer falta ajustar algo; revisa los registros con `docker compose logs -f app`.
> Los planes gratis de Oracle cambian: confirma en su página qué incluye «Always Free».

## 1. Cuenta y servidor
1. Crea la cuenta en oracle.com/cloud/free (pide tarjeta solo para verificar). Elige como región de origen una cercana (por ejemplo EE. UU. Este, Ashburn); no se puede cambiar después.
2. Menú ☰ > Compute > Instances > **Create instance**.
   - Imagen: **Ubuntu 22.04** (o 24.04).
   - Shape: **Ampere (VM.Standard.A1.Flex)** con 2 OCPU y 12 GB de RAM (queda dentro del plan gratis). Si dice «Out of capacity», prueba otra hora u otro dominio de disponibilidad; si nunca hay cupo, usa un VPS barato (los mismos archivos sirven).
   - Red: deja asignada una **IP pública**.
   - Claves SSH: elige «Generar par de claves» y **descarga la clave privada** (`.key`); sin ella no puedes entrar.
3. Anota la **IP pública** del servidor.

## 2. Abrir los puertos 80 y 443
1. En la instancia > Subnet > Security List > **Add Ingress Rules**: origen `0.0.0.0/0`, protocolo TCP, puerto `80`; y otra regla con puerto `443`.
2. Dentro del servidor Ubuntu también hay un firewall (se ejecuta después de conectarte, paso 4):
```
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 80 -j ACCEPT
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 443 -j ACCEPT
sudo apt-get install -y iptables-persistent && sudo netfilter-persistent save
```

## 3. Un nombre gratis para HTTPS
El sistema en producción exige HTTPS (las cookies de sesión son «Secure»), y para eso hace falta un nombre.
1. Entra a duckdns.org, inicia sesión y crea un subdominio, por ejemplo `miagenda` → `miagenda.duckdns.org`.
2. En «current ip» pon la IP pública de tu servidor.

## 4. Instalar Docker y subir el proyecto
Desde tu laptop (Windows: PowerShell; cambia las rutas):
```
scp -i C:\ruta\clave.key SystemOPA-listo.zip ubuntu@IP_DEL_SERVIDOR:~
ssh -i C:\ruta\clave.key ubuntu@IP_DEL_SERVIDOR
```
Ya dentro del servidor:
```
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER && exit      # vuelve a entrar por ssh para que se aplique
sudo apt-get install -y unzip && unzip SystemOPA-listo.zip && cd SystemOPA
cp .env.example .env && nano .env          # cambia TODAS las claves y pon tu dominio
docker compose up -d --build              # la primera vez tarda varios minutos
docker compose logs -f app                # espera «Started SystemOpaApplication»
```
Abre `https://TU-SUBDOMINIO.duckdns.org` y entra con `ADMIN_CEDULA` / `ADMIN_PASSWORD` (te pedirá cambiar la clave).
Desde **Participantes** crea el personal y las cuentas. En producción NO se cargan los datos de demostración.

## 5. Mantenimiento
- Reiniciar: `docker compose restart`. Detener: `docker compose down` (los datos quedan en el volumen).
- Actualizar el sistema: sube el nuevo zip, descomprímelo igual y ejecuta `docker compose up -d --build`.
- **Copia de seguridad diaria** (hazla): `docker compose exec -T mysql sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" OPADATABASE' > respaldo-$(date +%F).sql`
- Oracle puede recuperar instancias gratis que pasen mucho tiempo casi sin uso; entra de vez en cuando y guarda respaldos fuera del servidor.
- Si quieres probar con datos de demostración, hazlo en tu laptop; no los cargues en el servidor público.
