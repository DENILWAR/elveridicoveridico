package com.veridico.facturacion.application.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceLineDTO {

    @NotNull
    @Min(1)
    private Integer lineNumber;

    @NotBlank
    @Size(max = 1000)
    private String description;

    @NotNull
    @DecimalMin("0.0001")
    private BigDecimal quantity;

    @Size(max = 50)
    private String unit;

    @NotNull
    @DecimalMin("0.01")
    private BigDecimal unitPrice;

    @DecimalMin("0")
    @DecimalMax("100")
    private BigDecimal discountRate;

    @Size(max = 100)
    private String productCode;
}
