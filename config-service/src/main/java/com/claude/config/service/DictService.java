package com.claude.config.service;

import com.claude.common.exception.BizException;
import com.claude.common.result.ResultCode;
import com.claude.config.entity.SysDictData;
import com.claude.config.entity.SysDictType;
import com.claude.config.repository.SysDictDataRepository;
import com.claude.config.repository.SysDictTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DictService {

    private final SysDictTypeRepository dictTypeRepository;
    private final SysDictDataRepository dictDataRepository;

    @Cacheable(value = "dictType", key = "#id")
    public SysDictType getTypeById(Long id) {
        return dictTypeRepository.findById(id)
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND, "字典类型不存在"));
    }

    @Cacheable(value = "dictTypes")
    public List<SysDictType> listTypes() {
        return dictTypeRepository.findAll();
    }

    @Transactional
    @CacheEvict(value = {"dictType", "dictTypes"}, allEntries = true)
    public SysDictType createType(SysDictType dictType) {
        if (dictTypeRepository.existsByCode(dictType.getCode())) {
            throw new BizException(ResultCode.BAD_REQUEST, "字典编码已存在");
        }
        return dictTypeRepository.save(dictType);
    }

    @Transactional
    @CacheEvict(value = {"dictType", "dictTypes", "dictData", "dictDataList"}, allEntries = true)
    public SysDictType updateType(Long id, SysDictType update) {
        SysDictType type = getTypeById(id);
        if (update.getName() != null) type.setName(update.getName());
        if (update.getDescription() != null) type.setDescription(update.getDescription());
        if (update.getEnabled() != null) type.setEnabled(update.getEnabled());
        return dictTypeRepository.save(type);
    }

    @Transactional
    @CacheEvict(value = {"dictType", "dictTypes", "dictData", "dictDataList"}, allEntries = true)
    public void deleteType(Long id) {
        SysDictType type = getTypeById(id);
        dictDataRepository.deleteAll(dictDataRepository.findByTypeId(id));
        dictTypeRepository.delete(type);
    }

    @Cacheable(value = "dictDataList", key = "#typeCode")
    public List<SysDictData> listDataByTypeCode(String typeCode) {
        SysDictType type = dictTypeRepository.findByCode(typeCode)
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND, "字典类型不存在"));
        return dictDataRepository.findByTypeIdAndEnabledTrueOrderBySortOrderAsc(type.getId());
    }

    @Cacheable(value = "dictData", key = "#id")
    public SysDictData getDataById(Long id) {
        return dictDataRepository.findById(id)
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND, "字典数据不存在"));
    }

    @Transactional
    @CacheEvict(value = {"dictData", "dictDataList"}, allEntries = true)
    public SysDictData createData(SysDictData dictData) {
        dictTypeRepository.findById(dictData.getTypeId())
                .orElseThrow(() -> new BizException(ResultCode.BAD_REQUEST, "字典类型不存在"));
        return dictDataRepository.save(dictData);
    }

    @Transactional
    @CacheEvict(value = {"dictData", "dictDataList"}, allEntries = true)
    public SysDictData updateData(Long id, SysDictData update) {
        SysDictData data = getDataById(id);
        if (update.getLabel() != null) data.setLabel(update.getLabel());
        if (update.getValue() != null) data.setValue(update.getValue());
        if (update.getSortOrder() != null) data.setSortOrder(update.getSortOrder());
        if (update.getEnabled() != null) data.setEnabled(update.getEnabled());
        if (update.getRemark() != null) data.setRemark(update.getRemark());
        return dictDataRepository.save(data);
    }

    @Transactional
    @CacheEvict(value = {"dictData", "dictDataList"}, allEntries = true)
    public void deleteData(Long id) {
        SysDictData data = getDataById(id);
        dictDataRepository.delete(data);
    }
}
