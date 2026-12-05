package com.netguard.dto;

import com.netguard.model.DeviceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DeviceForm {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String name;

    @NotBlank(message = "La dirección IP es obligatoria")
    @Pattern(regexp = Patterns.IPV4, message = "Ingrese una dirección IPv4 válida")
    private String ipAddress;

    @Pattern(regexp = Patterns.OPTIONAL_MAC, message = "Formato esperado: AA:BB:CC:DD:EE:FF")
    private String macAddress;

    @NotNull(message = "Seleccione el tipo de dispositivo")
    private DeviceType deviceType = DeviceType.WORKSTATION;
}