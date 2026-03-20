# Ejemplos de Uso de la API

Este documento contiene ejemplos prácticos de cómo usar la API de Veridico.

---

## Configuración Inicial

### Variables de Entorno

```bash
export API_URL="http://localhost:8080/api"
export AUTH="admin:changeme"  # Cambiar en producción
```

---

## 1. GESTIÓN DE FACTURAS

### 1.1 Crear una Factura Simple

```bash
curl -X POST "${API_URL}/invoices" \
  -u "${AUTH}" \
  -H "Content-Type: application/json" \
  -d '{
    "series": "A",
    "number": "2024/0001",
    "issueDate": "2024-03-15T10:00:00Z",
    "operationDate": "2024-03-15T10:00:00Z",
    "issuerNif": "B12345678",
    "issuerName": "Mi Empresa S.L.",
    "issuerAddress": "Calle Mayor 1, 28001 Madrid",
    "customerNif": "12345678A",
    "customerName": "Juan Pérez García",
    "customerAddress": "Avenida Diagonal 100, 08019 Barcelona",
    "customerEmail": "juan.perez@example.com",
    "description": "Servicios de consultoría informática",
    "paymentMethod": "TRANSFERENCIA",
    "invoiceType": "ORDINARIA",
    "lines": [
      {
        "lineNumber": 1,
        "description": "Consultoría técnica",
        "quantity": 10,
        "unit": "horas",
        "unitPrice": 100.00,
        "discountRate": 0,
        "taxRate": 21.00
      }
    ]
  }' | jq '.'
```

**Respuesta esperada**:
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "fullNumber": "A/2024/0001",
  "status": "BORRADOR",
  "issuerNif": "B12345678",
  "customerNif": "12345678A",
  "taxableBase": 1000.00,
  "totalTax": 210.00,
  "totalAmount": 1210.00,
  "createdAt": "2024-03-15T10:05:23Z"
}
```

### 1.2 Crear Factura con Múltiples Líneas

```bash
curl -X POST "${API_URL}/invoices" \
  -u "${AUTH}" \
  -H "Content-Type: application/json" \
  -d '{
    "series": "B",
    "number": "2024/0001",
    "issueDate": "2024-03-15T11:00:00Z",
    "issuerNif": "B12345678",
    "issuerName": "Mi Empresa S.L.",
    "issuerAddress": "Calle Mayor 1, 28001 Madrid",
    "customerNif": "B87654321",
    "customerName": "Otra Empresa S.A.",
    "customerAddress": "Gran Vía 50, 28013 Madrid",
    "description": "Desarrollo de software",
    "paymentMethod": "TRANSFERENCIA",
    "invoiceType": "ORDINARIA",
    "lines": [
      {
        "lineNumber": 1,
        "description": "Análisis de requisitos",
        "quantity": 20,
        "unit": "horas",
        "unitPrice": 80.00,
        "discountRate": 10,
        "taxRate": 21.00
      },
      {
        "lineNumber": 2,
        "description": "Desarrollo backend",
        "quantity": 40,
        "unit": "horas",
        "unitPrice": 90.00,
        "discountRate": 0,
        "taxRate": 21.00
      },
      {
        "lineNumber": 3,
        "description": "Desarrollo frontend",
        "quantity": 30,
        "unit": "horas",
        "unitPrice": 85.00,
        "discountRate": 0,
        "taxRate": 21.00
      }
    ]
  }' | jq '.'
```

### 1.3 Consultar Factura por ID

```bash
INVOICE_ID="550e8400-e29b-41d4-a716-446655440000"

curl -X GET "${API_URL}/invoices/${INVOICE_ID}" \
  -u "${AUTH}" | jq '.'
```

### 1.4 Listar Facturas con Filtros

```bash
# Todas las facturas
curl -X GET "${API_URL}/invoices" \
  -u "${AUTH}" | jq '.'

# Por serie
curl -X GET "${API_URL}/invoices?series=A" \
  -u "${AUTH}" | jq '.'

# Por estado
curl -X GET "${API_URL}/invoices?status=FIRMADA" \
  -u "${AUTH}" | jq '.'

# Por rango de fechas
curl -X GET "${API_URL}/invoices?from=2024-01-01&to=2024-12-31" \
  -u "${AUTH}" | jq '.'

# Por NIF de cliente
curl -X GET "${API_URL}/invoices?customerNif=12345678A" \
  -u "${AUTH}" | jq '.'
```

---

## 2. FIRMA Y REGISTRO INMUTABLE

### 2.1 Firmar Factura (Crear Registro Inmutable)

```bash
INVOICE_ID="550e8400-e29b-41d4-a716-446655440000"

curl -X POST "${API_URL}/invoices/${INVOICE_ID}/sign" \
  -u "${AUTH}" | jq '.'
```

**¿Qué hace este endpoint?**
1. Valida la factura
2. Calcula el hash y lo encadena con el anterior
3. Firma digitalmente con XAdES
4. Genera el código QR
5. Crea el registro inmutable en `billing_records`
6. Cambia el estado a FIRMADA
7. Registra evento de auditoría

**Respuesta esperada**:
```json
{
  "invoiceId": "550e8400-e29b-41d4-a716-446655440000",
  "status": "FIRMADA",
  "billingRecordId": "660e8400-e29b-41d4-a716-446655440000",
  "chainSequenceNumber": 42,
  "currentHash": "a3f5d8...",
  "previousHash": "9e2c4b...",
  "qrCode": "data:image/png;base64,iVBOR...",
  "timestamp": "2024-03-15T10:10:00Z"
}
```

### 2.2 Obtener QR de Factura

```bash
INVOICE_ID="550e8400-e29b-41d4-a716-446655440000"

curl -X GET "${API_URL}/invoices/${INVOICE_ID}/qr" \
  -u "${AUTH}" \
  --output factura-qr.png
```

### 2.3 Obtener Registro de Facturación

```bash
INVOICE_ID="550e8400-e29b-41d4-a716-446655440000"

curl -X GET "${API_URL}/billing-records/by-invoice/${INVOICE_ID}" \
  -u "${AUTH}" | jq '.'
```

**Respuesta**:
```json
{
  "id": "660e8400-e29b-41d4-a716-446655440000",
  "recordType": "ALTA",
  "invoiceNumber": "A/2024/0001",
  "recordTimestamp": "2024-03-15T10:10:00Z",
  "chainInfo": {
    "currentHash": "a3f5d8e4c2b1a0f9...",
    "previousHash": "9e2c4b5f8d3a1e6c...",
    "sequenceNumber": 42,
    "hashAlgorithm": "SHA-256"
  },
  "digitalSignature": "MEYCIQDx7...",
  "qrPayload": "B12345678|12345678A|A/2024/0001|2024-03-15|1210.00|a3f5d8...",
  "locked": false
}
```

---

## 3. RECTIFICACIONES Y ANULACIONES

### 3.1 Rectificar Factura

```bash
ORIGINAL_INVOICE_ID="550e8400-e29b-41d4-a716-446655440000"

curl -X POST "${API_URL}/invoices/${ORIGINAL_INVOICE_ID}/rectify" \
  -u "${AUTH}" \
  -H "Content-Type: application/json" \
  -d '{
    "reason": "Error en importe de línea 1",
    "newInvoice": {
      "series": "A",
      "number": "2024/0001-R01",
      "issueDate": "2024-03-16T09:00:00Z",
      "issuerNif": "B12345678",
      "issuerName": "Mi Empresa S.L.",
      "issuerAddress": "Calle Mayor 1, 28001 Madrid",
      "customerNif": "12345678A",
      "customerName": "Juan Pérez García",
      "customerAddress": "Avenida Diagonal 100, 08019 Barcelona",
      "description": "RECTIFICACIÓN - Error en importe original",
      "paymentMethod": "TRANSFERENCIA",
      "invoiceType": "RECTIFICATIVA",
      "lines": [
        {
          "lineNumber": 1,
          "description": "Consultoría técnica (CORREGIDO)",
          "quantity": 10,
          "unit": "horas",
          "unitPrice": 90.00,
          "discountRate": 0,
          "taxRate": 21.00
        }
      ]
    }
  }' | jq '.'
```

**Respuesta**:
```json
{
  "rectificativeInvoice": {
    "id": "770e8400-e29b-41d4-a716-446655440000",
    "fullNumber": "A/2024/0001-R01",
    "status": "FIRMADA",
    "rectifiedInvoiceId": "550e8400-e29b-41d4-a716-446655440000",
    "rectifiedInvoiceNumber": "A/2024/0001"
  },
  "originalInvoice": {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "status": "RECTIFICADA"
  }
}
```

### 3.2 Anular Factura

```bash
INVOICE_ID="550e8400-e29b-41d4-a716-446655440000"

curl -X POST "${API_URL}/invoices/${INVOICE_ID}/cancel" \
  -u "${AUTH}" \
  -H "Content-Type: application/json" \
  -d '{
    "reason": "Factura emitida por duplicado"
  }' | jq '.'
```

---

## 4. AUDITORÍA Y VERIFICACIÓN

### 4.1 Verificar Integridad de la Cadena

```bash
curl -X GET "${API_URL}/billing-records/verify-chain" \
  -u "${AUTH}" | jq '.'
```

**Respuesta**:
```json
{
  "valid": true,
  "totalRecords": 156,
  "firstSequence": 1,
  "lastSequence": 156,
  "genesisHash": "0000000000000000000000000000000000000000000000000000000000000000",
  "lastHash": "f8e3c2a1d4b5e6f7a8b9c0d1e2f3a4b5c6d7e8f9a0b1c2d3e4f5a6b7c8d9e0f1",
  "verifiedAt": "2024-03-15T12:00:00Z"
}
```

### 4.2 Ver Historial de Auditoría de Factura

```bash
INVOICE_ID="550e8400-e29b-41d4-a716-446655440000"

curl -X GET "${API_URL}/audit/events?entityId=${INVOICE_ID}" \
  -u "${AUTH}" | jq '.'
```

**Respuesta**:
```json
[
  {
    "id": "...",
    "eventType": "CREATE",
    "timestamp": "2024-03-15T10:05:23Z",
    "userId": "user@example.com",
    "description": "Factura creada",
    "result": "SUCCESS"
  },
  {
    "eventType": "SIGN",
    "timestamp": "2024-03-15T10:10:00Z",
    "userId": "user@example.com",
    "description": "Factura firmada y registro inmutable creado",
    "result": "SUCCESS"
  }
]
```

### 4.3 Exportar Registros de un Período

```bash
curl -X POST "${API_URL}/audit/export" \
  -u "${AUTH}" \
  -H "Content-Type: application/json" \
  -d '{
    "dateFrom": "2024-01-01T00:00:00Z",
    "dateTo": "2024-12-31T23:59:59Z",
    "includeAuditEvents": true,
    "format": "ZIP"
  }' \
  --output audit_export_2024.zip
```

**Contenido del ZIP**:
```
audit_export_2024.zip
├── billing_records/
│   ├── record_000001.xml
│   ├── record_000002.xml
│   └── ...
├── audit_events/
│   ├── events_2024-01.xml
│   ├── events_2024-02.xml
│   └── ...
├── index.xml
├── summary_report.pdf
└── signature.p7s
```

---

## 5. ENVÍO A AEAT (MODO VERIFACTU)

### 5.1 Enviar Factura a AEAT

```bash
INVOICE_ID="550e8400-e29b-41d4-a716-446655440000"

curl -X POST "${API_URL}/invoices/${INVOICE_ID}/send-to-aeat" \
  -u "${AUTH}" | jq '.'
```

**Respuesta**:
```json
{
  "invoiceId": "550e8400-e29b-41d4-a716-446655440000",
  "submissionDate": "2024-03-15T10:15:00Z",
  "aeatResponseCode": "ACEPTADA",
  "aeatCsv": "E5F4D3C2B1A09F8E...",
  "status": "ENVIADA"
}
```

### 5.2 Verificar QR con AEAT

```bash
QR_CONTENT="B12345678|12345678A|A/2024/0001|2024-03-15|1210.00|a3f5d8..."

curl -X POST "${API_URL}/aeat/verify-qr" \
  -u "${AUTH}" \
  -H "Content-Type: application/json" \
  -d "{\"qrContent\": \"${QR_CONTENT}\"}" | jq '.'
```

---

## 6. BÚSQUEDAS Y CONSULTAS

### 6.1 Buscar Facturas por Múltiples Criterios

```bash
curl -X GET "${API_URL}/invoices/search" \
  -u "${AUTH}" \
  -G \
  --data-urlencode "customerNif=12345678A" \
  --data-urlencode "from=2024-01-01" \
  --data-urlencode "to=2024-12-31" \
  --data-urlencode "minAmount=1000" \
  --data-urlencode "maxAmount=5000" \
  --data-urlencode "status=FIRMADA" | jq '.'
```

### 6.2 Estadísticas de Facturación

```bash
curl -X GET "${API_URL}/invoices/stats?year=2024" \
  -u "${AUTH}" | jq '.'
```

**Respuesta**:
```json
{
  "year": 2024,
  "totalInvoices": 156,
  "totalAmount": 187650.00,
  "byStatus": {
    "BORRADOR": 3,
    "FIRMADA": 145,
    "ENVIADA": 8,
    "RECTIFICADA": 0,
    "ANULADA": 0
  },
  "bySeries": {
    "A": 120,
    "B": 36
  },
  "byMonth": [
    {"month": "2024-01", "count": 12, "amount": 14580.00},
    {"month": "2024-02", "count": 15, "amount": 18225.00},
    "..."
  ]
}
```

---

## 7. GESTIÓN DE RETENCIÓN

### 7.1 Ver Políticas de Retención Activas

```bash
curl -X GET "${API_URL}/retention/active" \
  -u "${AUTH}" | jq '.'
```

### 7.2 Ver Registros Próximos a Expirar

```bash
curl -X GET "${API_URL}/retention/expiring?days=30" \
  -u "${AUTH}" | jq '.'
```

### 7.3 Bloquear Registro para Conservación Permanente

```bash
BILLING_RECORD_ID="660e8400-e29b-41d4-a716-446655440000"

curl -X POST "${API_URL}/retention/${BILLING_RECORD_ID}/lock" \
  -u "${AUTH}" \
  -H "Content-Type: application/json" \
  -d '{
    "reason": "Auditoría en curso - conservación permanente requerida"
  }' | jq '.'
```

---

## 8. WEBHOOKS Y NOTIFICACIONES (Si Implementado)

### 8.1 Configurar Webhook

```bash
curl -X POST "${API_URL}/webhooks" \
  -u "${AUTH}" \
  -H "Content-Type: application/json" \
  -d '{
    "url": "https://mi-sistema.com/webhook/veridico",
    "events": ["INVOICE_SIGNED", "INVOICE_SENT_TO_AEAT"],
    "secret": "mi_secreto_webhook"
  }' | jq '.'
```

**Formato de evento webhook**:
```json
{
  "eventType": "INVOICE_SIGNED",
  "timestamp": "2024-03-15T10:10:00Z",
  "data": {
    "invoiceId": "550e8400-e29b-41d4-a716-446655440000",
    "fullNumber": "A/2024/0001",
    "status": "FIRMADA"
  },
  "signature": "sha256=..."
}
```

---

## 9. EJEMPLOS DE SCRIPTS ÚTILES

### 9.1 Crear y Firmar Factura en un Solo Script

```bash
#!/bin/bash
# create_and_sign_invoice.sh

API_URL="http://localhost:8080/api"
AUTH="admin:changeme"

echo "Creando factura..."
RESPONSE=$(curl -s -X POST "${API_URL}/invoices" \
  -u "${AUTH}" \
  -H "Content-Type: application/json" \
  -d '{
    "series": "A",
    "number": "2024/TEST",
    "issueDate": "'$(date -u +%Y-%m-%dT%H:%M:%SZ)'",
    "issuerNif": "B12345678",
    "issuerName": "Mi Empresa S.L.",
    "issuerAddress": "Calle Mayor 1, Madrid",
    "customerNif": "12345678A",
    "customerName": "Cliente Test",
    "customerAddress": "Calle Test 1, Barcelona",
    "description": "Test",
    "paymentMethod": "TRANSFERENCIA",
    "invoiceType": "ORDINARIA",
    "lines": [{
      "lineNumber": 1,
      "description": "Servicio test",
      "quantity": 1,
      "unit": "ud",
      "unitPrice": 100,
      "taxRate": 21
    }]
  }')

INVOICE_ID=$(echo $RESPONSE | jq -r '.id')
echo "Factura creada: $INVOICE_ID"

echo "Firmando factura..."
curl -s -X POST "${API_URL}/invoices/${INVOICE_ID}/sign" \
  -u "${AUTH}" | jq '.'

echo "¡Completado!"
```

### 9.2 Verificación Diaria de Integridad

```bash
#!/bin/bash
# daily_integrity_check.sh

API_URL="http://localhost:8080/api"
AUTH="admin:changeme"
LOG_FILE="/var/log/veridico/integrity_check.log"

echo "=== $(date) ===" >> $LOG_FILE

RESULT=$(curl -s -X GET "${API_URL}/billing-records/verify-chain" -u "${AUTH}")
VALID=$(echo $RESULT | jq -r '.valid')

if [ "$VALID" == "true" ]; then
    echo "✓ Integridad verificada correctamente" >> $LOG_FILE
    echo $RESULT | jq '.' >> $LOG_FILE
    exit 0
else
    echo "✗ ERROR: Integridad comprometida" >> $LOG_FILE
    echo $RESULT | jq '.' >> $LOG_FILE
    # Enviar alerta
    echo "ALERTA: Integridad comprometida" | mail -s "URGENTE: Veridico" admin@empresa.com
    exit 1
fi
```

### 9.3 Exportación Mensual Automática

```bash
#!/bin/bash
# monthly_export.sh

API_URL="http://localhost:8080/api"
AUTH="admin:changeme"
EXPORT_DIR="/var/veridico/exports"

YEAR=$(date -d "last month" +%Y)
MONTH=$(date -d "last month" +%m)
FROM="${YEAR}-${MONTH}-01T00:00:00Z"
TO=$(date -d "${FROM} +1 month -1 second" -u +%Y-%m-%dT%H:%M:%SZ)

FILENAME="${EXPORT_DIR}/export_${YEAR}_${MONTH}.zip"

echo "Exportando facturas de ${FROM} a ${TO}..."

curl -X POST "${API_URL}/audit/export" \
  -u "${AUTH}" \
  -H "Content-Type: application/json" \
  -d "{
    \"dateFrom\": \"${FROM}\",
    \"dateTo\": \"${TO}\",
    \"includeAuditEvents\": true
  }" \
  --output "${FILENAME}"

if [ -f "${FILENAME}" ]; then
    echo "Exportación completada: ${FILENAME}"
    ls -lh "${FILENAME}"
else
    echo "ERROR: Falló la exportación"
    exit 1
fi
```

---

## 10. COLECCIÓN POSTMAN

Importa esta colección en Postman para tener todos los endpoints listos:

```json
{
  "info": {
    "name": "Veridico API",
    "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"
  },
  "auth": {
    "type": "basic",
    "basic": [
      {"key": "username", "value": "admin"},
      {"key": "password", "value": "changeme"}
    ]
  },
  "item": [
    {
      "name": "Crear Factura",
      "request": {
        "method": "POST",
        "url": "{{base_url}}/invoices",
        "body": {
          "mode": "raw",
          "raw": "{\n  \"series\": \"A\",\n  ...\n}"
        }
      }
    }
  ],
  "variable": [
    {
      "key": "base_url",
      "value": "http://localhost:8080/api"
    }
  ]
}
```

---

**Guarda este archivo como referencia para usar la API de Veridico.**
