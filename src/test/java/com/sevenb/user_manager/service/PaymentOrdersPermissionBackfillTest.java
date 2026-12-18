package com.sevenb.user_manager.service;

import com.sevenb.user_manager.entity.PermissionEntity;
import com.sevenb.user_manager.entity.RoleEntity;
import com.sevenb.user_manager.repository.PermissionRepository;
import com.sevenb.user_manager.repository.RoleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentOrdersPermissionBackfillTest {

    private final PermissionRepository permissionRepository = mock(PermissionRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final PaymentOrdersPermissionBackfill backfill =
            new PaymentOrdersPermissionBackfill(permissionRepository, roleRepository);

    @Test
    void grantsAllMissingCodesToAdminAndSupervisor() {
        for (String code : PaymentOrdersPermissionBackfill.CODES) {
            when(permissionRepository.findById(code)).thenReturn(Optional.of(permission(code)));
        }

        RoleEntity admin = role("ADMIN", new HashSet<>());
        RoleEntity supervisor = role("SUPERVISOR", new HashSet<>(Set.of(permission("SALES_VIEW"))));
        when(roleRepository.findByNameIgnoreCaseIn(any())).thenReturn(List.of(admin, supervisor));
        when(roleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        backfill.run(new DefaultApplicationArguments());

        assertThat(admin.getPermissions()).extracting(PermissionEntity::getCode)
                .containsAll(PaymentOrdersPermissionBackfill.CODES);
        assertThat(supervisor.getPermissions()).extracting(PermissionEntity::getCode)
                .containsAll(PaymentOrdersPermissionBackfill.CODES);
        verify(roleRepository, times(PaymentOrdersPermissionBackfill.CODES.size() * 2)).save(any());
    }

    @Test
    void skipsCodesAlreadyGranted() {
        PermissionEntity view = permission("PAYMENT_ORDERS_VIEW");
        for (String code : PaymentOrdersPermissionBackfill.CODES) {
            when(permissionRepository.findById(code)).thenReturn(Optional.of(permission(code)));
        }

        RoleEntity admin = role("ADMIN", new HashSet<>(Set.of(view)));
        when(roleRepository.findByNameIgnoreCaseIn(any())).thenReturn(List.of(admin));
        when(roleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        backfill.run(new DefaultApplicationArguments());

        assertThat(admin.getPermissions()).extracting(PermissionEntity::getCode)
                .containsAll(PaymentOrdersPermissionBackfill.CODES);
        // VIEW already present → 7 saves (8 codes - 1)
        verify(roleRepository, times(PaymentOrdersPermissionBackfill.CODES.size() - 1)).save(admin);
    }

    @Test
    void skipsWhenAllPermissionsMissing() {
        for (String code : PaymentOrdersPermissionBackfill.CODES) {
            when(permissionRepository.findById(code)).thenReturn(Optional.empty());
        }
        when(roleRepository.findByNameIgnoreCaseIn(any())).thenReturn(List.of(role("ADMIN", new HashSet<>())));

        backfill.run(new DefaultApplicationArguments());

        verify(roleRepository, never()).save(any());
    }

    private static PermissionEntity permission(String code) {
        PermissionEntity p = new PermissionEntity();
        p.setCode(code);
        return p;
    }

    private static RoleEntity role(String name, Set<PermissionEntity> permissions) {
        RoleEntity role = new RoleEntity();
        role.setTenantId("t1");
        role.setName(name);
        role.setPermissions(permissions);
        return role;
    }
}
