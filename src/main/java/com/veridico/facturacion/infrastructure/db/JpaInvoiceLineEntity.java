package com.veridico.facturacion.infrastructure.db;

import com.veridico.facturacion.core.model.InvoiceLine;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Entidad JPA para líneas de factura.
 */
@Entity
@Table(name = "invoice_lines")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JpaInvoiceLineEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id", nullable = false)
    private JpaInvoiceEntity invoice;

    @Column(name = "line_number", nullable = false)
    private Integer lineNumber;

    @Column(name = "description", nullable = false, length = 1000)
    private String description;

    @Column(name = "quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal quantity;

    @Column(name = "unit", length = 50)
    private String unit;

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitPrice;

    @Column(name = "discount_rate", precision = 5, scale = 2)
    private BigDecimal discountRate;

    @Column(name = "discount_amount", precision = 19, scale = 2)
    private BigDecimal discountAmount;

    @Column(name = "net_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal netAmount;

    @Column(name = "tax_rate", precision = 5, scale = 2)
    private BigDecimal taxRate;

    @Column(name = "product_code", length = 100)
    private String productCode;

    /**
     * Convierte a modelo de dominio.
     */
    public InvoiceLine toDomain() {
        return InvoiceLine.builder()
                .lineNumber(lineNumber)
                .description(description)
                .quantity(quantity)
                .unit(unit)
                .unitPrice(unitPrice)
                .discountRate(discountRate)
                .discountAmount(discountAmount)
                .netAmount(netAmount)
                .taxRate(taxRate)
                .productCode(productCode)
                .build();
    }

    /**
     * Convierte desde modelo de dominio.
     */
    public static JpaInvoiceLineEntity fromDomain(InvoiceLine line, JpaInvoiceEntity invoice) {
        return JpaInvoiceLineEntity.builder()
                .invoice(invoice)
                .lineNumber(line.getLineNumber())
                .description(line.getDescription())
                .quantity(line.getQuantity())
                .unit(line.getUnit())
                .unitPrice(line.getUnitPrice())
                .discountRate(line.getDiscountRate())
                .discountAmount(line.getDiscountAmount())
                .netAmount(line.getNetAmount())
                .taxRate(line.getTaxRate())
                .productCode(line.getProductCode())
                .build();
    }
}
