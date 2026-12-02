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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiAssistantPermissionBackfillTest {

    private final PermissionRepository permissionRepository = mock(PermissionRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final AiAssistantPermissionBackfill backfill =
            new AiAssistantPermissionBackfill(permissionRepository, roleRepository);

    @Test
    void grantsMissingPermissionToAdminAndSupervisor() {
        PermissionEntity permission = permission(AiAssistantPermissionBackfill.CODE);
        when(permissionRepository.findById(AiAssistantPermissionBackfill.CODE))
                .thenReturn(Optional.of(permission));

        RoleEntity admin = role("ADMIN", new HashSet<>());
        RoleEntity supervisor = role("SUPERVISOR", new HashSet<>(Set.of(permission("SALES_VIEW"))));
        RoleEntity already = role("ADMIN", new HashSet<>(Set.of(permission)));
        when(roleRepository.findByNameIgnoreCaseIn(any())).thenReturn(List.of(admin, supervisor, already));
        when(roleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        backfill.run(new DefaultApplicationArguments());

        assertThat(admin.getPermissions()).extracting(PermissionEntity::getCode)
                .contains(AiAssistantPermissionBackfill.CODE);
        assertThat(supervisor.getPermissions()).extracting(PermissionEntity::getCode)
                .contains(AiAssistantPermissionBackfill.CODE);
        verify(roleRepository).save(admin);
        verify(roleRepository).save(supervisor);
        verify(roleRepository, never()).save(already);
    }

    @Test
    void skipsWhenPermissionMissing() {
        when(permissionRepository.findById(AiAssistantPermissionBackfill.CODE)).thenReturn(Optional.empty());

        backfill.run(new DefaultApplicationArguments());

        verify(roleRepository, never()).findByNameIgnoreCaseIn(any());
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
