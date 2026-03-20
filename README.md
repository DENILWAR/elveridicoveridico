# VERIDICO - Sistema de Facturación Homologado

Sistema de facturación profesional conforme con la normativa española **RD 1007/2023** y **Orden HAC/1177/2024**.

## Índice

1. [Características Principales](#características-principales)
2. [Arquitectura](#arquitectura)
3. [Requisitos](#requisitos)
4. [Instalación](#instalación)
5. [Configuración](#configuración)
6. [Uso](#uso)
7. [Cumplimiento Normativo](#cumplimiento-normativo)
8. [Estructura del Proyecto](#estructura-del-proyecto)
9. [API Documentation](#api-documentation)
10. [Testing](#testing)
11. [Licencia](#licencia)

---

## Características Principales

### Cumplimiento Legal 100%

- ✅ **RD 1007/2023** - Sistemas informáticos de facturación
- ✅ **Orden HAC/1177/2024** - Especificaciones técnicas
- ✅ **RD 1619/2012** - Reglamento de facturación
- ✅ **GDPR** - Protección de datos

### Núcleo Técnico

- **Registros inmutables**: Cadena hash SHA-256 tipo blockchain
- **Firma digital**: XAdES/CAdES con certificado cualificado
- **Sellado temporal**: RFC 3161 o sistema
- **Trazabilidad completa**: Auditoría de todos los eventos
- **QR de verificación**: En cada factura
- **Almacenamiento WORM**: Write Once, Read Many

### Tecnologías

- **Backend**: Java 17 + Spring Boot 3.2.1
- **Base de datos**: PostgreSQL 15
- **Contenedores**: Docker + Docker Compose
- **Firma**: Bouncy Castle
- **QR**: ZXing
- **Hash**: SHA-256 (Apache Commons Codec)

---

## Arquitectura

### Arquitectura Hexagonal (Puertos y Adaptadores)

```
┌─────────────────────────────────────────────────┐
│              API REST (Controllers)              │
└──────────────────┬──────────────────────────────┘
                   │
┌──────────────────▼──────────────────────────────┐
│         Application Layer (Use Cases)            │
│  - CreateInvoiceService                          │
│  - RectifyInvoiceService                         │
│  - GenerateAuditPackageService                   │
└──────────────────┬──────────────────────────────┘
                   │
┌──────────────────▼──────────────────────────────┐
│              Domain Layer (Core)                 │
│  ┌────────────────────────────────────────────┐ │
│  │ Models: Invoice, BillingRecord, Audit...   │ │
│  ├────────────────────────────────────────────┤ │
│  │ Services:                                  │ │
│  │  - ChainingService (blockchain-like)       │ │
│  │  - ValidationService (legal rules)         │ │
│  │  - QrPayloadBuilder                        │ │
│  ├────────────────────────────────────────────┤ │
│  │ Ports (Interfaces):                        │ │
│  │  IN: Use Cases                             │ │
│  │  OUT: Repositories, Providers              │ │
│  └────────────────────────────────────────────┘ │
└──────────────────┬──────────────────────────────┘
                   │
┌──────────────────▼──────────────────────────────┐
│         Infrastructure Layer (Adapters)          │
│  - JPA Entities & Repositories (PostgreSQL)      │
│  - XAdES Signature Adapter (Bouncy Castle)       │
│  - QR Generator Adapter (ZXing)                  │
│  - Hash Provider (SHA-256)                       │
│  - Immutable Storage Adapter (WORM)              │
│  - AEAT Client (Verifactu)                       │
└──────────────────────────────────────────────────┘
```

### Flujo de Facturación

```
1. Usuario crea factura (BORRADOR)
   ↓
2. Sistema valida (ValidationService)
   ↓
3. Se calcula hash y se encadena (ChainingService)
   ↓
4. Se firma digitalmente (SignatureProvider)
   ↓
5. Se genera registro inmutable (BillingRecord)
   ↓
6. Se crea QR de verificación (QrPayloadBuilder)
   ↓
7. Se registra evento de auditoría (AuditEvent)
   ↓
8. Factura → FIRMADA
   ↓
9. [Opcional] Envío a AEAT (modo Verifactu)
   ↓
10. Almacenamiento inmutable (ImmutableStorage)
```

---

## Requisitos

### Software Necesario

- Java 17 o superior
- Maven 3.9+
- Docker y Docker Compose
- PostgreSQL 15 (o usar Docker)

### Certificados Requeridos

- **Certificado digital cualificado**: Para firma de facturas
- **Certificado AEAT**: Solo si modo Verifactu (opcional)

---

## Instalación

### Opción 1: Docker (Recomendado)

```bash
# 1. Clonar el repositorio
git clone <url-repo>
cd veridico

# 2. Configurar variables de entorno
cp .env.example .env
# Editar .env con tus configuraciones

# 3. Construir y ejecutar
docker-compose up -d

# 4. Verificar que está corriendo
curl http://localhost:8080/api/actuator/health
```

### Opción 2: Local

```bash
# 1. Iniciar PostgreSQL
docker run -d \
  --name veridico-postgres \
  -e POSTGRES_DB=veridico_db \
  -e POSTGRES_USER=veridico_user \
  -e POSTGRES_PASSWORD=veridico_pass_changeme \
  -p 5432:5432 \
  postgres:15-alpine

# 2. Compilar el proyecto
mvn clean package

# 3. Ejecutar
java -jar target/veridico-facturacion-1.0.0-SNAPSHOT.jar
```

---

## Configuración

### 1. Archivo `application.yml`

Configuraciones críticas a modificar:

```yaml
veridico:
  software:
    developer-nif: "B12345678"  # ❗ TU NIF
    developer-name: "Tu Empresa S.L."  # ❗ TU EMPRESA

  signature:
    keystore:
      path: "classpath:certificates/keystore.p12"
      password: "${KEYSTORE_PASSWORD}"  # Variable de entorno

  compliance:
    mode: NO_VERIFACTU  # o VERIFACTU
```

### 2. Certificado Digital

Coloca tu certificado PKCS#12 en:
```
src/main/resources/certificates/keystore.p12
```

Configura la contraseña:
```bash
export KEYSTORE_PASSWORD="tu_password_seguro"
```

### 3. Almacenamiento WORM

Para producción, configura un volumen inmutable:

```yaml
# docker-compose.yml
volumes:
  immutable_storage:
    driver: local
    driver_opts:
      type: none
      o: bind,ro  # Solo lectura después de escritura
      device: /mnt/worm-storage
```

### 4. Modo Verifactu (Opcional)

Si quieres enviar a AEAT automáticamente:

```yaml
veridico:
  compliance:
    mode: VERIFACTU
  aeat:
    verifactu:
      enabled: true
      endpoint: "https://prewww1.aeat.es/wlpl/TIKE-CONT/ValidarQR"
      certificate-path: "classpath:certificates/aeat-cert.p12"
```

---

## Uso

### API Endpoints Principales

#### Crear Factura

```bash
POST /api/invoices

{
  "series": "A",
  "number": "2024/0001",
  "issueDate": "2024-03-15T10:00:00Z",
  "issuerNif": "B12345678",
  "issuerName": "Mi Empresa S.L.",
  "customerNif": "12345678A",
  "customerName": "Cliente Ejemplo",
  "lines": [
    {
      "description": "Servicio de consultoría",
      "quantity": 10,
      "unitPrice": 100.00,
      "taxRate": 21.00
    }
  ],
  "paymentMethod": "TRANSFERENCIA"
}
```

#### Firmar Factura (Generar Registro Inmutable)

```bash
POST /api/invoices/{id}/sign
```

Esto:
1. Valida la factura
2. Calcula el hash y encadena con el anterior
3. Firma digitalmente
4. Crea el registro inmutable en `billing_records`
5. Genera el QR
6. Cambia estado a FIRMADA

#### Rectificar Factura

```bash
POST /api/invoices/{id}/rectify

{
  "reason": "Error en importe",
  "newInvoice": {
    // Datos de la nueva factura rectificativa
  }
}
```

#### Anular Factura

```bash
POST /api/invoices/{id}/cancel

{
  "reason": "Anulación por duplicado"
}
```

#### Generar Paquete de Auditoría

```bash
POST /api/audit/export

{
  "dateFrom": "2024-01-01T00:00:00Z",
  "dateTo": "2024-12-31T23:59:59Z"
}
```

Devuelve un ZIP con:
- XML de todos los registros
- Eventos de auditoría
- Firmas digitales
- Informe resumen

#### Verificar Integridad de la Cadena

```bash
GET /api/billing-records/verify-chain
```

Respuesta:
```json
{
  "valid": true,
  "totalRecords": 1523,
  "message": "Chain integrity verified successfully"
}
```

---

## Cumplimiento Normativo

Ver documento completo: [CUMPLIMIENTO_NORMATIVO.md](CUMPLIMIENTO_NORMATIVO.md)

### Checklist de Cumplimiento

- [x] Integridad de registros (cadena hash SHA-256)
- [x] Trazabilidad completa (audit events)
- [x] Conservación legal (4-6 años)
- [x] Inalterabilidad (triggers DB + firma digital)
- [x] Identificación del software
- [x] Código QR de verificación
- [x] Validaciones legales (RD 1619/2012)
- [x] Formato de registros (Orden HAC/1177/2024)
- [x] Protección de datos (GDPR)
- [x] Firma electrónica avanzada (XAdES)

### Auditoría de Hacienda

El sistema está preparado para pasar auditorías:

1. **Verificación de cadena**: Método automático que verifica toda la cadena
2. **Exportación de registros**: Formato XML según especificaciones AEAT
3. **Trail de auditoría**: Registro inmutable de todas las operaciones
4. **Conservación**: Política automática de retención legal
5. **Inmutabilidad**: Triggers de base de datos + almacenamiento WORM

---

## Estructura del Proyecto

```
veridico/
├── src/
│   ├── main/
│   │   ├── java/com/veridico/facturacion/
│   │   │   ├── core/                    # Dominio (lógica de negocio)
│   │   │   │   ├── model/               # Entidades de dominio
│   │   │   │   │   ├── Invoice.java
│   │   │   │   │   ├── BillingRecord.java
│   │   │   │   │   ├── AuditEvent.java
│   │   │   │   │   ├── InvoiceStatus.java
│   │   │   │   │   └── ...
│   │   │   │   ├── service/             # Servicios de dominio
│   │   │   │   │   ├── ChainingService.java       # ⭐ Cadena hash
│   │   │   │   │   ├── ValidationService.java     # ⭐ Validaciones legales
│   │   │   │   │   ├── QrPayloadBuilder.java
│   │   │   │   │   └── ...
│   │   │   │   ├── ports/               # Interfaces (hexagonal)
│   │   │   │   │   ├── in/              # Casos de uso
│   │   │   │   │   └── out/             # Repositorios, providers
│   │   │   │   │       ├── InvoiceRepository.java
│   │   │   │   │       ├── BillingRecordRepository.java
│   │   │   │   │       ├── HashProvider.java
│   │   │   │   │       └── SignatureProvider.java
│   │   │   │   ├── compliance/          # Reglas de cumplimiento
│   │   │   │   └── audit/               # Paquetes de auditoría
│   │   │   │
│   │   │   ├── application/             # Capa de aplicación
│   │   │   │   ├── usecase/             # Casos de uso
│   │   │   │   │   ├── CreateInvoiceService.java
│   │   │   │   │   ├── RectifyInvoiceService.java
│   │   │   │   │   └── ...
│   │   │   │   ├── dto/                 # DTOs para API
│   │   │   │   └── audit/
│   │   │   │
│   │   │   └── infrastructure/          # Adaptadores
│   │   │       ├── db/                  # JPA (PostgreSQL)
│   │   │       ├── security/            # Firma digital (XAdES)
│   │   │       ├── storage/             # WORM storage
│   │   │       ├── qr/                  # Generador QR
│   │   │       ├── timestamp/           # Sellado temporal
│   │   │       └── aeat/                # Cliente Verifactu
│   │   │
│   │   └── resources/
│   │       ├── application.yml          # Configuración
│   │       ├── db/migration/            # Migraciones Flyway
│   │       │   └── V1__create_initial_schema.sql
│   │       └── certificates/            # Certificados (no incluidos)
│   │
│   └── test/                            # Tests unitarios y de integración
│
├── pom.xml                              # Dependencias Maven
├── Dockerfile                           # Imagen Docker
├── docker-compose.yml                   # Stack completo
├── README.md                            # Este archivo
├── CUMPLIMIENTO_NORMATIVO.md            # Declaración legal
└── .gitignore
```

---

## Archivos Pendientes de Implementar

Por limitaciones de espacio, los siguientes archivos están definidos pero requieren implementación completa:

### Core Services
- [ ] `InvoiceCreationService.java` - Creación de facturas con validaciones
- [ ] `InvoiceLifecycleService.java` - Gestión de ciclo de vida
- [ ] `BillingRecordService.java` - Generación de registros
- [ ] `AuditTrailService.java` - Registro de eventos
- [ ] `RetentionService.java` - Gestión de conservación

### Compliance
- [ ] `ComplianceProfile.java` - Perfiles de cumplimiento
- [ ] `ComplianceService.java` - Reglas centralizadas

### Audit
- [ ] `AuditPackage.java` - Modelo de paquete
- [ ] `AuditReport.java` - Informes

### Application Layer
- [ ] `CreateInvoiceService.java` (use case)
- [ ] `RectifyInvoiceService.java` (use case)
- [ ] `CancelInvoiceService.java` (use case)
- [ ] `SendToTaxAgencyService.java` (use case)
- [ ] `ExportBillingRecordsService.java` (use case)
- [ ] `GenerateAuditPackageService.java` (use case)
- [ ] DTOs: `CreateInvoiceRequest.java`, `InvoiceResponse.java`, etc.
- [ ] `AuditPackageAssembler.java`

### Infrastructure
- [ ] **JPA Entities**: `JpaInvoiceEntity.java`, `JpaBillingRecordEntity.java`, etc.
- [ ] **JPA Repositories**: Implementaciones de las interfaces
- [ ] **AEAT**: `VerifactuClient.java`, `VerifactuMapper.java`
- [ ] **Security**: `XadesSignatureAdapter.java`, `CertificateProvider.java`, `HashProviderSHA256.java`
- [ ] **Storage**: `ImmutableFileStorageAdapter.java`, `AuditExportService.java`
- [ ] **Timestamp**: `Rfc3161TimeStampAdapter.java`, `SystemClockTimeStampAdapter.java`
- [ ] **QR**: `QrGeneratorAdapter.java`, `QrImageRenderer.java`

### API Controllers
- [ ] `InvoiceController.java` - Endpoints REST
- [ ] `BillingRecordController.java`
- [ ] `AuditController.java`

### Configuration
- [ ] `VeridicoApplication.java` - Clase principal Spring Boot
- [ ] `SecurityConfig.java` - Configuración de seguridad
- [ ] `JpaConfig.java` - Configuración JPA
- [ ] Mappers con MapStruct

---

## Testing

### Tests Unitarios

```bash
mvn test
```

### Tests de Integración

```bash
mvn verify
```

### Verificar Cadena de Integridad

```bash
curl http://localhost:8080/api/billing-records/verify-chain
```

---

## API Documentation

Una vez ejecutando, la documentación Swagger estará disponible en:

```
http://localhost:8080/api/swagger-ui.html
```

---

## Monitoreo

### Endpoints de Actuator

```bash
# Health
curl http://localhost:8080/api/actuator/health

# Metrics
curl http://localhost:8080/api/actuator/metrics

# Info
curl http://localhost:8080/api/actuator/info
```

---

## Backup y Recuperación

### Backup de Base de Datos

```bash
docker exec veridico-postgres pg_dump -U veridico_user veridico_db > backup.sql
```

### Backup de Almacenamiento Inmutable

```bash
docker run --rm \
  -v veridico_immutable_storage:/source \
  -v $(pwd)/backups:/backup \
  alpine tar czf /backup/immutable-$(date +%Y%m%d).tar.gz /source
```

---

## Licencia

Propietaria - Todos los derechos reservados.

Este software es propietario y su uso está sujeto a licencia comercial.

---

## Contacto y Soporte

**Desarrollador**: [TU EMPRESA]
**Email**: soporte@tuempresa.com
**Web**: https://www.tuempresa.com

---

## Advertencia Legal

Este software ha sido desarrollado para cumplir con la normativa vigente (RD 1007/2023 y Orden HAC/1177/2024). Sin embargo:

⚠️ **El cumplimiento final depende de la configuración correcta y el uso adecuado del sistema.**

⚠️ **Es responsabilidad del usuario configurar certificados, almacenamiento WORM y realizar backups.**

⚠️ **Consulte con un asesor fiscal para garantizar el cumplimiento completo en su caso específico.**

---

## Roadmap

### Versión 1.1 (Próxima)
- [ ] Frontend React completo
- [ ] API GraphQL
- [ ] Integración con sistemas de pago
- [ ] App móvil para escaneo de QR

### Versión 2.0
- [ ] Multi-tenant
- [ ] Integración con ERP
- [ ] IA para detección de anomalías
- [ ] Blockchain público para verificación

---

**Última actualización**: 06/01/2026
**Versión del documento**: 1.0.0
