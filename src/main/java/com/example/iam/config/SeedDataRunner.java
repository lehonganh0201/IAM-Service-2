package com.example.iam.config;

import com.example.iam.common.RoleCodes;
import com.example.iam.role.Role;
import com.example.iam.role.RoleRepository;
import com.example.iam.user.User;
import com.example.iam.user.UserRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Component
public class SeedDataRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SeedDataRunner.class);
    private final AppProperties properties;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public SeedDataRunner(AppProperties properties, UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.getSeed().isEnabled()) return;
        AppProperties.Admin admin = properties.getSeed().getAdmin();
        if (!StringUtils.hasText(admin.getPassword())) {
            log.warn("APP_ADMIN_PASSWORD is empty. Skipping local admin user seed.");
            return;
        }
        if (userRepository.existsByUsernameIgnoreCaseAndDeletedFalse(admin.getUsername())) return;
        Role userManager = roleRepository.findByCodeIgnoreCaseAndDeletedFalse(RoleCodes.USER_MANAGER).orElseThrow();
        Role systemAdmin = roleRepository.findByCodeIgnoreCaseAndDeletedFalse(RoleCodes.SYSTEM_ADMIN).orElseThrow();
        User user = new User();
        user.setUsername(admin.getUsername().trim());
        user.setEmail(admin.getEmail().trim().toLowerCase(Locale.ROOT));
        user.setFullName(admin.getFullName().trim());
        user.setPasswordHash(passwordEncoder.encode(admin.getPassword()));
        user.getRoles().add(userManager);
        user.getRoles().add(systemAdmin);
        userRepository.save(user);
        log.info("Seeded local admin user username={}", user.getUsername());
    }
}
