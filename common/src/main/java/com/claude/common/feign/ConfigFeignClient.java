package com.claude.common.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(name = "config-service")
public interface ConfigFeignClient {

    @GetMapping("/dict/data/code/{typeCode}")
    Map<String, Object> getDictData(@PathVariable("typeCode") String typeCode);
}
