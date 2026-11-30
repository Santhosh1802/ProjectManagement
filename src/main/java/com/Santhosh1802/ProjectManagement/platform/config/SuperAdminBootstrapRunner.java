package com.Santhosh1802.ProjectManagement.platform.config;

import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.users.entity.UserRole;
import com.Santhosh1802.ProjectManagement.workspace.service.WorkspaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;

/**
 * Idempotent startup runner that ensures a platform SUPER_ADMIN account exists
 * when configured via app.super-admin.email / app.super-admin.password.
 */
@Component
@Order(2)
public class SuperAdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SuperAdminBootstrapRunner.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final WorkspaceService workspaceService;
    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;

    @Value("${app.super-admin.email:}")
    private String superAdminEmail;

    @Value("${app.super-admin.password:}")
    private String superAdminPassword;

    @Value("${app.super-admin.first-name:Super}")
    private String superAdminFirstName;

    @Value("${app.super-admin.last-name:Admin}")
    private String superAdminLastName;

    public SuperAdminBootstrapRunner(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            WorkspaceService workspaceService,
            JdbcTemplate jdbcTemplate,
            DataSource dataSource
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.workspaceService = workspaceService;
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensurePostgresEnumCheckConstraints();

        if (superAdminEmail == null || superAdminEmail.isBlank()) {
            return;
        }

        String normalizedEmail = superAdminEmail.trim().toLowerCase();
        User existing = userRepository.findByEmail(normalizedEmail).orElse(null);

        if (existing != null) {
            boolean updated = false;
            if (existing.getUserRole() != UserRole.SUPER_ADMIN) {
                existing.setUserRole(UserRole.SUPER_ADMIN);
                updated = true;
            }
            if (!Boolean.TRUE.equals(existing.getIsActive())) {
                existing.setIsActive(true);
                updated = true;
            }
            if (!Boolean.TRUE.equals(existing.getEmailVerified())) {
                existing.setEmailVerified(true);
                updated = true;
            }
            if (updated) {
                userRepository.save(existing);
                log.info("[SuperAdmin Bootstrap] Promoted/verified existing user {} as SUPER_ADMIN.", normalizedEmail);
            }
            workspaceService.provisionPersonalWorkspace(existing);
            return;
        }

        if (superAdminPassword == null || superAdminPassword.isBlank()) {
            log.warn("[SuperAdmin Bootstrap] app.super-admin.email is set, but app.super-admin.password is blank; skipping creation.");
            return;
        }

        User superAdmin = new User();
        superAdmin.setFirstName(superAdminFirstName);
        superAdmin.setLastName(superAdminLastName);
        superAdmin.setEmail(normalizedEmail);
        superAdmin.setPassword(passwordEncoder.encode(superAdminPassword));
        superAdmin.setUserRole(UserRole.SUPER_ADMIN);
        superAdmin.setIsActive(true);
        superAdmin.setEmailVerified(true);

        User saved = userRepository.save(superAdmin);
        workspaceService.provisionPersonalWorkspace(saved);
        log.info("[SuperAdmin Bootstrap] Seeded platform SUPER_ADMIN account: {}", normalizedEmail);
    }

    private void ensurePostgresEnumCheckConstraints() {
        try (Connection conn = dataSource.getConnection()) {
            String dbProduct = conn.getMetaData().getDatabaseProductName();
            if (dbProduct == null || !dbProduct.toLowerCase().contains("postgresql")) {
                return;
            }
            jdbcTemplate.execute("ALTER TABLE users DROP CONSTRAINT IF EXISTS users_user_role_check");
            jdbcTemplate.execute("ALTER TABLE users ADD CONSTRAINT users_user_role_check CHECK (user_role IN ('SUPER_ADMIN', 'ADMIN', 'USER', 'MANAGER'))");

            jdbcTemplate.execute("ALTER TABLE notifications DROP CONSTRAINT IF EXISTS notifications_type_check");
            jdbcTemplate.execute("ALTER TABLE notifications ADD CONSTRAINT notifications_type_check CHECK (type IN ('TASK_ASSIGNED', 'TASK_STATUS_CHANGED', 'TASK_COMMENT_ADDED', 'COMMENT_MENTIONED', 'PROJECT_MEMBER_ADDED'))");
        } catch (Exception e) {
            log.warn("[SuperAdmin Bootstrap] Could not update PostgreSQL check constraints: {}", e.getMessage());
        }
    }
}
