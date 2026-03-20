# VERIDICO — Arquitectura Enterprise Backend

**Versión**: 1.0
**Fecha**: 2026-02-12
**Contexto**: Fintech española, fase seed, un desarrollador, 25 días

---

## Estado actual del backend

| Componente | Estado | Notas |
|---|---|---|
| Modelos de dominio | 100% | Invoice, BillingRecord, AuditEvent |
| ChainingService (SHA-256) | 100% | Encadenamiento inmutable funcional |
| ValidationService | 100% | NIF, campos obligatorios |
| ComplianceService | 100% | Verifactu / NO_VERIFACTU |
| API REST | 100% | Create, Sign, Verify chain |
| PostgreSQL + Flyway | 100% | Schema con triggers de inmutabilidad |
| SecurityConfig | 0% | `.anyRequest().permitAll()` |
| Autenticación | 0% | No existe |
| Multi-tenancy | 0% | Single-tenant implícito |
| Tests | 0% | No hay tests |
| Monitoring | 5% | Solo Actuator básico |

**Problema principal**: El core de facturación es sólido, pero no hay aislamiento de datos, autenticación, ni hardening. No es desplegable en producción.

---

## SECCIÓN 1 — Arquitectura en Google Cloud

### Por qué Cloud Run y no GKE

| Criterio | Cloud Run | GKE |
|---|---|---|
| Coste mes 1-12 | ~50-200€/mes | ~300-800€/mes mínimo |
| Tiempo de setup | 2 horas | 2-5 días |
| Mantenimiento | 0 (serverless) | Patches, upgrades, node pools |
| Escalado | Automático (0 a N) | Manual o HPA |
| TLS | Automático | Cert-manager + Ingress |
| Un desarrollador | Viable | Sobrecarga operacional |

**Decisión**: Cloud Run. Un solo desarrollador no puede mantener un cluster Kubernetes y desarrollar producto al mismo tiempo. Cloud Run escala a cero cuando no hay tráfico (coste mínimo) y escala automáticamente bajo carga. Cuando se necesiten workers asíncronos o más de 5 servicios, se migrará a GKE.

### Diagrama de arquitectura

```
                    ┌─────────────────┐
                    │   Cloud Armor   │ ← WAF básico (rate limit, geo, OWASP rules)
                    └────────┬────────┘
                             │
                    ┌────────▼────────┐
                    │  Cloud Load     │ ← TLS 1.3 terminación
                    │  Balancer       │
                    └────────┬────────┘
                             │
                    ┌────────▼────────┐
        ┌───────────│   Cloud Run     │───────────┐
        │           │  veridico-api   │           │
        │           └────────┬────────┘           │
        │                    │                    │
        ▼                    ▼                    ▼
┌───────────────┐  ┌─────────────────┐  ┌─────────────────┐
│ Secret Manager│  │   Cloud SQL     │  │   Cloud KMS     │
│               │  │  PostgreSQL 15  │  │                 │
│ - DB creds    │  │  (Private IP)   │  │ - Encrypt tokens│
│ - JWT secret  │  │  HA optional    │  │ - Sign JWTs     │
│ - API keys    │  │                 │  │ - Seal secrets  │
└───────────────┘  └─────────────────┘  └─────────────────┘
        │                    │                    │
        └────────────────────┼────────────────────┘
                             │
                    ┌────────▼────────┐
                    │    VPC Privada   │
                    │  10.0.0.0/20    │
                    └─────────────────┘
```

### Flujo de request

```
Cliente HTTPS
  → Cloud Armor (rate limit, IP block, OWASP rules)
    → Cloud Run (TLS terminado)
      → SecurityFilter (JWT validation)
        → TenantContext (extraer company_id del JWT)
          → Controller
            → Service (lógica de negocio)
              → Repository (queries filtradas por tenant_id)
                → Cloud SQL PostgreSQL (Private IP, VPC)
```

### Separación de entornos

```
Proyecto GCP: veridico-dev
  └── Cloud Run: veridico-api-dev
  └── Cloud SQL: veridico-db-dev (db-f1-micro, sin HA)
  └── Secret Manager: dev/*

Proyecto GCP: veridico-staging
  └── Cloud Run: veridico-api-staging
  └── Cloud SQL: veridico-db-staging (db-custom-1-3840, sin HA)
  └── Secret Manager: staging/*

Proyecto GCP: veridico-prod
  └── Cloud Run: veridico-api-prod (min-instances: 1)
  └── Cloud SQL: veridico-db-prod (db-custom-2-7680, HA regional)
  └── Secret Manager: prod/*
  └── Cloud Armor: veridico-armor-prod
  └── Cloud KMS: veridico-keyring-prod
```

**Justificación de proyectos separados**: IAM isolation. Un error de configuración en dev no puede afectar prod. Coste adicional: 0€ (solo pago por uso).

### Backups

| Tipo | Frecuencia | Retención | Cifrado |
|---|---|---|---|
| Cloud SQL automated | Diario 03:00 UTC | 30 días | AES-256 (Google-managed) |
| Cloud SQL on-demand | Pre-deploy | 90 días | AES-256 |
| Flyway migrations | Git | Indefinido | N/A |
| Billing records export | Semanal | 6 años (legal) | Cloud KMS |

### Disaster Recovery

| Métrica | Objetivo | Cómo |
|---|---|---|
| RTO (Recovery Time) | < 1 hora | Cloud SQL failover automático (HA) + Cloud Run redeploy |
| RPO (Recovery Point) | < 1 hora | Point-in-time recovery de Cloud SQL (binlog) |
| Billing chain | 0 pérdida | Cadena hash en DB + export semanal cifrado a GCS |

### Preparación para Pub/Sub (sin implementar)

Definir las interfaces ahora, implementar Pub/Sub después:

```java
// Puerto de salida - ya en hexagonal
public interface EventPublisher {
    void publish(DomainEvent event);
}

// Adaptador actual - síncrono, log only
@Component
public class LogEventPublisher implements EventPublisher {
    public void publish(DomainEvent event) {
        log.info("Domain event: {}", event);
    }
}

// Futuro adaptador - Pub/Sub (no implementar aún)
// public class PubSubEventPublisher implements EventPublisher { ... }
```

**Eventos a definir** (solo interfaces + enum):
- `InvoiceCreated`, `InvoiceSigned`, `InvoiceCancelled`
- `BankConsentGranted`, `BankConsentRevoked`
- `SuspiciousActivityDetected`

La arquitectura hexagonal actual ya soporta este cambio sin tocar lógica de negocio.

---

## SECCIÓN 2 — Autenticación y Autorización

### Stack elegido: Spring Security + JWT propio

**Por qué NO Google Identity Platform**: Coste por MAU innecesario en fase seed. Spring Security con JWT propios es gratuito, controlable, y migrable. Si se necesita SSO corporativo en el futuro, se añade un proveedor OIDC sin cambiar la arquitectura JWT.

### Modelo de datos auth

```sql
-- V2__add_auth_and_multitenancy.sql

-- ============================================================================
-- Empresas (tenants)
-- ============================================================================
CREATE TABLE companies (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),

    -- Identificación fiscal
    nif VARCHAR(20) NOT NULL UNIQUE,
    legal_name VARCHAR(255) NOT NULL,
    trade_name VARCHAR(255),

    -- Dirección
    address TEXT,
    city VARCHAR(100),
    postal_code VARCHAR(10),
    province VARCHAR(100),
    country VARCHAR(2) NOT NULL DEFAULT 'ES',

    -- Contacto
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(20),

    -- Configuración facturación
    default_series VARCHAR(10) NOT NULL DEFAULT 'A',
    compliance_mode VARCHAR(20) NOT NULL DEFAULT 'NO_VERIFACTU',

    -- Suscripción
    plan VARCHAR(20) NOT NULL DEFAULT 'FREE',
    plan_expires_at TIMESTAMP,
    max_invoices_month INTEGER NOT NULL DEFAULT 50,

    -- Estado
    active BOOLEAN NOT NULL DEFAULT TRUE,
    verified BOOLEAN NOT NULL DEFAULT FALSE,

    -- Soft delete
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMP,

    -- Auditoría
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE INDEX idx_companies_nif ON companies(nif);
CREATE INDEX idx_companies_active ON companies(active) WHERE active = TRUE;

-- ============================================================================
-- Usuarios
-- ============================================================================
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),

    -- Credenciales
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,

    -- Datos personales
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20),

    -- 2FA
    totp_secret VARCHAR(255),  -- Cifrado con KMS
    totp_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    totp_verified_at TIMESTAMP,

    -- Estado
    active BOOLEAN NOT NULL DEFAULT TRUE,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    email_verified_at TIMESTAMP,

    -- Seguridad
    failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    locked_until TIMESTAMP,
    last_login_at TIMESTAMP,
    last_login_ip VARCHAR(45),
    password_changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- Soft delete
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMP,

    -- Auditoría
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_active ON users(active) WHERE active = TRUE;

-- ============================================================================
-- Roles
-- ============================================================================
CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255),
    permissions JSONB NOT NULL DEFAULT '[]'
);

INSERT INTO roles (id, name, description, permissions) VALUES
    (uuid_generate_v4(), 'OWNER', 'Propietario de la empresa',
     '["invoice:create","invoice:read","invoice:sign","invoice:cancel","company:manage","user:manage","billing:manage","audit:read","bank:manage"]'),
    (uuid_generate_v4(), 'ADMIN', 'Administrador',
     '["invoice:create","invoice:read","invoice:sign","invoice:cancel","user:manage","audit:read"]'),
    (uuid_generate_v4(), 'ACCOUNTANT', 'Contable',
     '["invoice:create","invoice:read","invoice:sign","audit:read"]'),
    (uuid_generate_v4(), 'VIEWER', 'Solo lectura',
     '["invoice:read","audit:read"]');

-- ============================================================================
-- Memberships (usuario <-> empresa con rol)
-- ============================================================================
CREATE TABLE memberships (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id),
    company_id UUID NOT NULL REFERENCES companies(id),
    role_id UUID NOT NULL REFERENCES roles(id),

    -- Un usuario puede pertenecer a varias empresas
    is_default BOOLEAN NOT NULL DEFAULT FALSE,

    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    UNIQUE(user_id, company_id)
);

CREATE INDEX idx_memberships_user ON memberships(user_id);
CREATE INDEX idx_memberships_company ON memberships(company_id);

-- ============================================================================
-- Login events (inmutable)
-- ============================================================================
CREATE TABLE login_events (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID REFERENCES users(id),

    -- Puede ser un intento con email que no existe
    email VARCHAR(255) NOT NULL,

    event_type VARCHAR(20) NOT NULL CHECK (event_type IN (
        'LOGIN_SUCCESS', 'LOGIN_FAILED', 'LOGOUT',
        'TOKEN_REFRESH', 'PASSWORD_CHANGE', 'TOTP_SETUP',
        'ACCOUNT_LOCKED', 'ACCOUNT_UNLOCKED'
    )),

    ip_address VARCHAR(45) NOT NULL,
    user_agent TEXT,

    -- Resultado
    success BOOLEAN NOT NULL,
    failure_reason VARCHAR(100),

    -- Geolocalización básica (IP → país)
    country_code VARCHAR(2),

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_login_events_user ON login_events(user_id);
CREATE INDEX idx_login_events_email ON login_events(email);
CREATE INDEX idx_login_events_created ON login_events(created_at);
CREATE INDEX idx_login_events_ip ON login_events(ip_address);

-- Trigger inmutable
CREATE TRIGGER trigger_prevent_login_event_update
    BEFORE UPDATE ON login_events
    FOR EACH ROW
    EXECUTE FUNCTION prevent_billing_record_update();

CREATE TRIGGER trigger_prevent_login_event_delete
    BEFORE DELETE ON login_events
    FOR EACH ROW
    EXECUTE FUNCTION prevent_billing_record_delete();

-- ============================================================================
-- Refresh tokens
-- ============================================================================
CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id),
    token_hash VARCHAR(64) NOT NULL UNIQUE,

    device_info VARCHAR(255),
    ip_address VARCHAR(45),

    expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    revoked_at TIMESTAMP,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_hash ON refresh_tokens(token_hash);
CREATE INDEX idx_refresh_tokens_expires ON refresh_tokens(expires_at);

-- ============================================================================
-- Añadir tenant_id a tablas existentes
-- ============================================================================
ALTER TABLE invoices ADD COLUMN company_id UUID NOT NULL REFERENCES companies(id);
ALTER TABLE invoices ADD COLUMN user_id UUID REFERENCES users(id);
CREATE INDEX idx_invoices_company ON invoices(company_id);

ALTER TABLE billing_records ADD COLUMN company_id UUID NOT NULL REFERENCES companies(id);
CREATE INDEX idx_billing_records_company ON billing_records(company_id);

ALTER TABLE audit_events ADD COLUMN company_id UUID NOT NULL REFERENCES companies(id);
CREATE INDEX idx_audit_events_company ON audit_events(company_id);

-- ============================================================================
-- API access logs
-- ============================================================================
CREATE TABLE api_access_logs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),

    user_id UUID REFERENCES users(id),
    company_id UUID REFERENCES companies(id),

    method VARCHAR(10) NOT NULL,
    path VARCHAR(500) NOT NULL,
    status_code INTEGER NOT NULL,

    ip_address VARCHAR(45) NOT NULL,
    user_agent TEXT,

    request_size INTEGER,
    response_size INTEGER,
    duration_ms INTEGER NOT NULL,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Particionar por mes (preparación futura)
CREATE INDEX idx_api_access_logs_created ON api_access_logs(created_at);
CREATE INDEX idx_api_access_logs_company ON api_access_logs(company_id);
```

### Flujo de autenticación

```
POST /api/v1/auth/login
  Body: { email, password }

  1. Buscar usuario por email
  2. Verificar cuenta activa y no bloqueada
  3. Verificar password con BCrypt
  4. Si fallo → incrementar failed_attempts, registrar login_event
  5. Si failed_attempts >= 5 → bloquear cuenta 15 min
  6. Si 2FA habilitado → devolver { requires_2fa: true, temp_token }
  7. Si OK → generar access_token (15 min) + refresh_token (7 días)
  8. Registrar login_event SUCCESS
  9. Devolver { access_token, refresh_token, user, companies[] }

POST /api/v1/auth/verify-2fa
  Body: { temp_token, totp_code }

  1. Validar temp_token
  2. Verificar TOTP code (ventana ±1)
  3. Generar access_token + refresh_token

POST /api/v1/auth/refresh
  Body: { refresh_token }

  1. Hash del refresh_token → buscar en DB
  2. Verificar no expirado ni revocado
  3. Revocar token actual (rotación)
  4. Generar nuevo par access_token + refresh_token

POST /api/v1/auth/logout
  Header: Authorization: Bearer <token>

  1. Revocar refresh_token
  2. Registrar login_event LOGOUT
```

### Estructura del JWT

```json
{
  "sub": "user-uuid",
  "email": "usuario@empresa.com",
  "companies": [
    {
      "id": "company-uuid",
      "nif": "B12345678",
      "role": "OWNER",
      "permissions": ["invoice:create", "invoice:read", "..."]
    }
  ],
  "active_company": "company-uuid",
  "iat": 1707700000,
  "exp": 1707700900,
  "iss": "veridico-api"
}
```

**Firma**: HMAC-SHA256 con secreto rotado en Secret Manager. En producción, migrar a RS256 con Cloud KMS para firma asimétrica.

### JWT con rotación

```java
@Component
public class JwtTokenProvider {

    // El secreto se lee de Secret Manager, no de application.yml
    private final SecretManagerService secretManager;

    private static final long ACCESS_TOKEN_VALIDITY = 15 * 60 * 1000;  // 15 min
    private static final long REFRESH_TOKEN_VALIDITY = 7 * 24 * 60 * 60 * 1000; // 7 días

    public String generateAccessToken(UserPrincipal user, Company activeCompany) {
        return Jwts.builder()
            .setSubject(user.getId().toString())
            .claim("email", user.getEmail())
            .claim("active_company", activeCompany.getId().toString())
            .claim("role", user.getRoleFor(activeCompany))
            .claim("permissions", user.getPermissionsFor(activeCompany))
            .setIssuedAt(new Date())
            .setExpiration(new Date(System.currentTimeMillis() + ACCESS_TOKEN_VALIDITY))
            .setIssuer("veridico-api")
            .signWith(getSigningKey(), SignatureAlgorithm.HS256)
            .compact();
    }

    private Key getSigningKey() {
        String secret = secretManager.getSecret("jwt-signing-key");
        return Keys.hmacShaKeyFor(secret.getBytes());
    }
}
```

### Multi-empresa por usuario

Un usuario puede pertenecer a varias empresas (ej: un contable que gestiona 3 empresas). El JWT incluye todas las empresas y la "activa". Para cambiar de empresa:

```
POST /api/v1/auth/switch-company
  Body: { company_id }
  → Genera nuevo access_token con active_company actualizado
```

### RBAC

```java
@PreAuthorize("hasPermission('invoice:create')")
@PostMapping("/invoices")
public ResponseEntity<InvoiceResponse> createInvoice(...) { }

@PreAuthorize("hasPermission('audit:read')")
@GetMapping("/audit-events")
public ResponseEntity<List<AuditEventResponse>> getAuditEvents(...) { }
```

Los permisos se verifican contra el rol del usuario en la empresa activa. Se implementa un `PermissionEvaluator` custom que lee del JWT.

### Rate limiting

```java
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    // Bucket4j con Caffeine cache (in-process, suficiente para Cloud Run)
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    private static final int REQUESTS_PER_MINUTE = 60;        // General
    private static final int LOGIN_ATTEMPTS_PER_MINUTE = 5;    // Login
    private static final int SIGNUP_ATTEMPTS_PER_HOUR = 3;     // Registro

    @Override
    protected void doFilterInternal(...) {
        String ip = getClientIp(request);
        String path = request.getRequestURI();

        int limit = REQUESTS_PER_MINUTE;
        if (path.contains("/auth/login")) limit = LOGIN_ATTEMPTS_PER_MINUTE;
        if (path.contains("/auth/register")) limit = SIGNUP_ATTEMPTS_PER_HOUR;

        Bucket bucket = buckets.computeIfAbsent(
            ip + ":" + limit,
            k -> createBucket(limit)
        );

        if (!bucket.tryConsume(1)) {
            response.setStatus(429);
            response.getWriter().write("{\"error\":\"Too many requests\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
```

### Protección CSRF/XSS/Replay

| Amenaza | Mitigación |
|---|---|
| CSRF | No aplica (API stateless con JWT en header, no cookies) |
| XSS | Content-Type enforcement, Jackson escapa por defecto, Security headers |
| Replay | JWT con `jti` (ID único) + `exp` corto (15 min) |
| Brute force | Rate limit + account lockout tras 5 intentos + login_events |

### Detección de anomalías (reglas simples)

```java
@Service
public class LoginAnomalyDetector {

    public List<String> detectAnomalies(User user, String ip, String userAgent) {
        List<String> anomalies = new ArrayList<>();

        // Regla 1: Login desde país nuevo
        String country = geoIpService.getCountry(ip);
        if (!loginEventRepository.hasLoginFromCountry(user.getId(), country)) {
            anomalies.add("NEW_COUNTRY:" + country);
        }

        // Regla 2: Más de 3 IPs distintas en última hora
        long distinctIps = loginEventRepository.countDistinctIpsLastHour(user.getId());
        if (distinctIps > 3) {
            anomalies.add("MULTIPLE_IPS:" + distinctIps);
        }

        // Regla 3: Login fuera de horario habitual (22:00-06:00 local)
        if (isOutsideBusinessHours()) {
            anomalies.add("OFF_HOURS");
        }

        // Regla 4: Más de 10 intentos fallidos en la última hora para cualquier IP
        long failedAttempts = loginEventRepository.countFailedByIpLastHour(ip);
        if (failedAttempts > 10) {
            anomalies.add("IP_BRUTEFORCE:" + ip);
        }

        if (!anomalies.isEmpty()) {
            log.warn("Login anomalies for user {}: {}", user.getEmail(), anomalies);
            // Futuro: publicar evento para alerting
        }

        return anomalies;
    }
}
```

---

## SECCIÓN 3 — Preparación para TrueLayer

### Por qué TrueLayer

TrueLayer es el provider líder de Open Banking en Europa. Permite:
- **Lectura de cuentas bancarias** (AISP): ver saldos y transacciones
- **Iniciación de pagos** (PISP): cobrar facturas directamente
- **Conciliación automática**: match facturas ↔ pagos bancarios

No se implementa la conexión real aún. Se deja la estructura de datos y servicios preparada.

### Modelo de datos

```sql
-- V3__add_truelayer_prep.sql

-- ============================================================================
-- Bank consents (consentimientos bancarios)
-- ============================================================================
CREATE TABLE bank_consents (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    company_id UUID NOT NULL REFERENCES companies(id),

    -- Proveedor
    provider VARCHAR(50) NOT NULL DEFAULT 'TRUELAYER',

    -- Consentimiento
    consent_id VARCHAR(255),  -- ID externo del proveedor
    status VARCHAR(20) NOT NULL CHECK (status IN (
        'PENDING', 'AUTHORIZED', 'REJECTED',
        'REVOKED', 'EXPIRED', 'ERROR'
    )),

    -- Banco
    bank_id VARCHAR(100),
    bank_name VARCHAR(255),

    -- Alcance
    scope VARCHAR(50) NOT NULL CHECK (scope IN (
        'ACCOUNTS', 'PAYMENTS', 'ACCOUNTS_AND_PAYMENTS'
    )),

    -- Vigencia
    authorized_at TIMESTAMP,
    expires_at TIMESTAMP,
    revoked_at TIMESTAMP,
    revoked_reason VARCHAR(255),

    -- Último uso
    last_sync_at TIMESTAMP,
    last_sync_status VARCHAR(20),

    -- Auditoría
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID NOT NULL REFERENCES users(id)
);

CREATE INDEX idx_bank_consents_company ON bank_consents(company_id);
CREATE INDEX idx_bank_consents_status ON bank_consents(status);

-- ============================================================================
-- Encrypted bank tokens
-- ============================================================================
CREATE TABLE encrypted_bank_tokens (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    consent_id UUID NOT NULL REFERENCES bank_consents(id) ON DELETE CASCADE,

    -- Tokens cifrados con Cloud KMS
    -- NUNCA almacenar en texto plano
    access_token_encrypted BYTEA NOT NULL,
    refresh_token_encrypted BYTEA,

    -- Metadata (NO cifrado, para gestión)
    token_type VARCHAR(50) NOT NULL DEFAULT 'Bearer',
    scope VARCHAR(255),
    expires_at TIMESTAMP NOT NULL,

    -- KMS key version (para rotación)
    kms_key_version VARCHAR(100) NOT NULL,

    -- Estado
    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE INDEX idx_bank_tokens_consent ON encrypted_bank_tokens(consent_id);
CREATE UNIQUE INDEX idx_bank_tokens_active ON encrypted_bank_tokens(consent_id)
    WHERE active = TRUE;

-- ============================================================================
-- Bank data access audit (inmutable)
-- ============================================================================
CREATE TABLE bank_data_access_logs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),

    consent_id UUID NOT NULL REFERENCES bank_consents(id),
    company_id UUID NOT NULL REFERENCES companies(id),
    user_id UUID REFERENCES users(id),

    -- Qué se accedió
    access_type VARCHAR(50) NOT NULL CHECK (access_type IN (
        'TOKEN_DECRYPT', 'ACCOUNTS_READ', 'TRANSACTIONS_READ',
        'BALANCE_READ', 'PAYMENT_INITIATE', 'CONSENT_CREATE',
        'CONSENT_REVOKE', 'TOKEN_REFRESH'
    )),

    -- Resultado
    success BOOLEAN NOT NULL,
    error_message TEXT,

    ip_address VARCHAR(45),

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_bank_access_consent ON bank_data_access_logs(consent_id);
CREATE INDEX idx_bank_access_company ON bank_data_access_logs(company_id);
CREATE INDEX idx_bank_access_created ON bank_data_access_logs(created_at);

-- Inmutable
CREATE TRIGGER trigger_prevent_bank_access_update
    BEFORE UPDATE ON bank_data_access_logs
    FOR EACH ROW
    EXECUTE FUNCTION prevent_billing_record_update();

CREATE TRIGGER trigger_prevent_bank_access_delete
    BEFORE DELETE ON bank_data_access_logs
    FOR EACH ROW
    EXECUTE FUNCTION prevent_billing_record_delete();

-- ============================================================================
-- Transactions (conciliación futura)
-- ============================================================================
CREATE TABLE transactions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    company_id UUID NOT NULL REFERENCES companies(id),

    -- Origen
    source VARCHAR(20) NOT NULL CHECK (source IN (
        'MANUAL', 'BANK_SYNC', 'PAYMENT_PROVIDER'
    )),

    -- Referencia externa
    external_id VARCHAR(255),

    -- Datos de transacción
    amount NUMERIC(15,2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'EUR',
    description TEXT,

    transaction_date TIMESTAMP NOT NULL,
    value_date TIMESTAMP,

    -- Categorización
    type VARCHAR(20) NOT NULL CHECK (type IN (
        'INCOME', 'EXPENSE', 'TRANSFER'
    )),

    -- Conciliación con facturas
    invoice_id UUID REFERENCES invoices(id),
    reconciled BOOLEAN NOT NULL DEFAULT FALSE,
    reconciled_at TIMESTAMP,

    -- Banco (si viene de sync)
    bank_account_id VARCHAR(100),
    consent_id UUID REFERENCES bank_consents(id),

    -- Soft delete
    deleted BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE INDEX idx_transactions_company ON transactions(company_id);
CREATE INDEX idx_transactions_invoice ON transactions(invoice_id);
CREATE INDEX idx_transactions_date ON transactions(company_id, transaction_date);
CREATE INDEX idx_transactions_reconciled ON transactions(company_id, reconciled)
    WHERE NOT reconciled;
```

### Cifrado de tokens con Cloud KMS

```java
@Service
public class BankTokenEncryptionService {

    private final KeyManagementServiceClient kmsClient;
    private final String keyName; // projects/veridico-prod/locations/europe-southwest1/
                                  // keyRings/veridico-keyring/cryptoKeys/bank-tokens

    /**
     * Cifra un token bancario antes de guardarlo en DB.
     * Cloud KMS AES-256-GCM. El plaintext NUNCA toca disco.
     */
    public EncryptedToken encrypt(String plainToken) {
        EncryptResponse response = kmsClient.encrypt(
            keyName,
            ByteString.copyFromUtf8(plainToken)
        );

        return new EncryptedToken(
            response.getCiphertext().toByteArray(),
            response.getName() // key version para rotación
        );
    }

    /**
     * Descifra un token. Cada descifrado se registra en audit.
     */
    public String decrypt(byte[] ciphertext, String keyVersion) {
        DecryptResponse response = kmsClient.decrypt(keyVersion,
            ByteString.copyFrom(ciphertext));
        return response.getPlaintext().toStringUtf8();
    }
}
```

### Servicio de consentimiento (preparado, no conectado)

```java
public interface BankConsentService {

    /** Inicia flujo de consentimiento. Devuelve URL de autorización. */
    ConsentInitiation initiateConsent(UUID companyId, UUID userId, ConsentScope scope);

    /** Callback del proveedor tras autorización del usuario. */
    BankConsent handleCallback(String code, String state);

    /** Revoca un consentimiento existente. */
    void revokeConsent(UUID consentId, UUID userId, String reason);

    /** Verifica estado de un consentimiento. */
    ConsentStatus checkConsentStatus(UUID consentId);
}

// Implementación placeholder
@Service
@ConditionalOnProperty(name = "veridico.banking.enabled", havingValue = "true")
public class TrueLayerConsentService implements BankConsentService {
    // TODO: Implementar cuando se active integración TrueLayer
    // Por ahora lanza UnsupportedOperationException con mensaje claro
}
```

### Job de sincronización (preparado)

```java
public interface BankSyncJob {
    /** Sincroniza transacciones de todas las cuentas con consentimiento activo */
    SyncResult syncAll();

    /** Sincroniza transacciones de un consentimiento específico */
    SyncResult syncConsent(UUID consentId);
}

// Se activará con @Scheduled cuando banking.enabled = true
// Frecuencia planificada: cada 4 horas durante horario comercial
```

---

## SECCIÓN 4 — Seguridad y Hardening

### Checklist de implementación

#### TLS 1.3

```yaml
# Cloud Run gestiona TLS automáticamente.
# En application.yml, forzar que la app solo acepte requests de Cloud Run:
server:
  forward-headers-strategy: framework  # Trust X-Forwarded-* de Cloud Run
```

No configurar TLS en Spring Boot. Cloud Run termina TLS 1.3 en el load balancer. La comunicación Cloud Run → Cloud SQL va por VPC privada cifrada.

#### Security Headers

```java
@Component
public class SecurityHeadersFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain chain) {
        response.setHeader("Strict-Transport-Security",
            "max-age=31536000; includeSubDomains; preload");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("X-XSS-Protection", "0"); // Moderno: desactivado, CSP lo reemplaza
        response.setHeader("Content-Security-Policy",
            "default-src 'none'; frame-ancestors 'none'");
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
        response.setHeader("Permissions-Policy",
            "camera=(), microphone=(), geolocation=()");
        response.setHeader("Cache-Control",
            "no-store, no-cache, must-revalidate");

        chain.doFilter(request, response);
    }
}
```

#### Validación estricta de inputs

```java
// Ya existe @Valid en controllers. Reforzar:
public class CreateInvoiceRequest {

    @NotBlank
    @Size(max = 10)
    @Pattern(regexp = "^[A-Z0-9]+$", message = "Serie solo alfanumérica mayúsculas")
    private String series;

    @NotBlank
    @Size(max = 20)
    @Pattern(regexp = "^[A-Za-z0-9\\-]+$")
    private String nif;

    @NotBlank
    @Size(max = 255)
    @SafeHtml  // Custom validator que rechaza tags HTML
    private String customerName;

    @DecimalMin("0.01")
    @DecimalMax("99999999.99")
    private BigDecimal amount;
}
```

#### Protección SSRF

```java
@Component
public class SsrfProtectionService {

    private static final Set<String> BLOCKED_HOSTS = Set.of(
        "169.254.169.254",  // GCP metadata server
        "metadata.google.internal",
        "localhost",
        "127.0.0.1",
        "0.0.0.0"
    );

    public void validateUrl(String url) {
        URI uri = URI.create(url);
        if (BLOCKED_HOSTS.contains(uri.getHost())) {
            throw new SecurityException("Blocked host: " + uri.getHost());
        }
        if (uri.getHost().endsWith(".internal")) {
            throw new SecurityException("Internal hosts not allowed");
        }
    }
}
```

#### ORM seguro

Ya implementado: Spring Data JPA con queries parametrizadas. **Nunca** concatenar strings en queries. Verificar que no existan `@Query` con concatenación nativa.

#### Escaneo de dependencias

```xml
<!-- pom.xml - añadir -->
<plugin>
    <groupId>org.owasp</groupId>
    <artifactId>dependency-check-maven</artifactId>
    <version>9.0.9</version>
    <configuration>
        <failBuildOnCVSS>7</failBuildOnCVSS>
    </configuration>
</plugin>
```

Se ejecuta en CI: `mvn dependency-check:check`. Bloquea build si hay CVE >= 7.0.

#### Rotación de secretos

| Secreto | Dónde | Rotación |
|---|---|---|
| JWT signing key | Secret Manager | 90 días |
| DB password | Secret Manager | 90 días |
| KMS keys | Cloud KMS | Automática (anual) |
| TOTP secrets (usuarios) | DB cifrado con KMS | No rota (per-user) |
| Refresh tokens | DB | 7 días (por uso) |

```java
// Secret Manager con versionado
@Service
public class SecretManagerService {

    public String getSecret(String secretId) {
        // Accede a la versión "latest" del secreto
        // Secret Manager mantiene historial de versiones
        SecretVersionName name = SecretVersionName.of(projectId, secretId, "latest");
        return client.accessSecretVersion(name).getPayload().getData().toStringUtf8();
    }
}
```

#### Logging estructurado

```xml
<!-- logback-spring.xml -->
<configuration>
    <appender name="JSON" class="ch.qos.logback.core.ConsoleAppender">
        <encoder class="net.logstash.logback.encoder.LogstashEncoder">
            <includeMdcKeyName>traceId</includeMdcKeyName>
            <includeMdcKeyName>userId</includeMdcKeyName>
            <includeMdcKeyName>companyId</includeMdcKeyName>
            <includeMdcKeyName>requestId</includeMdcKeyName>
        </encoder>
    </appender>

    <root level="INFO">
        <appender-ref ref="JSON"/>
    </root>
</configuration>
```

Cloud Logging ingesta JSON automáticamente y permite filtrar por `userId`, `companyId`, etc.

### Resumen de hardening

| Control | Implementación | Esfuerzo |
|---|---|---|
| TLS 1.3 | Cloud Run automático | 0 |
| HSTS + headers | SecurityHeadersFilter | 2h |
| Input validation | Bean Validation + custom | 4h |
| SQL injection | JPA parametrizado (ya existe) | Verificación |
| SSRF | SsrfProtectionService | 1h |
| Dependency scan | OWASP plugin | 1h |
| Backups cifrados | Cloud SQL automático | Config |
| Rotación secretos | Secret Manager | 4h |
| Rate limiting | Bucket4j filter | 4h |
| Structured logging | Logstash encoder | 2h |

---

## SECCIÓN 5 — Testing

### Estrategia

```
                    ┌───────────────────┐
                    │   E2E (manual)    │  ← Solo smoke tests manuales
                    ├───────────────────┤
                    │ Integration Tests │  ← API + DB + Security
                    │      (30%)        │
                    ├───────────────────┤
                    │   Contract Tests  │  ← API schema validation
                    │      (10%)        │
                    ├───────────────────┤
                    │   Unit Tests      │  ← Lógica de negocio
                    │      (60%)        │
                    └───────────────────┘
```

**Objetivo**: 70-80% cobertura en lógica crítica. No perseguir 100% en todo.

### Dependencias de test

```xml
<!-- pom.xml additions -->
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>postgresql</artifactId>
    <version>1.19.3</version>
    <scope>test</scope>
</dependency>

<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>junit-jupiter</artifactId>
    <version>1.19.3</version>
    <scope>test</scope>
</dependency>

<dependency>
    <groupId>io.rest-assured</groupId>
    <artifactId>rest-assured</artifactId>
    <scope>test</scope>
</dependency>

<!-- Cobertura -->
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.11</version>
    <configuration>
        <rules>
            <rule>
                <element>BUNDLE</element>
                <limits>
                    <limit>
                        <counter>LINE</counter>
                        <value>COVEREDRATIO</value>
                        <minimum>0.70</minimum>
                    </limit>
                </limits>
            </rule>
        </rules>
    </configuration>
</plugin>
```

### Unit tests — Lógica crítica

```java
// ChainingServiceTest.java
class ChainingServiceTest {

    @Test
    void firstRecord_shouldUseGenesisHash() { }

    @Test
    void secondRecord_shouldChainToPrevious() { }

    @Test
    void verifyChain_intactChain_returnsTrue() { }

    @Test
    void verifyChain_tamperedRecord_returnsFalse() { }

    @Test
    void verifyChain_emptyChain_returnsTrue() { }
}

// ValidationServiceTest.java
class ValidationServiceTest {

    @Test void validNif_passes() { }
    @Test void validCif_passes() { }
    @Test void validNie_passes() { }
    @Test void invalidNif_throwsException() { }
    @Test void missingRequiredFields_throwsException() { }
}

// InvoiceCreationServiceTest.java
class InvoiceCreationServiceTest {

    @Test void createInvoice_calculatesTotalsCorrectly() { }
    @Test void createInvoice_assignsSoftwareFingerprint() { }
    @Test void createInvoice_generatesFullNumber() { }
    @Test void createInvoice_setsStatusBorrador() { }
}

// ComplianceServiceTest.java
class ComplianceServiceTest {

    @Test void verifactuMode_requiresSignature() { }
    @Test void noVerifactuMode_requiresSignature() { }
    @Test void checkCompliance_missingNif_returnsIssue() { }
    @Test void checkCompliance_validInvoice_noIssues() { }
}

// LoginAnomalyDetectorTest.java
class LoginAnomalyDetectorTest {

    @Test void newCountry_flagsAnomaly() { }
    @Test void multipleIps_flagsAnomaly() { }
    @Test void normalLogin_noAnomalies() { }
}
```

### Integration tests — API + DB

```java
@SpringBootTest(webEnvironment = RANDOM_PORT)
@Testcontainers
class InvoiceApiIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres =
        new PostgreSQLContainer<>("postgres:15-alpine");

    @Autowired
    private TestRestTemplate restTemplate;

    private String authToken;

    @BeforeEach
    void setup() {
        // Login y obtener token
        authToken = loginAsOwner();
    }

    @Test
    void createInvoice_withValidData_returns201() {
        var request = CreateInvoiceRequest.builder()
            .series("A").number("001")
            .issuerNif("B12345678").issuerName("Test SL")
            .customerNif("A87654321").customerName("Cliente SA")
            .build();

        var response = restTemplate.exchange(
            "/api/v1/invoices", POST,
            new HttpEntity<>(request, authHeaders()),
            InvoiceResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(CREATED);
        assertThat(response.getBody().getFullNumber()).startsWith("A/");
    }

    @Test
    void createInvoice_withoutAuth_returns401() { }

    @Test
    void createInvoice_wrongCompany_returns403() { }

    @Test
    void signInvoice_chainIntegrityMaintained() { }

    @Test
    void verifyChain_afterMultipleInvoices_returnsTrue() { }
}

// Multi-tenancy isolation test
@Test
void company1_cannotSeeCompany2Invoices() {
    // Create invoice as company 1
    String token1 = loginAs("user1@company1.com");
    createInvoice(token1, invoiceData);

    // Try to read as company 2
    String token2 = loginAs("user2@company2.com");
    var response = getInvoices(token2);

    assertThat(response.getBody()).isEmpty();
}
```

### Contract tests

```java
// Verificar que la API respeta el schema documentado
@Test
void invoiceResponse_matchesContract() {
    var response = createInvoice(validRequest);

    // El response debe tener todos los campos del contrato
    assertThat(response.getBody())
        .hasFieldOrProperty("id")
        .hasFieldOrProperty("fullNumber")
        .hasFieldOrProperty("status")
        .hasFieldOrProperty("totalAmount")
        .hasFieldOrProperty("createdAt");

    // Status debe ser uno de los valores válidos
    assertThat(response.getBody().getStatus())
        .isIn("BORRADOR", "FIRMADA", "ENVIADA", "RECTIFICADA", "ANULADA", "BLOQUEADA");
}
```

### Test de carga básico

```bash
# k6 script - load-test.js
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
    stages: [
        { duration: '1m', target: 50 },   // Ramp up
        { duration: '3m', target: 50 },   // Sostener
        { duration: '1m', target: 100 },  // Pico
        { duration: '1m', target: 0 },    // Ramp down
    ],
    thresholds: {
        http_req_duration: ['p(95)<500'],  // 95% < 500ms
        http_req_failed: ['rate<0.01'],    // < 1% errores
    },
};

export default function () {
    // Login
    const loginRes = http.post(`${BASE_URL}/api/v1/auth/login`,
        JSON.stringify({ email: 'load@test.com', password: 'test' }),
        { headers: { 'Content-Type': 'application/json' } }
    );
    const token = loginRes.json('access_token');

    // Create invoice
    const createRes = http.post(`${BASE_URL}/api/v1/invoices`,
        JSON.stringify(invoicePayload()),
        { headers: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${token}`
        }}
    );
    check(createRes, { 'invoice created': (r) => r.status === 201 });

    sleep(1);
}
```

**Target**: 50 usuarios concurrentes, p95 < 500ms. Suficiente para 5.000 empresas.

### Mock de TrueLayer sandbox

```java
// Perfil de test para simular TrueLayer
@Profile("test")
@Service
public class MockTrueLayerClient implements TrueLayerClient {

    @Override
    public AuthorizationUrl initiateConsent(ConsentRequest request) {
        return new AuthorizationUrl(
            "https://mock-truelayer.test/auth?consent=" + UUID.randomUUID()
        );
    }

    @Override
    public TokenResponse exchangeCode(String code) {
        return TokenResponse.builder()
            .accessToken("mock-access-token-" + UUID.randomUUID())
            .refreshToken("mock-refresh-token-" + UUID.randomUUID())
            .expiresIn(3600)
            .build();
    }

    @Override
    public List<Transaction> getTransactions(String accessToken, String accountId) {
        return List.of(
            Transaction.builder()
                .id("mock-tx-1")
                .amount(new BigDecimal("150.00"))
                .description("Pago factura A/2026/001")
                .date(LocalDate.now().minusDays(1))
                .build()
        );
    }
}
```

### Pipeline CI/CD

```yaml
# cloudbuild.yaml
steps:
  # 1. Tests unitarios
  - name: 'maven:3.9-eclipse-temurin-17'
    entrypoint: 'mvn'
    args: ['test', '-Dtest=*UnitTest']

  # 2. Tests de integración (con Testcontainers)
  - name: 'maven:3.9-eclipse-temurin-17'
    entrypoint: 'mvn'
    args: ['verify', '-Dtest=*IntegrationTest']
    env:
      - 'TESTCONTAINERS_RYUK_DISABLED=true'

  # 3. OWASP dependency check
  - name: 'maven:3.9-eclipse-temurin-17'
    entrypoint: 'mvn'
    args: ['dependency-check:check']

  # 4. JaCoCo coverage check
  - name: 'maven:3.9-eclipse-temurin-17'
    entrypoint: 'mvn'
    args: ['jacoco:check']

  # 5. Build Docker image
  - name: 'gcr.io/cloud-builders/docker'
    args: ['build', '-t', 'europe-southwest1-docker.pkg.dev/$PROJECT_ID/veridico/api:$SHORT_SHA', '.']

  # 6. Push to Artifact Registry
  - name: 'gcr.io/cloud-builders/docker'
    args: ['push', 'europe-southwest1-docker.pkg.dev/$PROJECT_ID/veridico/api:$SHORT_SHA']

  # 7. Deploy to Cloud Run
  - name: 'gcr.io/cloud-builders/gcloud'
    args: [
      'run', 'deploy', 'veridico-api',
      '--image', 'europe-southwest1-docker.pkg.dev/$PROJECT_ID/veridico/api:$SHORT_SHA',
      '--region', 'europe-southwest1',
      '--platform', 'managed',
      '--no-allow-unauthenticated'
    ]

options:
  logging: CLOUD_LOGGING_ONLY

# Trigger: push a main o merge de PR
```

---

## SECCIÓN 6 — Monitoreo y Operaciones

### Logging estructurado

Ya cubierto en Sección 4. Cloud Logging ingesta automáticamente los logs JSON de Cloud Run. Cada log entry incluye:

```json
{
  "timestamp": "2026-02-12T10:30:00Z",
  "severity": "INFO",
  "message": "Invoice created",
  "traceId": "abc123",
  "userId": "user-uuid",
  "companyId": "company-uuid",
  "requestId": "req-uuid",
  "invoiceNumber": "A/2026/0001",
  "duration_ms": 45
}
```

### Métricas críticas + alertas

```yaml
# Cloud Monitoring - alerting policies

# 1. Error rate > 1%
- displayName: "High 5xx Rate"
  conditions:
    - filter: >
        resource.type="cloud_run_revision"
        AND metric.type="run.googleapis.com/request_count"
        AND metric.labels.response_code_class="5xx"
      threshold: 0.01  # 1%
      duration: 300s
  notificationChannels: [email, slack]

# 2. Login failures spike
- displayName: "Login Failure Spike"
  conditions:
    - filter: >
        resource.type="cloud_run_revision"
        AND jsonPayload.event="LOGIN_FAILED"
      threshold: 50  # 50 failures in 5 min
      duration: 300s

# 3. Latency p95 > 2s
- displayName: "High Latency"
  conditions:
    - filter: >
        resource.type="cloud_run_revision"
        AND metric.type="run.googleapis.com/request_latencies"
      threshold: 2000  # 2 seconds
      duration: 300s

# 4. Chain integrity failure
- displayName: "Chain Integrity Alert"
  conditions:
    - filter: >
        jsonPayload.event="CHAIN_INTEGRITY_FAILURE"
      threshold: 1
  # CRITICAL - pager duty
```

### Custom metrics (en código)

```java
@Component
public class BusinessMetrics {

    private final MeterRegistry registry;

    // Facturas creadas por empresa
    public void recordInvoiceCreated(String companyId) {
        registry.counter("veridico.invoices.created",
            "company_id", companyId).increment();
    }

    // Tiempo de firma
    public void recordSigningDuration(long ms) {
        registry.timer("veridico.invoices.signing_duration")
            .record(Duration.ofMillis(ms));
    }

    // Login attempts
    public void recordLoginAttempt(boolean success) {
        registry.counter("veridico.auth.login_attempts",
            "success", String.valueOf(success)).increment();
    }

    // Active companies (gauge)
    public void registerActiveCompanies(Supplier<Number> supplier) {
        registry.gauge("veridico.companies.active", supplier);
    }
}
```

### Auditoría inmutable de eventos críticos

Ya existe `audit_events` con triggers de inmutabilidad. Ampliar los event types:

```sql
-- En la migración V2, ampliar CHECK constraint:
ALTER TABLE audit_events DROP CONSTRAINT IF EXISTS audit_events_event_type_check;
ALTER TABLE audit_events ADD CONSTRAINT audit_events_event_type_check
    CHECK (event_type IN (
        'CREATE', 'SIGN', 'SEND', 'RECTIFY', 'CANCEL', 'EXPORT',
        'ACCESS', 'LOCK',
        -- Nuevos
        'LOGIN', 'LOGOUT', 'LOGIN_FAILED',
        'USER_CREATE', 'USER_UPDATE', 'USER_DELETE',
        'COMPANY_CREATE', 'COMPANY_UPDATE',
        'ROLE_CHANGE', 'PERMISSION_CHANGE',
        'BANK_CONSENT_CREATE', 'BANK_CONSENT_REVOKE',
        'BANK_DATA_ACCESS',
        'SUSPICIOUS_ACTIVITY'
    ));
```

### Sistema antifraude básico (reglas)

```java
@Service
public class FraudDetectionService {

    /**
     * Reglas simples ejecutadas post-creación de factura.
     * No bloquean, solo generan alertas para revisión.
     */
    public List<FraudAlert> analyze(Invoice invoice, UserPrincipal user) {
        List<FraudAlert> alerts = new ArrayList<>();

        // Regla 1: Factura > 10.000€ fuera de horario comercial
        if (invoice.getTotalAmount().compareTo(new BigDecimal("10000")) > 0
            && isOutsideBusinessHours()) {
            alerts.add(FraudAlert.of("HIGH_AMOUNT_OFF_HOURS",
                "Factura de " + invoice.getTotalAmount() + "€ creada fuera de horario"));
        }

        // Regla 2: Más de 20 facturas en 1 hora para la misma empresa
        long recentCount = invoiceRepository.countByCompanyLastHour(
            invoice.getCompanyId());
        if (recentCount > 20) {
            alerts.add(FraudAlert.of("HIGH_VOLUME",
                recentCount + " facturas en la última hora"));
        }

        // Regla 3: Factura a NIF no conocido con importe > 5.000€
        boolean knownCustomer = invoiceRepository.existsByCompanyAndCustomerNif(
            invoice.getCompanyId(), invoice.getCustomerNif());
        if (!knownCustomer && invoice.getTotalAmount()
                .compareTo(new BigDecimal("5000")) > 0) {
            alerts.add(FraudAlert.of("NEW_CUSTOMER_HIGH_AMOUNT",
                "Cliente nuevo " + invoice.getCustomerNif()
                + " con factura de " + invoice.getTotalAmount() + "€"));
        }

        // Regla 4: Emisor = Receptor (autofactura sospechosa)
        if (invoice.getIssuerNif().equals(invoice.getCustomerNif())) {
            alerts.add(FraudAlert.of("SELF_INVOICE",
                "Emisor y receptor son el mismo NIF"));
        }

        // Registrar alertas
        alerts.forEach(alert -> {
            auditTrailService.record(AuditEventType.SUSPICIOUS_ACTIVITY,
                invoice.getId(), "INVOICE", alert.toString());
            log.warn("Fraud alert: {} for invoice {}",
                alert.getType(), invoice.getFullNumber());
        });

        return alerts;
    }
}
```

---

## SECCIÓN 7 — Modelo de datos enterprise

### Diagrama relacional completo

```
┌──────────────┐     ┌──────────────┐     ┌──────────────┐
│   companies  │◄────│ memberships  │────►│    users     │
│              │     │  (role_id)   │     │              │
│ nif          │     └──────────────┘     │ email        │
│ legal_name   │                          │ password_hash│
│ plan         │     ┌──────────────┐     │ totp_secret  │
│ active       │     │    roles     │     └──────────────┘
└──────┬───────┘     │              │            │
       │             │ permissions  │     ┌──────▼───────┐
       │             └──────────────┘     │ login_events │
       │                                  │ (inmutable)  │
       ├─────────────────────────────┐    └──────────────┘
       │                             │
       │                             │    ┌──────────────┐
┌──────▼───────┐              ┌──────▼──────┐ refresh_tokens│
│   invoices   │              │ audit_events │              │
│              │              │ (inmutable)  │──────────────┘
│ company_id   │              │              │
│ user_id      │              │ company_id   │
│ full_number  │              └──────────────┘
│ status       │
│ total_amount │    ┌──────────────┐
└──────┬───────┘    │ billing_     │
       │            │ records      │
       ├───────────►│ (inmutable)  │
       │            │              │
       │            │ company_id   │
       │            │ chain_hash   │
       │            └──────────────┘
       │
       │            ┌──────────────┐     ┌──────────────────┐
       │            │ bank_consents│────►│ encrypted_bank_  │
       └───────────►│              │     │ tokens           │
                    │ company_id   │     │                  │
                    │ status       │     │ kms_key_version  │
                    └──────┬───────┘     └──────────────────┘
                           │
                    ┌──────▼───────┐
                    │ transactions │
                    │              │
                    │ company_id   │
                    │ invoice_id   │
                    │ reconciled   │
                    └──────────────┘
```

### Campos cifrados

| Tabla | Campo | Método | Razón |
|---|---|---|---|
| users | totp_secret | Cloud KMS AES-256 | Secreto criptográfico |
| encrypted_bank_tokens | access_token_encrypted | Cloud KMS AES-256 | Token bancario (PSD2) |
| encrypted_bank_tokens | refresh_token_encrypted | Cloud KMS AES-256 | Token bancario (PSD2) |

**NO cifrar** (innecesario y penaliza queries):
- NIF, emails, nombres → datos fiscales públicos/semipúblicos
- Importes de facturas → necesarios para agregaciones SQL

### Índices críticos

Ya definidos en las migraciones SQL anteriores. Los más importantes:

```sql
-- Queries más frecuentes y sus índices:

-- "Dame las facturas de esta empresa este mes"
CREATE INDEX idx_invoices_company_date
    ON invoices(company_id, issue_date DESC);

-- "Verificar cadena de una empresa"
CREATE INDEX idx_billing_records_company_seq
    ON billing_records(company_id, chain_sequence_number);

-- "Login events de un usuario"
-- Ya definido: idx_login_events_user

-- "Transacciones no conciliadas"
-- Ya definido: idx_transactions_reconciled (parcial)
```

### Soft delete

Aplicado en: `companies`, `users`, `transactions`.

**NO aplicar** en: `invoices` (la ley prohíbe borrar facturas), `billing_records`, `audit_events`, `login_events` (inmutables por trigger).

```java
// En los repositorios, filtrar por defecto:
@Query("SELECT c FROM Company c WHERE c.deleted = false AND c.id = :id")
Optional<Company> findById(UUID id);

// O usar @Where de Hibernate:
@Entity
@Where(clause = "deleted = false")
public class Company { ... }
```

### Versionado de facturas

Las facturas no se versionan directamente (la ley prohíbe modificar una factura firmada). En su lugar:

```
Factura original (FIRMADA) → se mantiene intacta
                            → se crea RECTIFICATIVA con referencia a la original

billing_records:
  Record 1: ALTA factura A/2026/001       (hash chain)
  Record 2: RECTIFICACION factura A/2026/001 → R/2026/001 (hash chain)
```

Esto ya está implementado en el modelo actual (`rectified_invoice_id`, `rectification_reason`).

### Particionado futuro

Cuando `invoices` supere ~10M filas (~2-3 años con 5.000 empresas):

```sql
-- Particionar por año fiscal
-- No implementar ahora, solo documentar la estrategia:

-- 1. Crear tabla particionada
CREATE TABLE invoices_partitioned (
    LIKE invoices INCLUDING ALL
) PARTITION BY RANGE (issue_date);

-- 2. Crear particiones por año
CREATE TABLE invoices_2026 PARTITION OF invoices_partitioned
    FOR VALUES FROM ('2026-01-01') TO ('2027-01-01');

-- 3. Migrar datos con pg_partman (extensión)
```

**Trigger de decisión**: query de listado > 200ms consistentemente.
**Beneficio**: queries fiscales típicas son por año → partition pruning automático.

---

## SECCIÓN 8 — Roadmap (25 días)

### Semana 1 (días 1-6): Auth + Infraestructura

| Día | Entregable | Detalle |
|---|---|---|
| 1 | Migración V2 | Tablas: companies, users, roles, memberships, login_events, refresh_tokens. ALTER tables existentes añadiendo company_id |
| 2 | JwtTokenProvider + SecurityConfig | JWT generation/validation, SecurityFilterChain con auth requerida, BCrypt password encoder |
| 3 | AuthController | POST /register, /login, /verify-2fa, /refresh, /logout, /switch-company |
| 4 | TenantContext + filtros | TenantFilter que extrae company_id del JWT, modifica queries automáticamente. RateLimitFilter |
| 5 | Multi-tenancy en repositorios | Actualizar todos los repos existentes para filtrar por company_id. Tests manuales de aislamiento |
| 6 | RBAC + permisos | PermissionEvaluator, @PreAuthorize en controllers, LoginAnomalyDetector |

**Entregable semana 1**: API autenticada, multi-tenant, con rate limiting. Un usuario puede registrarse, crear empresa, invitar usuarios, y crear facturas aisladas por empresa.

### Semana 2 (días 7-12): Hardening + Testing

| Día | Entregable | Detalle |
|---|---|---|
| 7 | Security headers + input validation | SecurityHeadersFilter, reforzar @Valid en todos los DTOs, SsrfProtectionService |
| 8 | Structured logging + Secret Manager | logback JSON config, SecretManagerService (local dev con .env, prod con GCP) |
| 9 | Unit tests core | ChainingServiceTest, ValidationServiceTest, InvoiceCreationServiceTest, ComplianceServiceTest (mínimo 30 tests) |
| 10 | Unit tests auth | JwtTokenProviderTest, LoginAnomalyDetectorTest, RateLimitFilterTest |
| 11 | Integration tests | Testcontainers setup, InvoiceApiIntegrationTest, AuthIntegrationTest, MultiTenancyIsolationTest |
| 12 | CI/CD pipeline | cloudbuild.yaml, Artifact Registry, deploy automático a staging. OWASP dependency check |

**Entregable semana 2**: Backend hardened con tests automatizados y pipeline CI/CD funcional. Cobertura > 70% en core.

### Semana 3 (días 13-18): TrueLayer prep + Monitoring

| Día | Entregable | Detalle |
|---|---|---|
| 13 | Migración V3 | Tablas: bank_consents, encrypted_bank_tokens, bank_data_access_logs, transactions |
| 14 | BankTokenEncryptionService | Cifrado/descifrado con Cloud KMS (mock en dev). BankConsentService interface |
| 15 | FraudDetectionService | Reglas de detección, integración con audit_events |
| 16 | Monitoring + alertas | Cloud Monitoring alerting policies, BusinessMetrics, custom dashboards |
| 17 | EventPublisher interface | DomainEvent modelo, LogEventPublisher, preparación Pub/Sub |
| 18 | API documentation | OpenAPI/Swagger config, documentar todos los endpoints |

**Entregable semana 3**: Backend preparado para TrueLayer, con monitoreo activo y alertas configuradas. Sistema antifraude básico operativo.

### Semana 4 (días 19-25): Stress test + Revisión + GCP Deploy

| Día | Entregable | Detalle |
|---|---|---|
| 19 | Cloud SQL + VPC setup | Crear proyecto GCP prod, Cloud SQL HA, VPC privada, Secret Manager secrets |
| 20 | Cloud Run deploy | Primer deploy a producción. Cloud Armor básico. DNS + TLS |
| 21 | Load test | k6 script, ejecutar contra staging. Verificar p95 < 500ms con 50 concurrent |
| 22 | Fix issues del load test | Optimizar queries lentas, ajustar connection pool, tuning |
| 23 | Security review | Revisar OWASP Top 10 manualmente. Penetration test básico con OWASP ZAP |
| 24 | DR test | Simular failover de Cloud SQL. Verificar backup/restore. Documentar runbook |
| 25 | Buffer + documentación | Completar gaps, actualizar README, documentar runbooks operacionales |

**Entregable semana 4**: Sistema desplegado en producción GCP, stress-tested, con DR verificado.

---

## Decisiones arquitectónicas — Resumen

| Decisión | Elegido | Descartado | Por qué |
|---|---|---|---|
| Compute | Cloud Run | GKE, Compute Engine | Serverless, sin ops, escala a 0 |
| Auth | JWT propio | Firebase Auth, Auth0 | Control total, sin coste por MAU, migrable |
| Multi-tenancy | Shared DB, row-level | DB por tenant, schema por tenant | Simple, suficiente para 5K empresas |
| KMS | Cloud KMS | Vault, local keys | Nativo GCP, auditable, rotación automática |
| CI/CD | Cloud Build | GitHub Actions, Jenkins | Nativo GCP, sin servidor extra |
| Monitoring | Cloud Monitoring | Datadog, Grafana Cloud | Nativo, integrado, tier gratis generoso |
| Load testing | k6 | JMeter, Gatling | Scripting limpio, CLI, gratis |
| DB | Cloud SQL PostgreSQL | AlloyDB, CockroachDB | Maduro, económico, HA nativa |
| Secrets | Secret Manager | Vault, .env files | Nativo GCP, versionado, IAM integrado |

---

## Coste estimado GCP (mensual)

| Servicio | Dev | Staging | Prod |
|---|---|---|---|
| Cloud Run | ~5€ | ~15€ | ~50-150€ |
| Cloud SQL | ~8€ (micro) | ~30€ | ~80-200€ (HA) |
| Secret Manager | ~0€ | ~0€ | ~1€ |
| Cloud KMS | ~0€ | ~0€ | ~5€ |
| Cloud Armor | N/A | N/A | ~15€ |
| Cloud Build | ~0€ | ~0€ | ~5€ |
| Logging/Monitoring | ~0€ | ~0€ | ~10-30€ |
| **Total** | **~13€** | **~45€** | **~170-400€** |

**Nota**: Cloud Run escala a cero. Con bajo tráfico inicial, prod puede costar ~170€/mes. Con 5.000 empresas activas, ~400€/mes. Esto es 10x más barato que GKE.
