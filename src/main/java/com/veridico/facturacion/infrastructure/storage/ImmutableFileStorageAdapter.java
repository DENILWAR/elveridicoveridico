package com.veridico.facturacion.infrastructure.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.veridico.facturacion.core.model.BillingRecord;
import com.veridico.facturacion.core.ports.out.HashProvider;
import com.veridico.facturacion.core.ports.out.ImmutableStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermission;
import java.time.Year;
import java.util.*;
import java.util.stream.Stream;

/**
 * Adaptador de almacenamiento inmutable basado en archivos.
 * Implementa WORM (Write Once Read Many) mediante permisos del sistema de archivos.
 */
@Component
@Slf4j
public class ImmutableFileStorageAdapter implements ImmutableStorage {

    @Value("${veridico.storage.immutable.path:/var/veridico/immutable}")
    private String storagePath;

    @Value("${veridico.storage.immutable.enabled:true}")
    private boolean enabled;

    private final HashProvider hashProvider;
    private final ObjectMapper objectMapper;

    public ImmutableFileStorageAdapter(HashProvider hashProvider) {
        this.hashProvider = hashProvider;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    @PostConstruct
    public void init() {
        if (!enabled) {
            log.warn("Immutable storage is DISABLED. Records will not be persisted to immutable storage.");
            return;
        }

        try {
            Files.createDirectories(Paths.get(storagePath));
            log.info("Immutable storage initialized at: {}", storagePath);
        } catch (IOException e) {
            log.error("Failed to initialize immutable storage at {}: {}", storagePath, e.getMessage());
        }
    }

    @Override
    public String store(BillingRecord record) {
        if (!enabled) {
            log.debug("Storage disabled, skipping store for record: {}", record.getId());
            return "DISABLED";
        }

        try {
            // 1. Generar ruta: {year}/{month}/{uuid}.json
            int year = Year.now().getValue();
            int month = record.getRecordTimestamp().atZone(java.time.ZoneOffset.UTC).getMonthValue();

            Path yearDir = Paths.get(storagePath, String.valueOf(year));
            Path monthDir = yearDir.resolve(String.format("%02d", month));
            Files.createDirectories(monthDir);

            String filename = record.getId().toString() + ".json";
            Path filePath = monthDir.resolve(filename);

            // 2. Serializar a JSON
            String json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(record);

            // 3. Escribir archivo
            Files.writeString(filePath, json, StandardOpenOption.CREATE_NEW);

            // 4. Cambiar permisos a solo lectura (WORM)
            makeImmutable(filePath);

            // 5. Crear checksum file
            String checksum = hashProvider.calculateHash(json);
            Path checksumPath = Paths.get(filePath.toString() + ".sha256");
            Files.writeString(checksumPath, checksum);
            makeImmutable(checksumPath);

            log.info("Record stored immutably at: {}", filePath);
            return filePath.toString();

        } catch (IOException e) {
            log.error("Failed to store record {}: {}", record.getId(), e.getMessage());
            throw new RuntimeException("Failed to store record immutably", e);
        }
    }

    @Override
    public Optional<BillingRecord> retrieve(UUID id) {
        if (!enabled) {
            return Optional.empty();
        }

        try {
            // Buscar archivo en todos los subdirectorios
            Path recordPath = findRecordFile(id);
            if (recordPath == null) {
                return Optional.empty();
            }

            String json = Files.readString(recordPath);
            BillingRecord record = objectMapper.readValue(json, BillingRecord.class);

            return Optional.of(record);

        } catch (IOException e) {
            log.error("Failed to retrieve record {}: {}", id, e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public Optional<BillingRecord> retrieveByHash(String hash) {
        if (!enabled) {
            return Optional.empty();
        }

        try {
            List<BillingRecord> all = listAll();
            return all.stream()
                    .filter(r -> r.getChainInfo() != null &&
                                 hash.equals(r.getChainInfo().getCurrentHash()))
                    .findFirst();
        } catch (Exception e) {
            log.error("Error retrieving by hash: {}", e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public List<BillingRecord> listAll() {
        if (!enabled) {
            return Collections.emptyList();
        }

        List<BillingRecord> records = new ArrayList<>();

        try (Stream<Path> paths = Files.walk(Paths.get(storagePath))) {
            paths.filter(Files::isRegularFile)
                 .filter(p -> p.toString().endsWith(".json"))
                 .forEach(path -> {
                     try {
                         String json = Files.readString(path);
                         BillingRecord record = objectMapper.readValue(json, BillingRecord.class);
                         records.add(record);
                     } catch (IOException e) {
                         log.warn("Could not read record from {}: {}", path, e.getMessage());
                     }
                 });
        } catch (IOException e) {
            log.error("Error listing records: {}", e.getMessage());
        }

        return records;
    }

    @Override
    public boolean verifyIntegrity(UUID id) {
        if (!enabled) {
            return true; // Si está deshabilitado, asumimos OK
        }

        try {
            Path recordPath = findRecordFile(id);
            if (recordPath == null) {
                return false;
            }

            // Leer contenido y checksum
            String json = Files.readString(recordPath);
            Path checksumPath = Paths.get(recordPath.toString() + ".sha256");

            if (!Files.exists(checksumPath)) {
                log.warn("Checksum file not found for record {}", id);
                return false;
            }

            String storedChecksum = Files.readString(checksumPath).trim();
            String calculatedChecksum = hashProvider.calculateHash(json);

            boolean valid = storedChecksum.equals(calculatedChecksum);

            if (!valid) {
                log.error("Integrity check FAILED for record {}!", id);
            }

            return valid;

        } catch (IOException e) {
            log.error("Error verifying integrity for {}: {}", id, e.getMessage());
            return false;
        }
    }

    @Override
    public StorageStats getStats() {
        if (!enabled) {
            return new StorageStats(0, 0, storagePath, false);
        }

        try {
            List<BillingRecord> all = listAll();
            long totalSize = Files.walk(Paths.get(storagePath))
                    .filter(Files::isRegularFile)
                    .mapToLong(p -> {
                        try {
                            return Files.size(p);
                        } catch (IOException e) {
                            return 0;
                        }
                    })
                    .sum();

            return new StorageStats(all.size(), totalSize, storagePath, true);

        } catch (IOException e) {
            log.error("Error getting stats: {}", e.getMessage());
            return new StorageStats(0, 0, storagePath, false);
        }
    }

    /**
     * Hace un archivo inmutable (solo lectura).
     */
    private void makeImmutable(Path path) throws IOException {
        try {
            // Intentar usar permisos POSIX (Unix/Linux/Mac)
            Set<PosixFilePermission> perms = new HashSet<>();
            perms.add(PosixFilePermission.OWNER_READ);
            perms.add(PosixFilePermission.GROUP_READ);
            perms.add(PosixFilePermission.OTHERS_READ);
            Files.setPosixFilePermissions(path, perms);
        } catch (UnsupportedOperationException e) {
            // Windows no soporta POSIX, usar setReadOnly
            File file = path.toFile();
            file.setReadOnly();
        }
    }

    /**
     * Busca el archivo de un registro por UUID.
     */
    private Path findRecordFile(UUID id) throws IOException {
        String filename = id.toString() + ".json";

        try (Stream<Path> paths = Files.walk(Paths.get(storagePath))) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().equals(filename))
                    .findFirst()
                    .orElse(null);
        }
    }
}
