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
public class TaxLineDTO {

    @NotBlank
    @Size(max = 50)
    private String taxType; // IVA, IRPF, RE, etc.

    @Size(max = 255)
    private String description;

    @NotNull
    @DecimalMin("0")
    private BigDecimal taxableBase;

    @NotNull
    @DecimalMin("0")
    @DecimalMax("100")
    private BigDecimal taxRate;

    @Builder.Default
    private boolean isWithheld = false;
}
