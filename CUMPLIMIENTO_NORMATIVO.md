# DECLARACIÓN DE CUMPLIMIENTO NORMATIVO

## VERIDICO - Sistema de Facturación Homologado

**Versión:** 1.0.0
**Fecha:** 06/01/2026
**Desarrollador:** [TU EMPRESA S.L.]
**NIF Desarrollador:** [B12345678]

---

## 1. FUNDAMENTO LEGAL

Este software de facturación ha sido diseñado y desarrollado para cumplir íntegramente con la normativa española vigente en materia de sistemas informáticos de facturación:

### 1.1 Normativa Principal

- **Ley 58/2003, General Tributaria (LGT)** - Art. 29.2.j) modificado por Ley 11/2021
- **Real Decreto 1007/2023, de 5 de diciembre** - Reglamento de los requisitos de los sistemas y programas informáticos de facturación
- **Orden HAC/1177/2024, de 30 de octubre** - Desarrollo técnico del RD 1007/2023
- **Real Decreto 254/2025** - Modificación de plazos y aspectos técnicos
- **Real Decreto 1619/2012** - Reglamento de obligaciones de facturación

### 1.2 Normativa Complementaria

- **Reglamento (UE) 2016/679 (GDPR)** - Protección de datos
- **Ley Orgánica 3/2018 (LOPDGDD)** - Protección de datos española
- **Reglamento eIDAS** - Firma electrónica
- **RFC 3161** - Sellado temporal

---

## 2. REQUISITOS CUMPLIDOS

### 2.1 Integridad de Registros ✅

El sistema garantiza la integridad mediante:

- **Cadena hash SHA-256**: Cada registro de facturación contiene el hash del registro anterior, creando una cadena inmutable tipo blockchain
- **Triggers de base de datos**: Impiden modificación o eliminación de registros de facturación
- **Firma digital**: Cada registro es firmado digitalmente (XAdES/CAdES)
- **Sellado temporal**: Marca de tiempo verificable de cada operación

**Implementación:**
- Clase: `ChainingService.java` (líneas de encadenamiento)
- Tabla: `billing_records` (con triggers de inmutabilidad)
- Hash algorithm: SHA-256 (estándar requerido)

### 2.2 Trazabilidad Completa ✅

El sistema registra de forma inmutable:

- **Eventos de auditoría**: Toda acción sobre facturas queda registrada
- **Información de usuario**: Quién, cuándo, desde dónde
- **Trail completo**: Desde creación hasta archivo/bloqueo
- **Metadatos**: Estados anteriores y posteriores de cada cambio

**Implementación:**
- Tabla: `audit_events` (inmutable)
- Servicio: `AuditTrailService.java`
- Eventos: CREATE, SIGN, SEND, RECTIFY, CANCEL, EXPORT, ACCESS, LOCK

### 2.3 Conservación y Accesibilidad ✅

- **Período mínimo**: 4 años (configurable hasta 6)
- **Almacenamiento inmutable**: WORM (Write Once, Read Many)
- **Política de retención**: Automática según `RetentionPolicy`
- **Bloqueo legal**: Impide eliminación durante período obligatorio
- **Backup**: Sistema de respaldo inmutable

**Implementación:**
- Tabla: `retention_policies`
- Servicio: `RetentionService.java`
- Storage: `/var/veridico/immutable` (configuración WORM requerida en producción)

### 2.4 Inalterabilidad ✅

**Mecanismos implementados:**

1. **Base de datos**: Triggers que previenen UPDATE/DELETE
2. **Cadena hash**: Cualquier alteración rompe la cadena
3. **Firma digital**: Protección criptográfica
4. **Sellado temporal**: Prueba de existencia en momento concreto
5. **Verificación**: Método `verifyChainIntegrity()` para auditorías

**Implementación:**
- SQL: Funciones `prevent_billing_record_update/delete()`
- Método: `ChainingService.verifyChainIntegrity()`

### 2.5 Identificación del Software ✅

Cada registro incluye:

- Nombre del software: "Veridico Facturación"
- Versión exacta: v1.0.0
- NIF del desarrollador: [CONFIGURAR]
- ID de software: VERIDICO-001
- ID de instalación: Único por despliegue

**Implementación:**
- Clase: `SoftwareFingerprint.java`
- Configuración: `application.yml` (sección `veridico.software`)

### 2.6 Código QR de Verificación ✅

Cada factura incluye QR con:

- NIFs (emisor y receptor)
- Número de factura
- Fecha de emisión
- Importe total
- Hash SHA-256 del registro
- URL de verificación (opcional)

**Implementación:**
- Clase: `QrPayload.java`
- Servicio: `QrPayloadBuilder.java`
- Generador: `QrGeneratorAdapter.java` (ZXing)
- Formato: Según especificaciones de la Orden HAC/1177/2024

---

## 3. MODOS DE CUMPLIMIENTO

### 3.1 Modo VERIFACTU (Envío a AEAT)

**Estado actual**: Implementado pero DESACTIVADO por defecto

**Características:**
- Envío automático de registros a la AEAT
- Endpoint: Sistema Verifactu de la AEAT
- Certificado digital requerido
- Confirmación de recepción

**Activación:**
```yaml
veridico:
  compliance:
    mode: VERIFACTU
  aeat:
    verifactu:
      enabled: true
```

**Implementación:**
- Cliente: `VerifactuClient.java`
- Mapper: `VerifactuMapper.java`

### 3.2 Modo NO VERIFACTU (Custodia Propia) ✅ ACTIVO

**Estado actual**: ACTIVO por defecto

**Características:**
- Custodia local de registros
- Almacenamiento inmutable obligatorio
- Disponibilidad bajo requerimiento
- Responsabilidad total de conservación

**Configuración actual:**
```yaml
veridico:
  compliance:
    mode: NO_VERIFACTU
```

---

## 4. ARQUITECTURA DE SEGURIDAD

### 4.1 Firma Digital

**Estándar**: XAdES (XML Advanced Electronic Signatures)

**Implementación:**
- Interfaz: `SignatureProvider.java`
- Adaptador: `XadesSignatureAdapter.java`
- Certificado: PKCS#12 (configurar ruta en `application.yml`)

**Requisitos de certificado:**
- Firma electrónica avanzada o cualificada
- Emitido por autoridad reconocida
- Válido durante período de facturación

### 4.2 Sellado Temporal

**Opciones implementadas:**

1. **SYSTEM**: Timestamp del sistema (por defecto)
2. **RFC3161**: Autoridad de sellado temporal externa

**Configuración:**
```yaml
veridico:
  timestamp:
    enabled: true
    provider: SYSTEM  # o RFC3161
    tsa-url: "https://tsa.example.com"  # Si RFC3161
```

### 4.3 Hash Criptográfico

**Algoritmo**: SHA-256 (obligatorio según normativa)

**Implementación:**
- Interfaz: `HashProvider.java`
- Adaptador: `HashProviderSHA256.java`
- Uso: Apache Commons Codec

---

## 5. CICLO DE VIDA DE FACTURAS

### Estados Legales

1. **BORRADOR**: Factura en edición, no firmada
2. **FIRMADA**: Registro inmutable creado, firmada digitalmente
3. **ENVIADA**: Enviada a AEAT (solo modo Verifactu)
4. **RECTIFICADA**: Factura corregida mediante rectificativa
5. **ANULADA**: Anulación formal registrada
6. **BLOQUEADA**: Conservación legal, no permite operaciones

### Transiciones Permitidas

```
BORRADOR → FIRMADA → ENVIADA
         ↓
         RECTIFICADA / ANULADA
         ↓
         BLOQUEADA
```

**Implementación:**
- Enum: `InvoiceStatus.java`
- Servicio: `InvoiceLifecycleService.java`
- Validación: `Invoice.canBeModified()`, `canBeRectified()`, etc.

---

## 6. VALIDACIONES LEGALES

### 6.1 Campos Obligatorios (RD 1619/2012)

✅ Número y serie de factura
✅ Fecha de emisión
✅ NIF emisor y receptor
✅ Nombre y apellidos/razón social
✅ Descripción de operación
✅ Base imponible
✅ Tipo impositivo aplicado
✅ Cuota tributaria
✅ Importe total

**Implementación:**
- Servicio: `ValidationService.java`
- Método: `validateInvoice()`

### 6.2 Formato de NIFs

Validación de formatos españoles:
- **NIF**: 8 dígitos + letra
- **CIF**: Letra + 7 dígitos + dígito/letra
- **NIE**: X/Y/Z + 7 dígitos + letra

**Implementación:**
- Método: `ValidationService.isValidNif()`
- Regex patterns incluidos

---

## 7. EXPORTACIÓN Y AUDITORÍA

### 7.1 Paquetes de Auditoría

El sistema puede generar paquetes de auditoría que incluyen:

- Registros de facturación en formato XML
- Eventos de auditoría completos
- Firmas digitales verificables
- Informe resumen legible
- Hash de verificación del paquete

**Implementación:**
- Use case: `GenerateAuditPackageService.java`
- Assembler: `AuditPackageAssembler.java`
- Formato: ZIP firmado con XML según especificaciones AEAT

### 7.2 Verificación de Integridad

Método público para verificar la cadena completa:

```java
boolean isValid = chainingService.verifyChainIntegrity();
```

Verifica:
- Encadenamiento correcto de hashes
- Coherencia de secuencia
- Ausencia de alteraciones

---

## 8. PLAZOS DE ADAPTACIÓN

### 8.1 Para Desarrolladores ❌ VENCIDO

**Fecha límite**: 29 de julio de 2025
**Estado**: Software listo para comercialización

### 8.2 Para Usuarios

**Empresas (Impuesto Sociedades)**: 1 de enero de 2026
**Autónomos y otros**: 1 de julio de 2026

---

## 9. RESPONSABILIDADES LEGALES

### 9.1 Del Desarrollador

✅ Garantizar que el software cumple con todos los requisitos
✅ Proporcionar documentación técnica completa
✅ Actualizar ante cambios normativos
✅ Soporte técnico durante período de uso
✅ Declaración responsable de conformidad

### 9.2 Del Usuario

⚠️ Configurar correctamente el software
⚠️ Custodiar los certificados digitales
⚠️ Mantener backups inmutables
⚠️ Conservar registros durante período legal
⚠️ Proporcionar registros bajo requerimiento de AEAT

---

## 10. CONFIGURACIÓN OBLIGATORIA

### Antes de Poner en Producción

1. **Identificación del software** (`application.yml`):
   ```yaml
   veridico:
     software:
       developer-nif: "B12345678"  # ❗ CAMBIAR
       developer-name: "Tu Empresa S.L."  # ❗ CAMBIAR
   ```

2. **Certificado de firma**:
   - Obtener certificado cualificado
   - Colocar en `src/main/resources/certificates/keystore.p12`
   - Configurar password en variable de entorno

3. **Almacenamiento WORM**:
   - Configurar volumen con protección de escritura
   - En producción, usar hardware/software WORM real

4. **Backup inmutable**:
   - Configurar backup automático
   - Almacenamiento redundante

---

## 11. SANCIONES POR INCUMPLIMIENTO

Según LGT, el incumplimiento puede constituir infracción tributaria grave:

- **Multas**: Desde 150€ hasta 6.000€ por cada dato/registro
- **Agravantes**: Si se demuestra intención de fraude
- **Responsabilidad**: Tanto del usuario como del proveedor de software no conforme

**⚠️ ADVERTENCIA**: Este software debe configurarse y usarse correctamente para garantizar el cumplimiento. El mero uso del software no exime de responsabilidad si no se siguen las directrices.

---

## 12. DECLARACIÓN RESPONSABLE

El desarrollador declara que el software "Veridico Facturación" versión 1.0.0:

✅ Cumple con los requisitos del RD 1007/2023
✅ Cumple con las especificaciones de la Orden HAC/1177/2024
✅ Garantiza integridad, trazabilidad y conservación
✅ Implementa medidas de inalterabilidad
✅ Permite auditoría completa por parte de la AEAT
✅ Protege datos personales según GDPR

**Firma del Desarrollador**:
_______________________________
Nombre: [COMPLETAR]
NIF: [COMPLETAR]
Fecha: 06/01/2026

---

## 13. CONTACTO Y SOPORTE

**Desarrollador**: [TU EMPRESA]
**Email**: soporte@tuempresa.com
**Teléfono**: +34 XXX XXX XXX
**Web**: https://www.tuempresa.com

**Documentación técnica**: Ver `README.md` y `/docs`
**Código fuente**: Arquitectura hexagonal en `/src`

---

## 14. CONTROL DE VERSIONES

| Versión | Fecha | Cambios | Normativa |
|---------|-------|---------|-----------|
| 1.0.0 | 06/01/2026 | Versión inicial conforme | RD 1007/2023, Orden HAC/1177/2024 |

---

**IMPORTANTE**: Este documento debe conservarse junto con el software y estar disponible para inspección por parte de la AEAT en cualquier momento.
