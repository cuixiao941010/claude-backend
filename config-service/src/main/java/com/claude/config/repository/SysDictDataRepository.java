package com.claude.config.repository;

import com.claude.config.entity.SysDictData;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SysDictDataRepository extends JpaRepository<SysDictData, Long> {
    List<SysDictData> findByTypeIdAndEnabledTrueOrderBySortOrderAsc(Long typeId);
    List<SysDictData> findByTypeId(Long typeId);
}
