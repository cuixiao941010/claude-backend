package com.claude.login.service;

import com.claude.common.exception.BizException;
import com.claude.common.result.ResultCode;
import com.claude.login.entity.SysUser;
import com.claude.login.repository.SysUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final SysUserRepository sysUserRepository;

    public Page<SysUser> list(Pageable pageable) {
        return sysUserRepository.findAll(pageable);
    }

    public SysUser getById(Long id) {
        return sysUserRepository.findById(id)
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND, "用户不存在"));
    }

    @Transactional
    public SysUser update(Long id, SysUser updateUser) {
        SysUser user = getById(id);
        if (updateUser.getEmail() != null) user.setEmail(updateUser.getEmail());
        if (updateUser.getPhone() != null) user.setPhone(updateUser.getPhone());
        if (updateUser.getEnabled() != null) user.setEnabled(updateUser.getEnabled());
        return sysUserRepository.save(user);
    }

    @Transactional
    public void delete(Long id) {
        if (!sysUserRepository.existsById(id)) {
            throw new BizException(ResultCode.NOT_FOUND, "用户不存在");
        }
        sysUserRepository.deleteById(id);
    }
}
