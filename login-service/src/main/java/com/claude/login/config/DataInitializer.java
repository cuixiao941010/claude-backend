package com.claude.login.config;

import com.claude.login.entity.SysPermission;
import com.claude.login.entity.SysRole;
import com.claude.login.entity.SysUser;
import com.claude.login.repository.SysPermissionRepository;
import com.claude.login.repository.SysRoleRepository;
import com.claude.login.repository.SysUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final SysRoleRepository sysRoleRepository;
    private final SysPermissionRepository sysPermissionRepository;
    private final SysUserRepository sysUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        initPermissions();
        initAdminUser();
    }

    private void initPermissions() {
        if (sysRoleRepository.existsByCode("ADMIN")) {
            return;
        }

        SysPermission userList = createPermission("用户列表", "user:list", "button", "/user");
        SysPermission userView = createPermission("用户详情", "user:view", "button", "/user/{id}");
        SysPermission userEdit = createPermission("用户编辑", "user:edit", "button", "/user/{id}");
        SysPermission userDelete = createPermission("用户删除", "user:delete", "button", "/user/{id}");

        SysRole adminRole = new SysRole();
        adminRole.setName("管理员");
        adminRole.setCode("ADMIN");
        adminRole.setDescription("系统管理员");
        adminRole.setPermissions(new HashSet<>(List.of(userList, userView, userEdit, userDelete)));
        sysRoleRepository.save(adminRole);

        log.info("Initialized admin role with {} permissions", adminRole.getPermissions().size());
    }

    private void initAdminUser() {
        if (sysUserRepository.existsByUsername("admin")) {
            return;
        }

        SysUser admin = new SysUser();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode("admin123"));
        admin.setEmail("admin@example.com");

        SysRole adminRole = sysRoleRepository.findByCode("ADMIN").orElseThrow();
        admin.setRoles(new HashSet<>(List.of(adminRole)));
        sysUserRepository.save(admin);

        log.info("Initialized admin user (admin/admin123)");
    }

    private SysPermission createPermission(String name, String code, String type, String url) {
        SysPermission perm = new SysPermission();
        perm.setName(name);
        perm.setCode(code);
        perm.setType(type);
        perm.setUrl(url);
        return sysPermissionRepository.save(perm);
    }
}
