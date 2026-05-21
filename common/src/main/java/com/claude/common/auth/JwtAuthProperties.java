package com.claude.common.auth;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtAuthProperties {

    private String secret = "ClaudeCodeSecretKey2026SpringCloudFoundationProject";
    private long expiration = 7200000;
    private long refreshExpiration = 604800000;
}
