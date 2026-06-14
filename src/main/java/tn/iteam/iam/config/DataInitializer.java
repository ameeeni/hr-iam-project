package tn.iteam.iam.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.iteam.iam.entity.Permission;
import tn.iteam.iam.entity.Role;
import tn.iteam.iam.entity.User;
import tn.iteam.iam.repository.PermissionRepository;
import tn.iteam.iam.repository.RoleRepository;
import tn.iteam.iam.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        // --- Permissions ---
        Permission userRead    = createPermissionIfNotExists("USER_READ",    "Read users");
        Permission userWrite   = createPermissionIfNotExists("USER_WRITE",   "Create/Update users");
        Permission userDelete  = createPermissionIfNotExists("USER_DELETE",  "Delete users");
        Permission hrRead      = createPermissionIfNotExists("HR_READ",      "Read HR data");
        Permission hrWrite     = createPermissionIfNotExists("HR_WRITE",     "Write HR data");
        Permission hrDelete    = createPermissionIfNotExists("HR_DELETE",    "Delete HR data");

        // --- Roles matching enum: MANAGER, HR, EMPLOYEE ---
        Set<Permission> adminPerms = new HashSet<>();
        adminPerms.add(userRead); adminPerms.add(userWrite); adminPerms.add(userDelete);
        adminPerms.add(hrRead); adminPerms.add(hrWrite); adminPerms.add(hrDelete);
        Role adminRole = createRoleIfNotExists("ROLE_ADMIN", "Administrator", adminPerms);

        Set<Permission> managerPerms = new HashSet<>();
        managerPerms.add(userRead); managerPerms.add(hrRead); managerPerms.add(hrWrite);
        createRoleIfNotExists("ROLE_MANAGER", "Manager", managerPerms);

        Set<Permission> hrPerms = new HashSet<>();
        hrPerms.add(hrRead); hrPerms.add(hrWrite); hrPerms.add(hrDelete);
        createRoleIfNotExists("ROLE_HR", "Ressources Humaines", hrPerms);

        Set<Permission> employeePerms = new HashSet<>();
        employeePerms.add(userRead); employeePerms.add(hrRead);
        createRoleIfNotExists("ROLE_EMPLOYEE", "Employee", employeePerms);

        // --- Default Admin User ---
        if (!userRepository.existsByUsername("admin")) {
            Set<Role> adminRoles = new HashSet<>();
            adminRoles.add(adminRole);
            User admin = User.builder()
                    .username("admin")
                    .email("admin@iteam.tn")
                    .password(passwordEncoder.encode("Admin@1234"))
                    .roles(adminRoles)
                    .enabled(true)
                    .build();
            userRepository.save(admin);
            log.info("✅ Default admin user created: admin / Admin@1234");
        } else {
            log.info("ℹ️ Admin user already exists, skipping.");
        }
    }

    private Permission createPermissionIfNotExists(String name, String description) {
        return permissionRepository.findByName(name).orElseGet(() ->
            permissionRepository.save(Permission.builder().name(name).description(description).build())
        );
    }

    private Role createRoleIfNotExists(String name, String description, Set<Permission> permissions) {
        return roleRepository.findByName(name).orElseGet(() ->
            roleRepository.save(Role.builder().name(name).description(description).permissions(permissions).build())
        );
    }
}
