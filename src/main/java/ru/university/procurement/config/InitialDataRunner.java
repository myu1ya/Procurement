package ru.university.procurement.config;

import java.util.HashSet;
import java.util.Set;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import ru.university.procurement.model.Permission;
import ru.university.procurement.model.Role;
import ru.university.procurement.model.User;
import ru.university.procurement.repository.PermissionRepository;
import ru.university.procurement.repository.RoleRepository;
import ru.university.procurement.repository.UserRepository;

@Component
@RequiredArgsConstructor
@Profile("!test")
public class InitialDataRunner implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final PermissionRepository permissionRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        createPermissionsIfNotExists();
        createRolesIfNotExists();
        createUsersIfNotExists();
        assignRole("user", "BUYER");
        assignRole("manager", "PROCUREMENT_APPROVER");
    }

    public void createUsersIfNotExists() {
        if (!userRepository.findAll().isEmpty())
            return;
       
        Role roleAdmin = roleRepository.findByTitle("ADMIN").orElseThrow();
        Role roleUser = roleRepository.findByTitle("USER").orElseThrow();
        Role roleManager = roleRepository.findByTitle("MANAGER").orElseThrow();

        User admin = User.builder()
                .userName("admin")
                .password(passwordEncoder.encode("admin"))
                .roles(new HashSet<>(Set.of(roleAdmin))) 
                .build();
        userRepository.save(admin);

        User user = User.builder()
                .userName("user")
                .password(passwordEncoder.encode("user"))
                .roles(new HashSet<>(Set.of(roleUser)))
                .build();
        userRepository.save(user);

        User manager = User.builder()
                .userName("manager")
                .password(passwordEncoder.encode("manager"))
                .roles(new HashSet<>(Set.of(roleManager)))
                .build();
        userRepository.save(manager);
    }

    private void createRolesIfNotExists() {
        Permission supplierRead = permission("supplier", "read");
        Permission supplierWrite = permission("supplier", "write");
        Permission supplierDelete = permission("supplier", "delete");
        Permission procurementRead = permission("procurement", "read");
        Permission procurementWrite = permission("procurement", "write");
        Permission procurementApprove = permission("procurement", "approve");
        Permission procurementDelete = permission("procurement", "delete");

        saveRole("USER", Set.of(supplierRead));
        saveRole("MODERATOR", Set.of());
        saveRole("MANAGER", Set.of(supplierRead, supplierWrite));
        saveRole("BUYER", Set.of(supplierRead, procurementRead, procurementWrite));
        saveRole("PROCUREMENT_APPROVER", Set.of(supplierRead, procurementRead, procurementApprove));
        saveRole("ADMIN", Set.of(supplierRead, supplierWrite, supplierDelete,
                procurementRead, procurementWrite, procurementApprove, procurementDelete));
    }

    private Permission permission(String resource, String operation) {
        return permissionRepository.findByPermissionAndOperation(resource, operation)
                .orElseThrow();
    }

    private void saveRole(String title, Set<Permission> permissions) {
        Role role = roleRepository.findByTitle(title)
                .orElseGet(() -> Role.builder().title(title).build());
        role.getPermissions().addAll(permissions);
        roleRepository.save(role);
    }

    private void assignRole(String username, String roleTitle) {
        userRepository.findByUserName(username).ifPresent(user -> {
            Role role = roleRepository.findByTitle(roleTitle).orElseThrow();
            if (user.getRoles().add(role)) {
                userRepository.save(user);
            }
        });
    }

    private void createPermissionsIfNotExists() {
        createPermission("supplier", "read");
        createPermission("supplier", "write");
        createPermission("supplier", "delete");
        createPermission("procurement", "read");
        createPermission("procurement", "write");
        createPermission("procurement", "approve");
        createPermission("procurement", "delete");
    }

    private void createPermission(String resource, String operation) {
        if (permissionRepository.findByPermissionAndOperation(resource, operation).isEmpty()) {
            permissionRepository.save(Permission.builder().permission(resource).operation(operation).build());
        }
    }
}
