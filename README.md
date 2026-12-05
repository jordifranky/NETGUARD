# NETGUARD

Aplicación web para monitoreo y gestión básica de seguridad de redes en entornos de laboratorio autorizados. Permite registrar dispositivos, importar eventos EVE JSON de Suricata, simular eventos de prueba, aplicar reglas de detección configurables, gestionar alertas y registrar acciones de respuesta simuladas.

## Tecnologías

- Java 21
- Spring Boot 3.3 (Web, Data JPA, Security, Validation, Thymeleaf)
- PostgreSQL + Flyway
- Bootstrap 5 + Chart.js (WebJars)
- Maven

## Requisitos

- JDK 21
- PostgreSQL 14+ (o Docker con `docker-compose.yml`)

## Configuración rápida

```powershell
# 1. Copiar plantilla de variables de entorno y completar valores locales
Copy-Item .env.example .env

# 2. Crear la base de datos en PostgreSQL
#    Opción A (Docker): docker compose --env-file .env up -d
#    Opción B (local):  CREATE DATABASE netguard_db ENCODING 'UTF8';

# 3. Ejecutar pruebas
.\mvnw.cmd clean test

# 4. Iniciar la aplicación
.\mvnw.cmd spring-boot:run
```

Abrir `http://localhost:8080` e iniciar sesión con las credenciales definidas en `.env`.

> Nota: Las credenciales de base de datos y acceso se configuran exclusivamente mediante variables de entorno (`.env` no se incluye en el repositorio). Las acciones de aislamiento son simuladas y para uso exclusivo en laboratorio autorizado.
