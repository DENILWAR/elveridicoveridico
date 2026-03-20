package com.veridico.facturacion.infrastructure.db;

import com.veridico.facturacion.core.model.TaxLine;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Entidad JPA para líneas de impuestos.
 */
@Entity
@Table(name = "tax_lines")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JpaTaxLineEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id", nullable = false)
    private JpaInvoiceEntity invoice;

    @Column(name = "tax_type", nullable = false, length = 50)
    private String taxType;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "taxable_base", nullable = false, precision = 19, scale = 2)
    private BigDecimal taxableBase;

    @Column(name = "tax_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRate;

    @Column(name = "tax_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal taxAmount;

    @Column(name = "is_withheld", nullable = false)
    private boolean isWithheld;

    /**
     * Convierte a modelo de dominio.
     */
    public TaxLine toDomain() {
        return TaxLine.builder()
                .taxType(taxType)
                .description(description)
                .taxableBase(taxableBase)
                .taxRate(taxRate)
                .taxAmount(taxAmount)
                .isWithheld(isWithheld)
                .build();
    }

    /**
     * Convierte desde modelo de dominio.
     */
    public static JpaTaxLineEntity fromDomain(TaxLine tax, JpaInvoiceEntity invoice) {
        return JpaTaxLineEntity.builder()
                .invoice(invoice)
                .taxType(tax.getTaxType())
                .description(tax.getDescription())
                .taxableBase(tax.getTaxableBase())
                .taxRate(tax.getTaxRate())
                .taxAmount(tax.getTaxAmount())
                .isWithheld(tax.isWithheld())
                .build();
    }
}
