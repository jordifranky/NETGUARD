package com.netguard.dto;

import com.netguard.model.Severity;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RuleForm {

    private boolean enabled;

    @NotNull(message = "Seleccione la gravedad")
    private Severity severity;

    @Min(value = 1, message = "El umbral mínimo es 1")
    @Max(value = 100000, message = "Umbral demasiado alto")
    private Integer threshold;

    @Min(value = 1, message = "La ventana mínima es 1 segundo")
    @Max(value = 86400, message = "La ventana máxima es 86400 segundos")
    private Integer windowSeconds;
}