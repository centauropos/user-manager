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

class CreditNotesPermissionBackfillTest {

    private final PermissionRepository permissionRepository = mock(PermissionRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final CreditNotesPermissionBackfill backfill =
            new CreditNotesPermissionBackfill(permissionRepository, roleRepository);

    @Test
    void grantsCodesToAdminSupervisorAndCajero() {
        for (String code : CreditNotesPermissionBackfill.CODES) {
            when(permissionRepository.findById(code)).thenReturn(Optional.of(permission(code)));
        }

        RoleEntity admin = role("ADMIN", new HashSet<>());
        RoleEntity supervisor = role("SUPERVISOR", new HashSet<>());
        RoleEntity cajero = role("CAJERO", new HashSet<>(Set.of(permission("SALES_VIEW"))));
        when(roleRepository.findByNameIgnoreCaseIn(any())).thenReturn(List.of(admin, supervisor, cajero));
        when(roleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        backfill.run(new DefaultApplicationArguments());

        assertThat(admin.getPermissions()).extracting(PermissionEntity::getCode)
                .containsAll(CreditNotesPermissionBackfill.CODES);
        assertThat(supervisor.getPermissions()).extracting(PermissionEntity::getCode)
                .containsAll(CreditNotesPermissionBackfill.CODES);
        assertThat(cajero.getPermissions()).extracting(PermissionEntity::getCode)
                .containsAll(CreditNotesPermissionBackfill.CODES);
        verify(roleRepository, times(CreditNotesPermissionBackfill.CODES.size() * 3)).save(any());
    }

    @Test
    void skipsCodesAlreadyGranted() {
        PermissionEntity view = permission("CREDIT_NOTES_VIEW");
        for (String code : CreditNotesPermissionBackfill.CODES) {
            when(permissionRepository.findById(code)).thenReturn(Optional.of(permission(code)));
        }

        RoleEntity admin = role("ADMIN", new HashSet<>(Set.of(view)));
        when(roleRepository.findByNameIgnoreCaseIn(any())).thenReturn(List.of(admin));
        when(roleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        backfill.run(new DefaultApplicationArguments());

        verify(roleRepository, times(CreditNotesPermissionBackfill.CODES.size() - 1)).save(admin);
    }

    @Test
    void skipsWhenPermissionsMissing() {
        for (String code : CreditNotesPermissionBackfill.CODES) {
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
