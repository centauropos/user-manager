package com.sevenb.user_manager.service;

import com.sevenb.user_manager.entity.PermissionEntity;
import com.sevenb.user_manager.entity.RoleEntity;
import com.sevenb.user_manager.repository.PermissionRepository;
import com.sevenb.user_manager.repository.RoleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Concede permisos de notas de crédito a roles ADMIN, SUPERVISOR y CAJERO existentes.
 * Corre después de {@link PermissionService}, que inserta los códigos en {@code permissions}.
 */
@Component
@Order(4)
public class CreditNotesPermissionBackfill implements ApplicationRunner {

    public static final List<String> CODES = List.of(
            "CREDIT_NOTES_VIEW",
            "CREDIT_NOTES_CREATE"
    );

    private static final Set<String> TARGET_ROLES = Set.of("ADMIN", "SUPERVISOR", "CAJERO");

    private static final Logger log = LoggerFactory.getLogger(CreditNotesPermissionBackfill.class);

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;

    public CreditNotesPermissionBackfill(PermissionRepository permissionRepository,
                                         RoleRepository roleRepository) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<RoleEntity> roles = roleRepository.findByNameIgnoreCaseIn(TARGET_ROLES);
        if (roles.isEmpty()) {
            return;
        }

        int roleUpdates = 0;
        for (String code : CODES) {
            PermissionEntity permission = permissionRepository.findById(code).orElse(null);
            if (permission == null) {
                log.warn("Permiso {} aún no existe; se omite el backfill", code);
                continue;
            }
            for (RoleEntity role : roles) {
                boolean already = role.getPermissions().stream()
                        .anyMatch(p -> code.equals(p.getCode()));
                if (already) {
                    continue;
                }
                role.getPermissions().add(permission);
                roleRepository.save(role);
                roleUpdates++;
            }
        }
        if (roleUpdates > 0) {
            log.info("Backfill notas de crédito: {} asignaciones a roles ADMIN/SUPERVISOR/CAJERO", roleUpdates);
        }
    }
}
