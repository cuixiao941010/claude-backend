package com.claude.config.controller;

import com.claude.common.result.Result;
import com.claude.config.entity.SysDictData;
import com.claude.config.entity.SysDictType;
import com.claude.config.service.DictService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/dict")
@RequiredArgsConstructor
public class DictController {

    private final DictService dictService;

    @GetMapping("/type")
    public Result<List<SysDictType>> listTypes() {
        return Result.success(dictService.listTypes());
    }

    @GetMapping("/type/{id}")
    public Result<SysDictType> getType(@PathVariable Long id) {
        return Result.success(dictService.getTypeById(id));
    }

    @PostMapping("/type")
    public Result<SysDictType> createType(@RequestBody SysDictType dictType) {
        return Result.success(dictService.createType(dictType));
    }

    @PutMapping("/type/{id}")
    public Result<SysDictType> updateType(@PathVariable Long id, @RequestBody SysDictType dictType) {
        return Result.success(dictService.updateType(id, dictType));
    }

    @DeleteMapping("/type/{id}")
    public Result<Void> deleteType(@PathVariable Long id) {
        dictService.deleteType(id);
        return Result.success();
    }

    @GetMapping("/data/code/{typeCode}")
    public Result<List<SysDictData>> listDataByCode(@PathVariable String typeCode) {
        return Result.success(dictService.listDataByTypeCode(typeCode));
    }

    @GetMapping("/data/{id}")
    public Result<SysDictData> getData(@PathVariable Long id) {
        return Result.success(dictService.getDataById(id));
    }

    @PostMapping("/data")
    public Result<SysDictData> createData(@RequestBody SysDictData dictData) {
        return Result.success(dictService.createData(dictData));
    }

    @PutMapping("/data/{id}")
    public Result<SysDictData> updateData(@PathVariable Long id, @RequestBody SysDictData dictData) {
        return Result.success(dictService.updateData(id, dictData));
    }

    @DeleteMapping("/data/{id}")
    public Result<Void> deleteData(@PathVariable Long id) {
        dictService.deleteData(id);
        return Result.success();
    }
}
