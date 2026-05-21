package com.claude.login.service;

import com.claude.common.auth.JwtUtil;
import com.claude.common.exception.BizException;
import com.claude.common.result.ResultCode;
import com.claude.login.entity.SysPermission;
import com.claude.login.entity.SysRole;
import com.claude.login.entity.SysUser;
import com.claude.login.repository.SysUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserRepository sysUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RedisTemplate<String, Object> redisTemplate;

    @Transactional
    public Map<String, Object> register(String username, String email, String password) {
        if (sysUserRepository.existsByUsername(username)) {
            throw new BizException(ResultCode.BAD_REQUEST, "用户名已存在");
        }
        if (email != null && sysUserRepository.existsByEmail(email)) {
            throw new BizException(ResultCode.BAD_REQUEST, "邮箱已被注册");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        if (email != null) {
            user.setEmail(email);
        }
        user.setPassword(passwordEncoder.encode(password));
        sysUserRepository.save(user);

        return buildLoginResult(user);
    }

    public Map<String, Object> login(String username, String password) {
        SysUser user = sysUserRepository.findByUsername(username)
                .orElseThrow(() -> new BizException(ResultCode.UNAUTHORIZED, "用户名或密码错误"));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BizException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BizException(ResultCode.FORBIDDEN, "账号已被禁用");
        }

        return buildLoginResult(user);
    }

    public void logout(String token) {
        redisTemplate.delete("token:" + token);
    }

    public Map<String, Object> refreshToken(String refreshToken) {
        if (jwtUtil.isTokenExpired(refreshToken)) {
            throw new BizException(ResultCode.UNAUTHORIZED, "RefreshToken已过期，请重新登录");
        }
        String userId = jwtUtil.getUserId(refreshToken);
        SysUser user = sysUserRepository.findById(Long.valueOf(userId))
                .orElseThrow(() -> new BizException(ResultCode.UNAUTHORIZED, "用户不存在"));

        String oldAccessTokenKey = "refresh:" + refreshToken;
        String oldAccessToken = (String) redisTemplate.opsForValue().get(oldAccessTokenKey);
        if (oldAccessToken != null) {
            redisTemplate.delete("token:" + oldAccessToken);
        }

        return buildLoginResult(user);
    }

    private Map<String, Object> buildLoginResult(SysUser user) {
        List<String> permissions = new ArrayList<>();
        Set<SysRole> roles = user.getRoles();
        if (roles != null) {
            for (SysRole role : roles) {
                if (role.getPermissions() != null) {
                    permissions.addAll(role.getPermissions().stream()
                            .map(SysPermission::getCode)
                            .toList());
                }
            }
        }

        Map<String, Object> claims = new HashMap<>();
        claims.put("roles", roles == null ? List.of()
                : roles.stream().map(SysRole::getCode).toList());
        claims.put("permissions", permissions);

        String accessToken = jwtUtil.generateToken(user.getId().toString(), user.getUsername(), claims);
        String refreshToken = jwtUtil.generateRefreshToken(user.getId().toString());

        String tokenKey = "token:" + accessToken;
        Map<String, Object> tokenData = new HashMap<>();
        tokenData.put("userId", user.getId().toString());
        tokenData.put("username", user.getUsername());
        tokenData.put("authorities", permissions);
        redisTemplate.opsForHash().putAll(tokenKey, tokenData);
        redisTemplate.expire(tokenKey, 2, TimeUnit.HOURS);

        redisTemplate.opsForValue().set("refresh:" + refreshToken, accessToken, 7, TimeUnit.DAYS);

        Map<String, Object> result = new HashMap<>();
        result.put("accessToken", accessToken);
        result.put("refreshToken", refreshToken);
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        return result;
    }
}
