# Guía de Inicio Rápido - Veridico

Esta guía te ayudará a poner en marcha el sistema de facturación en 10 minutos.

## Requisitos Previos

- ✅ Docker y Docker Compose instalados
- ✅ Puerto 8080 disponible
- ✅ Puerto 5432 disponible (PostgreSQL)

## Pasos de Instalación

### 1. Configurar Variables de Entorno

```bash
# Copiar el archivo de ejemplo
cp .env.example .env

# Editar el archivo .env y cambiar al menos:
# - POSTGRES_PASSWORD
# - KEYSTORE_PASSWORD
# - SOFTWARE_DEVELOPER_NIF
# - SOFTWARE_DEVELOPER_NAME
```

### 2. Preparar Certificado Digital (Temporal)

Para pruebas, genera un certificado autofirmado:

```bash
# Crear directorio de certificados
mkdir -p src/main/resources/certificates

# Generar certificado autofirmado (solo para desarrollo)
keytool -genkeypair \
  -alias veridico \
  -keyalg RSA \
  -keysize 2048 \
  -validity 365 \
  -keystore src/main/resources/certificates/keystore.p12 \
  -storetype PKCS12 \
  -storepass changeme \
  -dname "CN=Veridico Dev, OU=IT, O=TuEmpresa, L=Madrid, ST=Madrid, C=ES"
```

⚠️ **IMPORTANTE**: Para producción, debes usar un certificado cualificado emitido por una autoridad reconocida.

### 3. Iniciar el Sistema

```bash
# Construir y ejecutar con Docker Compose
docker-compose up -d

# Ver logs
docker-compose logs -f veridico-app
```

Espera a ver el mensaje:
```
VERIDICO - Sistema de Facturación Homologado
Aplicación iniciada correctamente
```

### 4. Verificar que Funciona

```bash
# Health check
curl http://localhost:8080/api/actuator/health

# Deberías ver:
# {"status":"UP"}
```

## Primera Factura

### 1. Crear una Factura

```bash
curl -X POST http://localhost:8080/api/invoices \
  -H "Content-Type: application/json" \
  -d '{
    "series": "A",
    "number": "2024/0001",
    "issueDate": "2024-03-15T10:00:00Z",
    "issuerNif": "B12345678",
    "issuerName": "Mi Empresa S.L.",
    "issuerAddress": "Calle Mayor 1, Madrid",
    "customerNif": "12345678A",
    "customerName": "Cliente Ejemplo",
    "customerAddress": "Calle Ejemplo 2, Barcelona",
    "customerEmail": "cliente@example.com",
    "description": "Servicios de consultoría",
    "paymentMethod": "TRANSFERENCIA",
    "invoiceType": "ORDINARIA",
    "lines": [
      {
        "lineNumber": 1,
        "description": "Consultoría técnica",
        "quantity": 10,
        "unit": "horas",
        "unitPrice": 100.00,
        "taxRate": 21.00
      }
    ]
  }'
```

Respuesta:
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "fullNumber": "A/2024/0001",
  "status": "BORRADOR",
  "totalAmount": 1210.00,
  ...
}
```

### 2. Firmar la Factura (Crear Registro Inmutable)

```bash
# Reemplaza {id} con el ID recibido
curl -X POST http://localhost:8080/api/invoices/{id}/sign
```

Esto:
- ✅ Valida la factura
- ✅ Crea el registro inmutable
- ✅ Genera la cadena hash
- ✅ Firma digitalmente
- ✅ Crea el QR
- ✅ Cambia estado a FIRMADA

### 3. Consultar la Factura

```bash
curl http://localhost:8080/api/invoices/{id}
```

### 4. Verificar Integridad de la Cadena

```bash
curl http://localhost:8080/api/billing-records/verify-chain
```

Respuesta:
```json
{
  "valid": true,
  "totalRecords": 1,
  "message": "Chain integrity verified successfully"
}
```

## Acceso a la Base de Datos

Si necesitas acceder directamente a PostgreSQL:

```bash
# Conectar al contenedor
docker exec -it veridico-postgres psql -U veridico_user -d veridico_db

# Consultas útiles
SELECT * FROM invoices;
SELECT * FROM billing_records ORDER BY chain_sequence_number;
SELECT * FROM v_chain_integrity;
```

## Interfaz de Administración

PgAdmin está disponible (perfil debug):

```bash
# Iniciar con PgAdmin
docker-compose --profile debug up -d

# Acceder a PgAdmin
# URL: http://localhost:5050
# Email: admin@veridico.local
# Password: admin
```

## Parar el Sistema

```bash
# Parar contenedores
docker-compose down

# Parar y eliminar volúmenes (CUIDADO: borra datos)
docker-compose down -v
```

## Backup Rápido

```bash
# Backup de base de datos
docker exec veridico-postgres pg_dump -U veridico_user veridico_db > backup_$(date +%Y%m%d).sql

# Restaurar backup
docker exec -i veridico-postgres psql -U veridico_user veridico_db < backup_20240315.sql
```

## Solución de Problemas

### El contenedor no inicia

```bash
# Ver logs
docker-compose logs veridico-app

# Verificar PostgreSQL
docker-compose logs postgres
```

### Error de conexión a base de datos

1. Verificar que PostgreSQL está running:
   ```bash
   docker-compose ps
   ```

2. Verificar health check:
   ```bash
   docker inspect veridico-postgres | grep -A 5 Health
   ```

### Error de certificado

Si ves errores relacionados con el keystore:

1. Verifica que el archivo existe:
   ```bash
   ls -la src/main/resources/certificates/keystore.p12
   ```

2. Verifica la contraseña en `.env`

3. Regenera el certificado si es necesario (ver paso 2)

## Próximos Pasos

1. **Leer documentación completa**: [README.md](README.md)
2. **Revisar cumplimiento normativo**: [CUMPLIMIENTO_NORMATIVO.md](CUMPLIMIENTO_NORMATIVO.md)
3. **Configurar certificado real**: Para producción
4. **Configurar almacenamiento WORM**: Para cumplimiento real
5. **Implementar archivos pendientes**: Ver lista en README.md

## Soporte

Si tienes problemas:
1. Revisa los logs: `docker-compose logs -f`
2. Consulta el README completo
3. Contacta: soporte@tuempresa.com

---

**¡Listo!** Ya tienes Veridico funcionando en modo desarrollo.

⚠️ **Recuerda**: Este setup es para desarrollo. Para producción necesitas:
- Certificado digital cualificado
- Almacenamiento WORM real
- Configuración de seguridad
- Backups automatizados
- Monitoreo
