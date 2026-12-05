package com.netguard.config;

import com.netguard.model.Role;
import com.netguard.model.User;
import com.netguard.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String PLACEHOLDER = "CAMBIAR_ESTA_CLAVE";

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final NetguardProperties properties;

    public DataInitializer(UserRepository users, PasswordEncoder encoder, NetguardProperties properties) {
        this.users = users;
        this.encoder = encoder;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        NetguardProperties.Credentials admin = properties.admin();
        if (!admin.isConfigured()) {
            if (users.count() == 0) {
                throw new IllegalStateException("No hay usuarios y faltan NETGUARD_ADMIN_USERNAME / "
                        + "NETGUARD_ADMIN_PASSWORD. Defínalas en el entorno o en el archivo .env (ver .env.example).");
            }
        } else {
            createOrSyncPassword(admin, Role.ADMIN);
        }
        if (properties.analyst().isConfigured()) {
            createOrSyncPassword(properties.analyst(), Role.ANALYST);
        }
    }

    private void createOrSyncPassword(NetguardProperties.Credentials credentials, Role role) {
        String username = credentials.username().trim();
        if (credentials.password().length() < 8 || PLACEHOLDER.equals(credentials.password())) {
            throw new IllegalStateException("La contraseña de " + username
                    + " debe tener al menos 8 caracteres y no puede ser el valor de ejemplo.");
        }
        User existing = users.findByUsername(username).orElse(null);
        if (existing != null) {
            if (!encoder.matches(credentials.password(), existing.getPassword())) {
                existing.setPasswordHash(encoder.encode(credentials.password()));
                users.save(existing);
                log.info("Contraseña actualizada con BCrypt para el usuario existente '{}' (rol {})",
                        existing.getUsername(), existing.getRole());
            }
            return;
        }
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(encoder.encode(credentials.password()));
        user.setRole(role);
        users.save(user);
        log.info("Usuario inicial '{}' creado con rol {}", user.getUsername(), role);
    }
}
