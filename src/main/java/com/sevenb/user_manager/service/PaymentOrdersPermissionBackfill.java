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
 * Concede permisos de órdenes de pago / retenciones a roles ADMIN y SUPERVISOR existentes.
 * Corre después de {@link PermissionService}, que inserta los códigos en {@code permissions}.
 */
@Component
@Order(3)
public class PaymentOrdersPermissionBackfill implements ApplicationRunner {

    public static final List<String> CODES = List.of(
            "PAYMENT_ORDERS_VIEW",
            "PAYMENT_ORDERS_DRAFT",
            "PAYMENT_ORDERS_ISSUE",
            "PAYMENT_ORDERS_CONFIRM",
            "PAYMENT_ORDERS_VOID",
            "PAYMENT_ORDERS_WITHHOLDING_ADJUST",
            "RETENTION_CONFIG_MANAGE",
            "RETENTION_VIEW"
    );

    private static final Set<String> TARGET_ROLES = Set.of("ADMIN", "SUPERVISOR");

    private static final Logger log = LoggerFactory.getLogger(PaymentOrdersPermissionBackfill.class);

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;

    public PaymentOrdersPermissionBackfill(PermissionRepository permissionRepository,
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
            log.info("Backfill payment-orders/retención: {} asignaciones a roles ADMIN/SUPERVISOR", roleUpdates);
        }
    }
}
