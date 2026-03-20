package com.veridico.facturacion.infrastructure.db;

import com.veridico.facturacion.core.model.AuditEvent;
import com.veridico.facturacion.core.model.AuditEventType;
import com.veridico.facturacion.core.ports.out.AuditEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implementación JPA del repositorio de eventos de auditoría.
 */
@Repository
@RequiredArgsConstructor
@Slf4j
public class JpaAuditEventRepositoryImpl implements AuditEventRepository {

    private final SpringDataAuditEventRepository jpaRepository;

    @Override
    public AuditEvent save(AuditEvent event) {
        log.debug("Saving audit event: {} for entity {}", event.getEventType(), event.getEntityId());
        JpaAuditEventEntity entity = JpaAuditEventEntity.fromDomain(event);
        JpaAuditEventEntity saved = jpaRepository.save(entity);
        return saved.toDomain();
    }

    @Override
    public Optional<AuditEvent> findById(UUID id) {
        return jpaRepository.findById(id)
                .map(JpaAuditEventEntity::toDomain);
    }

    @Override
    public List<AuditEvent> findByEntityId(UUID entityId) {
        return jpaRepository.findByEntityIdOrderByTimestampDesc(entityId).stream()
                .map(JpaAuditEventEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<AuditEvent> findByEventType(AuditEventType eventType) {
        return jpaRepository.findByEventTypeOrderByTimestampDesc(eventType).stream()
                .map(JpaAuditEventEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<AuditEvent> findByDateRange(Instant from, Instant to) {
        return jpaRepository.findByTimestampBetweenOrderByTimestampDesc(from, to).stream()
                .map(JpaAuditEventEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<AuditEvent> findByUserId(String userId) {
        return jpaRepository.findByUserIdOrderByTimestampDesc(userId).stream()
                .map(JpaAuditEventEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<AuditEvent> findNotExported() {
        return jpaRepository.findByExportedFalseOrderByTimestampAsc().stream()
                .map(JpaAuditEventEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long count() {
        return jpaRepository.count();
    }

    @Override
    public long countByEntityId(UUID entityId) {
        return jpaRepository.countByEntityId(entityId);
    }
}

/**
 * Interface Spring Data JPA para AuditEvent.
 */
interface SpringDataAuditEventRepository extends JpaRepository<JpaAuditEventEntity, UUID> {
    List<JpaAuditEventEntity> findByEntityIdOrderByTimestampDesc(UUID entityId);
    List<JpaAuditEventEntity> findByEventTypeOrderByTimestampDesc(AuditEventType eventType);
    List<JpaAuditEventEntity> findByTimestampBetweenOrderByTimestampDesc(Instant from, Instant to);
    List<JpaAuditEventEntity> findByUserIdOrderByTimestampDesc(String userId);
    List<JpaAuditEventEntity> findByExportedFalseOrderByTimestampAsc();
    long countByEntityId(UUID entityId);
}
