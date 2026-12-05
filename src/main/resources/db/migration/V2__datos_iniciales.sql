-- NETGUARD - Datos iniciales.
-- Reglas de detección con umbrales por defecto (editables desde Configuración).
INSERT INTO detection_rules (code, name, description, enabled, severity, threshold, window_seconds) VALUES
('SURICATA_ALERT', 'Alerta proveniente de Suricata',
 'Genera una alerta cuando el evento contiene información de alerta (event_type = alert).',
 TRUE, 'MEDIUM', NULL, NULL),
('PORT_SCAN', 'Posible escaneo de puertos',
 'Una misma IP de origen contacta varios puertos de destino distintos en un periodo corto.',
 TRUE, 'HIGH', 10, 60),
('REPEATED_CONNECTIONS', 'Conexiones repetitivas',
 'Una misma IP de origen genera una cantidad inusual de eventos en un intervalo definido.',
 TRUE, 'MEDIUM', 20, 60);

-- DATOS DE PRUEBA [DEMO]: dispositivos ficticios con IPs reservadas para documentación (RFC 5737).
-- No corresponden a equipos reales. Reemplazar por los dispositivos del laboratorio autorizado.
INSERT INTO devices (name, ip_address, mac_address, device_type, status, registered_at) VALUES
('[DEMO] Servidor de laboratorio', '192.0.2.10',    NULL, 'SERVER',      'ACTIVE', CURRENT_TIMESTAMP),
('[DEMO] Estación de trabajo 1',   '198.51.100.20', NULL, 'WORKSTATION', 'ACTIVE', CURRENT_TIMESTAMP),
('[DEMO] Router de laboratorio',   '203.0.113.1',   NULL, 'ROUTER',      'ACTIVE', CURRENT_TIMESTAMP),
('[DEMO] Equipo atacante simulado','203.0.113.50',  NULL, 'OTHER',       'INACTIVE', CURRENT_TIMESTAMP);
