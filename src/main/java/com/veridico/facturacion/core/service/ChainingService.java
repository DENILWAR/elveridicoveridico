package com.veridico.facturacion.core.service;

import com.veridico.facturacion.core.model.BillingChainInfo;
import com.veridico.facturacion.core.model.BillingRecord;
import com.veridico.facturacion.core.ports.out.BillingRecordRepository;
import com.veridico.facturacion.core.ports.out.HashProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Servicio de encadenamiento de registros de facturación.
 *
 * Implementa la cadena hash (blockchain-like) según Orden HAC/1177/2024.
 * Cada registro contiene el hash del registro anterior, creando una cadena
 * inmutable que detecta cualquier alteración.
 *
 * CRÍTICO PARA AUDITORÍA: La integridad de esta cadena es verificable
 * por la AEAT en cualquier momento.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ChainingService {

    private final BillingRecordRepository billingRecordRepository;
    private final HashProvider hashProvider;

    /**
     * Crea la información de encadenamiento para un nuevo registro.
     *
     * @param record El registro que se va a encadenar
     * @return Información de cadena con hash actual y anterior
     */
    public BillingChainInfo createChainInfo(BillingRecord record) {
        log.debug("Creating chain info for record: {}", record.getInvoiceNumber());

        // Obtener el último registro de la cadena
        BillingRecord previousRecord = billingRecordRepository.findLastRecord()
                .orElse(null);

        String previousHash;
        Long sequenceNumber;

        if (previousRecord == null) {
            // Primer registro: usar hash génesis
            previousHash = BillingChainInfo.GENESIS_HASH;
            sequenceNumber = 1L;
            log.info("Creating first record in chain with genesis hash");
        } else {
            // Usar el hash del registro anterior
            previousHash = previousRecord.getChainInfo().getCurrentHash();
            sequenceNumber = previousRecord.getChainInfo().getSequenceNumber() + 1;
            log.debug("Chaining to previous record #{} with hash: {}",
                    sequenceNumber - 1, previousHash);
        }

        // Calcular el hash del registro actual
        String currentHash = calculateRecordHash(record, previousHash);

        return BillingChainInfo.builder()
                .currentHash(currentHash)
                .previousHash(previousHash)
                .sequenceNumber(sequenceNumber)
                .hashAlgorithm("SHA-256")
                .build();
    }

    /**
     * Calcula el hash de un registro.
     *
     * El hash se calcula sobre:
     * - Tipo de registro
     * - Número de factura
     * - Timestamp
     * - NIFs (emisor y receptor)
     * - Importes
     * - Hash anterior (enlace con N-1)
     */
    private String calculateRecordHash(BillingRecord record, String previousHash) {
        // Temporalmente asignar el hash anterior para el cálculo
        BillingChainInfo tempChainInfo = BillingChainInfo.builder()
                .previousHash(previousHash)
                .build();

        record.setChainInfo(tempChainInfo);

        // Obtener el contenido encadenable
        String chainableContent = record.getChainableContent();

        // Calcular hash SHA-256
        String hash = hashProvider.calculateHash(chainableContent);

        log.debug("Calculated hash for record {}: {}", record.getInvoiceNumber(), hash);

        return hash;
    }

    /**
     * Verifica la integridad de la cadena completa.
     *
     * Recorre todos los registros y verifica que cada hash coincida
     * con el calculado y que el encadenamiento sea correcto.
     *
     * @return true si la cadena es íntegra, false si hay alteraciones
     */
    public boolean verifyChainIntegrity() {
        log.info("Starting chain integrity verification");

        var allRecords = billingRecordRepository.findAllOrdered();

        if (allRecords.isEmpty()) {
            log.info("No records to verify");
            return true;
        }

        String expectedPreviousHash = BillingChainInfo.GENESIS_HASH;

        for (BillingRecord record : allRecords) {
            BillingChainInfo chainInfo = record.getChainInfo();

            // Verificar que el hash anterior coincide
            if (!expectedPreviousHash.equals(chainInfo.getPreviousHash())) {
                log.error("Chain broken at record {}: expected previous hash {}, found {}",
                        record.getInvoiceNumber(),
                        expectedPreviousHash,
                        chainInfo.getPreviousHash());
                return false;
            }

            // Recalcular el hash y verificar que coincide
            String recalculatedHash = calculateRecordHash(record, expectedPreviousHash);

            if (!recalculatedHash.equals(chainInfo.getCurrentHash())) {
                log.error("Hash mismatch at record {}: expected {}, found {}",
                        record.getInvoiceNumber(),
                        recalculatedHash,
                        chainInfo.getCurrentHash());
                return false;
            }

            // El hash actual se convierte en el esperado anterior para el siguiente
            expectedPreviousHash = chainInfo.getCurrentHash();

            log.debug("Record {} verified successfully", record.getInvoiceNumber());
        }

        log.info("Chain integrity verified successfully. Total records: {}", allRecords.size());
        return true;
    }

    /**
     * Obtiene el último hash de la cadena.
     */
    public String getLastChainHash() {
        return billingRecordRepository.findLastRecord()
                .map(r -> r.getChainInfo().getCurrentHash())
                .orElse(BillingChainInfo.GENESIS_HASH);
    }

    /**
     * Obtiene el próximo número de secuencia.
     */
    public Long getNextSequenceNumber() {
        return billingRecordRepository.findLastRecord()
                .map(r -> r.getChainInfo().getSequenceNumber() + 1)
                .orElse(1L);
    }
}
