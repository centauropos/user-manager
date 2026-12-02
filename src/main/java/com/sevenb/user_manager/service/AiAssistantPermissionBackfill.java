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
 * Concede {@code AI_ASSISTANT_USE} a roles ADMIN y SUPERVISOR existentes.
 * Corre después de {@link PermissionService}, que inserta el código en {@code permissions}.
 */
@Component
@Order(2)
public class AiAssistantPermissionBackfill implements ApplicationRunner {

    public static final String CODE = "AI_ASSISTANT_USE";
    private static final Set<String> TARGET_ROLES = Set.of("ADMIN", "SUPERVISOR");

    private static final Logger log = LoggerFactory.getLogger(AiAssistantPermissionBackfill.class);

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;

    public AiAssistantPermissionBackfill(PermissionRepository permissionRepository,
                                        RoleRepository roleRepository) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        PermissionEntity permission = permissionRepository.findById(CODE).orElse(null);
        if (permission == null) {
            log.warn("Permiso {} aún no existe; se omite el backfill", CODE);
            return;
        }

        List<RoleEntity> roles = roleRepository.findByNameIgnoreCaseIn(TARGET_ROLES);
        int updated = 0;
        for (RoleEntity role : roles) {
            boolean already = role.getPermissions().stream()
                    .anyMatch(p -> CODE.equals(p.getCode()));
            if (already) {
                continue;
            }
            role.getPermissions().add(permission);
            roleRepository.save(role);
            updated++;
        }
        if (updated > 0) {
            log.info("Backfill {}: concedido a {} roles ADMIN/SUPERVISOR", CODE, updated);
        }
    }
}
