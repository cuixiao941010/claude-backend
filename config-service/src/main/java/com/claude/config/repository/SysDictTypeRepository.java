package com.claude.config.repository;

import com.claude.config.entity.SysDictType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface SysDictTypeRepository extends JpaRepository<SysDictType, Long> {
    Optional<SysDictType> findByCode(String code);
    boolean existsByCode(String code);
}
