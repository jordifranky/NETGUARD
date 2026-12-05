package com.netguard.dto;

import com.netguard.model.Severity;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SimulatedEventForm {

    @NotBlank(message = "La IP de origen es obligatoria")
    @Pattern(regexp = Patterns.IPV4, message = "Ingrese una dirección IPv4 válida")
    private String srcIp;

    @NotBlank(message = "La IP de destino es obligatoria")
    @Pattern(regexp = Patterns.IPV4, message = "Ingrese una dirección IPv4 válida")
    private String destIp;

    @Min(value = 0, message = "Puerto entre 0 y 65535")
    @Max(value = 65535, message = "Puerto entre 0 y 65535")
    private Integer srcPort;

    @Min(value = 0, message = "Puerto entre 0 y 65535")
    @Max(value = 65535, message = "Puerto entre 0 y 65535")
    private Integer destPort;

    @NotBlank(message = "Seleccione el protocolo")
    @Pattern(regexp = "TCP|UDP|ICMP", message = "Protocolo permitido: TCP, UDP o ICMP")
    private String protocol = "TCP";

    @NotBlank(message = "Seleccione el tipo de evento")
    @Pattern(regexp = "flow|alert|dns|http|tls", message = "Tipo de evento no permitido")
    private String eventType = "flow";

    @Size(max = 255, message = "Máximo 255 caracteres")
    private String signature;

    @NotNull(message = "Seleccione la gravedad")
    private Severity severity = Severity.LOW;

    @NotNull(message = "Indique la cantidad de eventos")
    @Min(value = 1, message = "Mínimo 1 evento")
    @Max(value = 200, message = "Máximo 200 eventos por solicitud")
    private Integer count = 1;

    // Incrementa puerto destino
    private boolean incrementDestPort;
}