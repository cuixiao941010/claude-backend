package com.claude.login.repository;

import com.claude.login.entity.SysRole;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface SysRoleRepository extends JpaRepository<SysRole, Long> {

    Optional<SysRole> findByCode(String code);

    boolean existsByCode(String code);
}
