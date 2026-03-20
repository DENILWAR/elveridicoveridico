# Checklist de Auditoría de Hacienda

Este documento te ayudará a verificar que el sistema cumple con todos los requisitos antes de una auditoría de la AEAT.

---

## PARTE 1: DOCUMENTACIÓN LEGAL

### 1.1 Identificación del Software

- [ ] Software registrado con nombre único
- [ ] Versión claramente identificada
- [ ] NIF del desarrollador configurado
- [ ] Nombre del desarrollador configurado
- [ ] ID de software único asignado
- [ ] ID de instalación único por despliegue

**Verificar en**: `application.yml` sección `veridico.software`

**Evidencia requerida**:
```yaml
veridico:
  software:
    name: "Veridico Facturación"
    version: "1.0.0"
    developer-nif: "B12345678"  # ⚠️ DEBE SER REAL
    developer-name: "Tu Empresa S.L."  # ⚠️ DEBE SER REAL
    software-id: "VERIDICO-001"
    installation-id: "${INSTALLATION_ID}"
```

### 1.2 Declaración de Conformidad

- [ ] Documento CUMPLIMIENTO_NORMATIVO.md completado
- [ ] Firma del responsable legal incluida
- [ ] Fecha de declaración actualizada
- [ ] Datos del desarrollador correctos

**Archivo**: `CUMPLIMIENTO_NORMATIVO.md` - Sección 12

---

## PARTE 2: INTEGRIDAD DE REGISTROS

### 2.1 Cadena Hash (Blockchain-like)

- [ ] Cada registro tiene hash SHA-256
- [ ] Cada registro enlaza con el anterior (N-1)
- [ ] Primer registro usa hash génesis correcto
- [ ] Secuencia numérica continua sin saltos
- [ ] Algoritmo de hash documentado

**Verificar con SQL**:
```sql
-- Ver toda la cadena
SELECT
    chain_sequence_number,
    invoice_number,
    LEFT(chain_current_hash, 16) as current,
    LEFT(chain_previous_hash, 16) as previous,
    record_timestamp
FROM billing_records
ORDER BY chain_sequence_number;

-- Verificar continuidad
SELECT
    a.chain_sequence_number,
    a.chain_current_hash,
    b.chain_previous_hash,
    CASE
        WHEN a.chain_current_hash = b.chain_previous_hash THEN 'OK'
        ELSE 'ERROR'
    END as link_status
FROM billing_records a
JOIN billing_records b ON b.chain_sequence_number = a.chain_sequence_number + 1
ORDER BY a.chain_sequence_number;
```

**Verificar con API**:
```bash
curl http://localhost:8080/api/billing-records/verify-chain
```

**Resultado esperado**:
```json
{
  "valid": true,
  "totalRecords": N,
  "message": "Chain integrity verified successfully"
}
```

### 2.2 Inmutabilidad de Base de Datos

- [ ] Triggers activos que previenen UPDATE
- [ ] Triggers activos que previenen DELETE
- [ ] Aplicados a tabla billing_records
- [ ] Aplicados a tabla audit_events

**Verificar**:
```sql
-- Ver triggers
SELECT
    trigger_name,
    event_manipulation,
    event_object_table,
    action_timing
FROM information_schema.triggers
WHERE trigger_schema = 'public'
ORDER BY event_object_table;

-- Intentar modificar (debe fallar)
UPDATE billing_records SET total_amount = 999.99 WHERE id = (SELECT id FROM billing_records LIMIT 1);
-- Esperado: ERROR: Los registros de facturación son INMUTABLES

-- Intentar eliminar (debe fallar)
DELETE FROM billing_records WHERE id = (SELECT id FROM billing_records LIMIT 1);
-- Esperado: ERROR: Los registros de facturación son INMUTABLES
```

---

## PARTE 3: TRAZABILIDAD

### 3.1 Eventos de Auditoría

- [ ] Todos los eventos capturados (CREATE, SIGN, etc.)
- [ ] Usuario identificado en cada evento
- [ ] Timestamp preciso de cada evento
- [ ] IP y User-Agent registrados
- [ ] Metadatos relevantes guardados
- [ ] Eventos son inmutables

**Verificar**:
```sql
-- Ver eventos de una factura
SELECT
    event_type,
    timestamp,
    user_id,
    result,
    description
FROM audit_events
WHERE entity_id = 'ID_FACTURA'
ORDER BY timestamp;

-- Ver todos los tipos de eventos registrados
SELECT
    event_type,
    COUNT(*) as count,
    MIN(timestamp) as first_occurrence,
    MAX(timestamp) as last_occurrence
FROM audit_events
GROUP BY event_type
ORDER BY count DESC;
```

### 3.2 Rastreo Completo de Factura

Para cada factura debe existir:

- [ ] Evento CREATE al crearla
- [ ] Evento SIGN al firmarla
- [ ] Registro en billing_records
- [ ] Si rectificada: evento RECTIFY + nueva factura
- [ ] Si anulada: evento CANCEL
- [ ] Si exportada: evento EXPORT

**Verificar ciclo de vida**:
```sql
SELECT
    i.full_number,
    i.status,
    i.created_at,
    br.chain_sequence_number,
    br.digital_signature IS NOT NULL as is_signed,
    (SELECT COUNT(*) FROM audit_events WHERE entity_id = i.id) as audit_events_count
FROM invoices i
LEFT JOIN billing_records br ON br.invoice_id = i.id
WHERE i.id = 'ID_FACTURA';
```

---

## PARTE 4: CONSERVACIÓN Y ACCESIBILIDAD

### 4.1 Política de Retención

- [ ] Cada registro tiene RetentionPolicy
- [ ] Período mínimo: 4 años (o 6 según caso)
- [ ] Fecha de inicio correcta
- [ ] Fecha de fin calculada correctamente
- [ ] Base legal documentada

**Verificar**:
```sql
SELECT
    br.invoice_number,
    br.record_timestamp,
    rp.retention_start_date,
    rp.retention_end_date,
    rp.retention_period_years,
    rp.status,
    rp.locked,
    CASE
        WHEN rp.retention_end_date > CURRENT_TIMESTAMP THEN 'VIGENTE'
        ELSE 'EXPIRADO'
    END as retention_status
FROM billing_records br
JOIN retention_policies rp ON rp.billing_record_id = br.id
ORDER BY br.record_timestamp DESC
LIMIT 10;
```

### 4.2 Almacenamiento Inmutable

- [ ] Directorio WORM configurado
- [ ] Permisos solo lectura después de escritura
- [ ] Archivos guardados correctamente
- [ ] Checksums verificables
- [ ] Backup redundante configurado

**Verificar en servidor**:
```bash
# Ver archivos almacenados
ls -lah /var/veridico/immutable/

# Verificar permisos (deben ser r-- o similar)
stat /var/veridico/immutable/2024/01/record-001.json

# Intentar modificar (debe fallar)
echo "test" >> /var/veridico/immutable/2024/01/record-001.json
# Esperado: Permission denied

# Ver backups
ls -lah /var/veridico/backup/
```

### 4.3 Accesibilidad de Registros

- [ ] Registros recuperables en segundos
- [ ] Formato legible (JSON/XML)
- [ ] Exportación masiva disponible
- [ ] Búsqueda por período funcional
- [ ] Búsqueda por NIF funcional

**Probar exportación**:
```bash
# Exportar registros de un período
curl -X POST http://localhost:8080/api/audit/export \
  -H "Content-Type: application/json" \
  -d '{
    "dateFrom": "2024-01-01T00:00:00Z",
    "dateTo": "2024-12-31T23:59:59Z"
  }' \
  --output audit_export.zip

# Verificar contenido del ZIP
unzip -l audit_export.zip
```

---

## PARTE 5: FIRMA DIGITAL

### 5.1 Certificado Digital

- [ ] Certificado cualificado instalado
- [ ] Emisor reconocido por la UE
- [ ] Certificado válido (no expirado)
- [ ] Private key protegida con password
- [ ] Algoritmo: RSA 2048 bits mínimo
- [ ] Hash: SHA-256 mínimo

**Verificar certificado**:
```bash
# Ver detalles del certificado
keytool -list -v \
  -keystore src/main/resources/certificates/keystore.p12 \
  -storepass $KEYSTORE_PASSWORD

# Verificar que tiene:
# - Subject: Tu empresa
# - Issuer: Autoridad reconocida
# - Valid from/to: Fechas válidas
# - Signature algorithm: SHA256withRSA o superior
```

### 5.2 Firmas en Registros

- [ ] Todos los registros tienen firma
- [ ] Firma en formato Base64
- [ ] Firma verificable
- [ ] Estándar: XAdES o CAdES

**Verificar**:
```sql
SELECT
    invoice_number,
    digital_signature IS NOT NULL as has_signature,
    LENGTH(digital_signature) as signature_length,
    LEFT(digital_signature, 50) as signature_preview
FROM billing_records
ORDER BY chain_sequence_number DESC
LIMIT 5;

-- Todos deben tener has_signature = true
```

---

## PARTE 6: CÓDIGO QR

### 6.1 Generación de QR

- [ ] Todas las facturas tienen QR
- [ ] QR contiene datos mínimos obligatorios:
  - [ ] NIFs (emisor y receptor)
  - [ ] Número de factura
  - [ ] Fecha
  - [ ] Importe
  - [ ] Hash del registro
- [ ] QR verificable escaneando
- [ ] Formato estándar (ZXing compatible)

**Verificar**:
```sql
SELECT
    invoice_number,
    qr_payload IS NOT NULL as has_qr,
    LENGTH(qr_payload) as qr_length
FROM billing_records
WHERE qr_payload IS NOT NULL
LIMIT 5;
```

**Probar QR manualmente**:
1. Obtener QR de una factura en Base64
2. Convertir a imagen
3. Escanear con app móvil
4. Verificar que contiene los datos correctos

---

## PARTE 7: VALIDACIONES LEGALES

### 7.1 Campos Obligatorios (RD 1619/2012)

Verificar que todas las facturas tienen:

- [ ] Número y serie
- [ ] Fecha de emisión
- [ ] NIF emisor completo y válido
- [ ] Nombre emisor
- [ ] NIF receptor completo y válido
- [ ] Nombre receptor
- [ ] Descripción de operación
- [ ] Base imponible
- [ ] Tipo impositivo
- [ ] Cuota tributaria
- [ ] Total

**Verificar**:
```sql
SELECT
    full_number,
    CASE WHEN series IS NOT NULL THEN '✓' ELSE '✗' END as series_ok,
    CASE WHEN issuer_nif IS NOT NULL THEN '✓' ELSE '✗' END as issuer_nif_ok,
    CASE WHEN customer_nif IS NOT NULL THEN '✓' ELSE '✗' END as customer_nif_ok,
    CASE WHEN taxable_base > 0 THEN '✓' ELSE '✗' END as base_ok,
    CASE WHEN total_amount > 0 THEN '✓' ELSE '✗' END as total_ok
FROM invoices
WHERE status != 'BORRADOR'
LIMIT 10;
```

### 7.2 Coherencia de Importes

- [ ] Total = Base + Impuestos
- [ ] Base = Suma de líneas
- [ ] Impuestos calculados correctamente

**Verificar**:
```sql
SELECT
    i.full_number,
    i.taxable_base as base,
    i.total_tax as tax,
    i.total_amount as total,
    i.taxable_base + i.total_tax as calculated_total,
    CASE
        WHEN ABS((i.taxable_base + i.total_tax) - i.total_amount) < 0.01 THEN '✓'
        ELSE '✗ ERROR'
    END as coherence_check
FROM invoices i
WHERE status != 'BORRADOR'
HAVING ABS((i.taxable_base + i.total_tax) - i.total_amount) >= 0.01;

-- Debe devolver 0 filas (ningún error)
```

---

## PARTE 8: MODO VERIFACTU (Si Aplica)

### 8.1 Envío a AEAT

Si tienes modo VERIFACTU activado:

- [ ] Endpoint AEAT configurado
- [ ] Certificado AEAT instalado
- [ ] Registros enviados correctamente
- [ ] Respuestas AEAT guardadas
- [ ] Códigos de respuesta documentados

**Verificar**:
```sql
SELECT
    invoice_number,
    aeat_submission_date,
    aeat_response_code,
    aeat_submission_hash
FROM billing_records
WHERE aeat_submission_date IS NOT NULL
ORDER BY aeat_submission_date DESC
LIMIT 10;
```

---

## PARTE 9: PROTECCIÓN DE DATOS (GDPR)

### 9.1 Datos Personales

- [ ] Base legal para tratamiento documentada
- [ ] Consentimiento obtenido cuando aplica
- [ ] Derechos de acceso implementados
- [ ] Derecho de rectificación implementado
- [ ] Derecho de supresión (con excepciones legales)
- [ ] Política de privacidad disponible

### 9.2 Seguridad

- [ ] Acceso controlado por autenticación
- [ ] Logs de acceso a datos personales
- [ ] Cifrado en tránsito (HTTPS)
- [ ] Cifrado en reposo (base de datos)
- [ ] Backups cifrados

---

## PARTE 10: PREPARACIÓN PARA INSPECCIÓN

### 10.1 Documentos a Tener Listos

- [ ] Declaración de conformidad firmada
- [ ] Manual técnico del software
- [ ] Documentación de arquitectura
- [ ] Políticas de seguridad
- [ ] Logs de auditoría completos
- [ ] Certificados digitales válidos
- [ ] Contratos con proveedores TSA (si aplica)

### 10.2 Demostraciones que Hacienda Puede Pedir

1. **Verificación de cadena**:
   ```bash
   curl http://localhost:8080/api/billing-records/verify-chain
   ```

2. **Exportación de período**:
   ```bash
   curl -X POST http://localhost:8080/api/audit/export \
     -d '{"dateFrom":"2024-01-01T00:00:00Z","dateTo":"2024-12-31T23:59:59Z"}'
   ```

3. **Intentar modificar registro** (debe fallar):
   ```sql
   UPDATE billing_records SET total_amount = 999 WHERE chain_sequence_number = 1;
   ```

4. **Buscar factura por NIF**:
   ```sql
   SELECT * FROM invoices WHERE customer_nif = 'B12345678';
   ```

5. **Ver historial completo de factura**:
   ```sql
   SELECT * FROM audit_events WHERE entity_id = 'ID_FACTURA' ORDER BY timestamp;
   ```

---

## CHECKLIST FINAL ANTES DE AUDITORÍA

### Crítico ⚠️
- [ ] Cadena hash íntegra (sin roturas)
- [ ] Todos los registros firmados
- [ ] Inmutabilidad verificada (triggers funcionando)
- [ ] Certificados válidos
- [ ] Identificación del software correcta
- [ ] Período de conservación cumplido

### Importante 📋
- [ ] Auditoría completa de eventos
- [ ] QR en todas las facturas
- [ ] Exportación funcional
- [ ] Backups disponibles
- [ ] Documentación actualizada

### Recomendado ✨
- [ ] Tests de integridad pasados
- [ ] Performance adecuada
- [ ] Monitoreo activo
- [ ] Plan de contingencia

---

## Script de Verificación Automática

Guarda este script como `verify_compliance.sh`:

```bash
#!/bin/bash
echo "=== VERIFICACIÓN DE CUMPLIMIENTO VERIDICO ==="
echo ""

echo "1. Verificando cadena de integridad..."
curl -s http://localhost:8080/api/billing-records/verify-chain | jq '.'

echo ""
echo "2. Contando registros..."
docker exec veridico-postgres psql -U veridico_user -d veridico_db -c \
  "SELECT
    (SELECT COUNT(*) FROM invoices) as facturas,
    (SELECT COUNT(*) FROM billing_records) as registros,
    (SELECT COUNT(*) FROM audit_events) as eventos;"

echo ""
echo "3. Verificando triggers de inmutabilidad..."
docker exec veridico-postgres psql -U veridico_user -d veridico_db -c \
  "SELECT trigger_name, event_object_table FROM information_schema.triggers
   WHERE trigger_schema='public' AND trigger_name LIKE 'trigger_prevent%';"

echo ""
echo "4. Verificando retención legal..."
docker exec veridico-postgres psql -U veridico_user -d veridico_db -c \
  "SELECT status, COUNT(*) FROM retention_policies GROUP BY status;"

echo ""
echo "=== VERIFICACIÓN COMPLETADA ==="
```

Ejecutar:
```bash
chmod +x verify_compliance.sh
./verify_compliance.sh
```

---

**Este checklist debe usarse periódicamente y especialmente antes de auditorías de la AEAT.**
