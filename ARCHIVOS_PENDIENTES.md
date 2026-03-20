# Archivos Pendientes de Implementación

Este documento lista todos los archivos que necesitan ser implementados para completar el sistema.

## Estado Actual

✅ **Completado (~40%)**:
- Estructura de directorios
- Modelos de dominio
- Servicios core principales
- Puertos (interfaces)
- Esquema de base de datos
- Configuración Docker
- Documentación

⏳ **Pendiente (~60%)**:
- Capa de aplicación completa
- Adaptadores de infraestructura (JPA, AEAT, Storage)
- Controladores REST
- Tests

---

## 1. Core - Services (Pendientes)

### 1.1 InvoiceCreationService.java
**Path**: `core/service/InvoiceCreationService.java`

**Responsabilidad**: Orquestar la creación de facturas validadas.

**Pseudocódigo**:
```java
@Service
public class InvoiceCreationService {
    // Inyectar: ValidationService, SoftwareFingerprint

    public Invoice createInvoice(Invoice invoice) {
        // 1. Generar número completo (serie/año/número)
        // 2. Asignar software fingerprint
        // 3. Validar con ValidationService
        // 4. Calcular totales
        // 5. Asignar timestamps
        // 6. Estado inicial = BORRADOR
        // 7. Retornar factura lista para guardar
    }
}
```

### 1.2 InvoiceLifecycleService.java
**Path**: `core/service/InvoiceLifecycleService.java`

**Responsabilidad**: Gestionar transiciones de estado de facturas.

**Métodos**:
- `signInvoice(Invoice)` - BORRADOR → FIRMADA
- `sendToAeat(Invoice)` - FIRMADA → ENVIADA
- `rectifyInvoice(Invoice, Invoice)` - Marca como RECTIFICADA
- `cancelInvoice(Invoice)` - Marca como ANULADA
- `lockInvoice(Invoice)` - Marca como BLOQUEADA

### 1.3 BillingRecordService.java
**Path**: `core/service/BillingRecordService.java`

**Responsabilidad**: Generar registros de facturación inmutables.

**Pseudocódigo**:
```java
public BillingRecord createBillingRecord(Invoice invoice, BillingRecordType type) {
    // 1. Crear BillingRecord desde Invoice
    // 2. Obtener cadena hash (ChainingService)
    // 3. Firmar registro (SignatureProvider)
    // 4. Sellar temporalmente (TimeStampProvider)
    // 5. Generar QR (QrPayloadBuilder)
    // 6. Crear RetentionPolicy
    // 7. Guardar (inmutable)
}
```

### 1.4 AuditTrailService.java
**Path**: `core/service/AuditTrailService.java`

**Responsabilidad**: Registrar eventos de auditoría.

**Métodos**:
```java
void recordEvent(AuditEventType type, UUID entityId, String userId, String description);
void recordSuccess(AuditEventType type, UUID entityId);
void recordFailure(AuditEventType type, UUID entityId, String error);
```

### 1.5 RetentionService.java
**Path**: `core/service/RetentionService.java`

**Responsabilidad**: Gestionar conservación legal.

**Métodos**:
- `createRetentionPolicy(BillingRecord)` - Crear política
- `checkExpiration()` - Verificar registros expirados
- `lockRecord(BillingRecord)` - Bloquear para conservación
- `canBeArchived(BillingRecord)` - Verificar si puede archivarse

---

## 2. Core - Compliance (Pendientes)

### 2.1 ComplianceProfile.java
**Path**: `core/compliance/ComplianceProfile.java`

**Modelo**:
```java
public class ComplianceProfile {
    private ComplianceMode mode;
    private boolean requiresSignature;
    private boolean requiresTimestamp;
    private boolean requiresQr;
    private boolean sendToAeat;
    private int retentionYears;
}
```

### 2.2 ComplianceService.java
**Path**: `core/compliance/ComplianceService.java`

**Responsabilidad**: Centralizar reglas de cumplimiento.

**Métodos**:
```java
boolean requiresSignature(Invoice);
boolean requiresAeatSubmission(Invoice);
boolean canBeModified(Invoice);
List<String> checkCompliance(Invoice);
```

---

## 3. Application Layer - Use Cases (Pendientes)

Todos en: `application/usecase/`

### 3.1 CreateInvoiceService.java
```java
@Service
public class CreateInvoiceService implements CreateInvoiceUseCase {
    // Inyectar: InvoiceCreationService, InvoiceRepository, AuditTrailService

    @Transactional
    public InvoiceResponse execute(CreateInvoiceRequest request) {
        // 1. Convertir DTO → Domain
        // 2. Crear factura (InvoiceCreationService)
        // 3. Guardar en repositorio
        // 4. Registrar evento auditoría
        // 5. Retornar DTO
    }
}
```

### 3.2 RectifyInvoiceService.java
```java
@Service
public class RectifyInvoiceService {
    @Transactional
    public InvoiceResponse execute(UUID originalId, CreateInvoiceRequest rectification) {
        // 1. Cargar factura original
        // 2. Validar que puede rectificarse
        // 3. Crear factura rectificativa
        // 4. Vincular con original
        // 5. Crear BillingRecord tipo RECTIFICACION
        // 6. Actualizar estado original → RECTIFICADA
        // 7. Auditoría
    }
}
```

### 3.3 SignInvoiceService.java
```java
@Service
public class SignInvoiceService {
    @Transactional
    public void execute(UUID invoiceId) {
        // 1. Cargar factura
        // 2. Validar que está en BORRADOR
        // 3. Crear BillingRecord (tipo ALTA)
        // 4. Firmar y encadenar
        // 5. Cambiar estado → FIRMADA
        // 6. Auditoría
    }
}
```

### 3.4 CancelInvoiceService.java
Similar a RectifyInvoiceService pero crea registro tipo ANULACION.

### 3.5 SendToTaxAgencyService.java
```java
@Service
public class SendToTaxAgencyService {
    @Transactional
    public void execute(UUID invoiceId) {
        // 1. Verificar modo VERIFACTU
        // 2. Cargar factura + BillingRecord
        // 3. Enviar a AEAT (VerifactuClient)
        // 4. Actualizar con respuesta AEAT
        // 5. Cambiar estado → ENVIADA
        // 6. Auditoría
    }
}
```

### 3.6 ExportBillingRecordsService.java
```java
@Service
public class ExportBillingRecordsService {
    public byte[] execute(Instant from, Instant to) {
        // 1. Cargar registros del período
        // 2. Generar XMLs según formato AEAT
        // 3. Crear ZIP
        // 4. Firmar ZIP
        // 5. Marcar como exportado
        // 6. Auditoría
    }
}
```

### 3.7 GenerateAuditPackageService.java
Similar a ExportBillingRecordsService pero incluye eventos de auditoría.

---

## 4. Application Layer - DTOs (Pendientes)

Todos en: `application/dto/`

### 4.1 CreateInvoiceRequest.java
```java
public class CreateInvoiceRequest {
    private String series;
    private String number;
    private Instant issueDate;
    private String issuerNif;
    // ... todos los campos necesarios
    private List<InvoiceLineDTO> lines;
}
```

### 4.2 InvoiceResponse.java
```java
public class InvoiceResponse {
    private UUID id;
    private String fullNumber;
    private InvoiceStatus status;
    private BigDecimal totalAmount;
    private String qrBase64;
    // ... campos relevantes
}
```

### 4.3 BillingRecordDTO.java
### 4.4 AuditEventDTO.java
### 4.5 AuditPackageDTO.java

---

## 5. Infrastructure - JPA (Pendientes)

Todos en: `infrastructure/db/`

### 5.1 Entidades JPA

**JpaInvoiceEntity.java**:
```java
@Entity
@Table(name = "invoices")
public class JpaInvoiceEntity {
    @Id
    private UUID id;

    @Column(name = "series")
    private String series;

    @Enumerated(EnumType.STRING)
    private InvoiceStatus status;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL)
    private List<JpaInvoiceLineEntity> lines;

    // Mappers hacia/desde Invoice del dominio
    public Invoice toDomain() { ... }
    public static JpaInvoiceEntity fromDomain(Invoice invoice) { ... }
}
```

**Crear también**:
- `JpaInvoiceLineEntity.java`
- `JpaTaxLineEntity.java`
- `JpaBillingRecordEntity.java`
- `JpaAuditEventEntity.java`
- `JpaRetentionPolicyEntity.java`

### 5.2 Repositorios JPA

**JpaInvoiceRepositoryImpl.java**:
```java
@Repository
public class JpaInvoiceRepositoryImpl implements InvoiceRepository {

    @Autowired
    private JpaInvoiceJpaRepository jpaRepository;

    @Override
    public Invoice save(Invoice invoice) {
        JpaInvoiceEntity entity = JpaInvoiceEntity.fromDomain(invoice);
        JpaInvoiceEntity saved = jpaRepository.save(entity);
        return saved.toDomain();
    }

    // Implementar todos los métodos de InvoiceRepository
}

// Interface Spring Data JPA
interface JpaInvoiceJpaRepository extends JpaRepository<JpaInvoiceEntity, UUID> {
    Optional<JpaInvoiceEntity> findByFullNumber(String fullNumber);
    // ... query methods
}
```

**Crear también**:
- `JpaBillingRecordRepositoryImpl.java`
- `JpaAuditEventRepositoryImpl.java`

---

## 6. Infrastructure - Security (Pendientes)

Todos en: `infrastructure/security/`

### 6.1 XadesSignatureAdapter.java

**Responsabilidad**: Firma XAdES usando Bouncy Castle.

```java
@Component
public class XadesSignatureAdapter implements SignatureProvider {

    @Value("${veridico.signature.keystore.path}")
    private String keystorePath;

    @Value("${veridico.signature.keystore.password}")
    private String keystorePassword;

    private KeyStore keyStore;
    private PrivateKey privateKey;
    private Certificate certificate;

    @PostConstruct
    public void init() {
        // Cargar keystore
        // Cargar private key
        // Cargar certificado
    }

    @Override
    public String sign(String content) {
        // 1. Convertir content a bytes
        // 2. Calcular hash SHA-256
        // 3. Firmar con RSA/SHA-256
        // 4. Retornar en Base64
    }

    @Override
    public boolean verify(String content, String signature) {
        // Verificar firma con certificado público
    }
}
```

### 6.2 CertificateProvider.java
```java
@Component
public class CertificateProvider {
    public X509Certificate loadCertificate(String path);
    public PrivateKey loadPrivateKey(String path, String password);
    public boolean isCertificateValid(X509Certificate cert);
    public String getCertificateInfo(X509Certificate cert);
}
```

---

## 7. Infrastructure - Storage (Pendientes)

Todos en: `infrastructure/storage/`

### 7.1 ImmutableFileStorageAdapter.java

**Responsabilidad**: Almacenamiento WORM de registros.

```java
@Component
public class ImmutableFileStorageAdapter implements ImmutableStorage {

    @Value("${veridico.storage.immutable.path}")
    private String storagePath;

    public void store(BillingRecord record) {
        // 1. Serializar a JSON/XML
        // 2. Generar nombre único: {year}/{month}/{sequence}.json
        // 3. Escribir en filesystem
        // 4. Cambiar permisos a solo lectura
        // 5. Calcular checksum y guardar
    }

    public BillingRecord retrieve(UUID id) {
        // Leer y deserializar
        // Verificar checksum
    }
}
```

### 7.2 AuditExportService.java
```java
@Service
public class AuditExportService {
    public byte[] exportToZip(List<BillingRecord> records, List<AuditEvent> events) {
        // 1. Crear directorio temporal
        // 2. Generar XMLs individuales
        // 3. Crear index.xml
        // 4. Generar ZIP
        // 5. Firmar ZIP
        // 6. Limpiar temporal
    }
}
```

---

## 8. Infrastructure - AEAT (Pendientes)

Todos en: `infrastructure/aeat/`

### 8.1 VerifactuClient.java

```java
@Service
public class VerifactuClient implements TaxAgencyClient {

    @Value("${veridico.aeat.verifactu.endpoint}")
    private String aeatEndpoint;

    private final RestTemplate restTemplate;

    public AeatResponse submitBillingRecord(BillingRecord record) {
        // 1. Mapear a formato AEAT (VerifactuMapper)
        // 2. Crear petición HTTP
        // 3. Firmar con certificado AEAT
        // 4. Enviar POST
        // 5. Parsear respuesta
        // 6. Retornar resultado
    }

    public AeatResponse validateQr(String qrContent) {
        // Validar QR contra AEAT
    }
}
```

### 8.2 VerifactuMapper.java
```java
@Component
public class VerifactuMapper {
    public VerifactuPayload toAeatFormat(BillingRecord record) {
        // Mapear según especificaciones de la Orden HAC/1177/2024
    }
}
```

---

## 9. Infrastructure - Timestamp (Pendientes)

Todos en: `infrastructure/timestamp/`

### 9.1 Rfc3161TimeStampAdapter.java

```java
@Component
@ConditionalOnProperty(name = "veridico.timestamp.provider", havingValue = "RFC3161")
public class Rfc3161TimeStampAdapter implements TimeStampProvider {

    @Value("${veridico.timestamp.tsa-url}")
    private String tsaUrl;

    public TimeStampInfo generateTimestamp(String contentHash) {
        // 1. Crear TimeStampRequest RFC 3161
        // 2. Enviar a TSA
        // 3. Recibir TimeStampResponse
        // 4. Validar token
        // 5. Retornar TimeStampInfo
    }
}
```

### 9.2 SystemClockTimeStampAdapter.java
```java
@Component
@ConditionalOnProperty(name = "veridico.timestamp.provider", havingValue = "SYSTEM", matchIfMissing = true)
public class SystemClockTimeStampAdapter implements TimeStampProvider {
    public TimeStampInfo generateTimestamp(String contentHash) {
        return TimeStampInfo.builder()
            .timestamp(Instant.now())
            .authority("SYSTEM")
            .contentHash(contentHash)
            .build();
    }
}
```

---

## 10. API - Controllers (Pendientes)

Todos en: `api/` (crear directorio)

### 10.1 InvoiceController.java

```java
@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    @Autowired
    private CreateInvoiceService createInvoiceService;

    @Autowired
    private SignInvoiceService signInvoiceService;

    @PostMapping
    public ResponseEntity<InvoiceResponse> createInvoice(@RequestBody CreateInvoiceRequest request) {
        InvoiceResponse response = createInvoiceService.execute(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/sign")
    public ResponseEntity<Void> signInvoice(@PathVariable UUID id) {
        signInvoiceService.execute(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceResponse> getInvoice(@PathVariable UUID id) {
        // ...
    }

    @PostMapping("/{id}/rectify")
    public ResponseEntity<InvoiceResponse> rectify(
        @PathVariable UUID id,
        @RequestBody RectifyInvoiceRequest request
    ) {
        // ...
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Void> cancel(@PathVariable UUID id) {
        // ...
    }
}
```

### 10.2 BillingRecordController.java
```java
@RestController
@RequestMapping("/api/billing-records")
public class BillingRecordController {

    @GetMapping("/verify-chain")
    public ResponseEntity<ChainVerificationResponse> verifyChain() {
        boolean valid = chainingService.verifyChainIntegrity();
        return ResponseEntity.ok(new ChainVerificationResponse(valid, ...));
    }

    @GetMapping
    public ResponseEntity<Page<BillingRecordDTO>> list(Pageable pageable) {
        // ...
    }
}
```

### 10.3 AuditController.java
```java
@RestController
@RequestMapping("/api/audit")
public class AuditController {

    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@RequestBody ExportRequest request) {
        byte[] zipFile = exportService.execute(request.getFrom(), request.getTo());
        return ResponseEntity.ok()
            .header("Content-Disposition", "attachment; filename=audit.zip")
            .body(zipFile);
    }
}
```

---

## 11. Configuration (Pendientes)

### 11.1 SecurityConfig.java
```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf().disable()  // Para API REST
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/actuator/**").permitAll()
                .anyRequest().authenticated()
            )
            .httpBasic();
        return http.build();
    }
}
```

---

## 12. Tests (Pendientes)

### Tests Unitarios

En `src/test/java/.../core/service/`:
- `ChainingServiceTest.java`
- `ValidationServiceTest.java`
- `QrPayloadBuilderTest.java`

### Tests de Integración

En `src/test/java/.../infrastructure/`:
- `JpaInvoiceRepositoryTest.java`
- `HashProviderSHA256Test.java`
- `QrGeneratorAdapterTest.java`

### Tests de API

En `src/test/java/.../api/`:
- `InvoiceControllerTest.java`

---

## Prioridades de Implementación

### FASE 1 - MVP Funcional (Crítico)
1. ✅ JPA Entities + Repositories
2. ✅ Application Use Cases básicos (Create, Sign)
3. ✅ API Controllers básicos
4. ✅ HashProviderSHA256 (ya implementado)
5. ⏳ SignatureProvider básico

### FASE 2 - Cumplimiento Legal
6. ⏳ AuditTrailService
7. ⏳ RetentionService
8. ⏳ ImmutableStorage
9. ⏳ Export/Audit services

### FASE 3 - Integración AEAT (Opcional)
10. ⏳ VerifactuClient
11. ⏳ AEAT mappers

### FASE 4 - Producción
12. ⏳ Tests completos
13. ⏳ Security hardening
14. ⏳ Monitoring & logging
15. ⏳ Documentation

---

## Guía de Implementación Rápida

Para cada archivo:

1. **Copiar estructura** del archivo similar ya implementado
2. **Inyectar dependencias** necesarias
3. **Implementar lógica** siguiendo pseudocódigo
4. **Agregar logs** para auditoría
5. **Manejar errores** apropiadamente
6. **Escribir tests** básicos

---

## Ayuda y Recursos

- **Bouncy Castle**: https://www.bouncycastle.org/java.html
- **ZXing**: https://github.com/zxing/zxing
- **Spring Data JPA**: https://spring.io/projects/spring-data-jpa
- **RFC 3161**: https://www.ietf.org/rfc/rfc3161.txt

---

**Estimación**: ~3-5 días de desarrollo para completar todos los archivos pendientes.
