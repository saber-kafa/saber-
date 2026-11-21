package com.example.dorm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.dorm.common.BizException;
import com.example.dorm.dto.LoginRequest;
import com.example.dorm.entity.SysUser;
import com.example.dorm.mapper.SysUserMapper;
import com.example.dorm.security.JwtUtil;
import com.example.dorm.security.LoginUser;
import com.example.dorm.security.UserContext;
import com.example.dorm.vo.LoginVO;
import com.example.dorm.vo.UserVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * 登录认证服务
 */
@Service
public class AuthService {

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final OperationLogService operationLogService;

    @Value("${app.jwt.expire-hours:12}")
    private long expireHours;

    public AuthService(SysUserMapper sysUserMapper, PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil, OperationLogService operationLogService) {
        this.sysUserMapper = sysUserMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.operationLogService = operationLogService;
    }

    public LoginVO login(LoginRequest req) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, req.getUsername().trim()));
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new BizException("账号或密码错误，请重新输入");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException("该账号已被禁用，请联系管理员");
        }

        LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), user.getRealName(),
                user.getRole(), user.getManageClasses());
        String token = jwtUtil.generate(loginUser);

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setTokenType("Bearer");
        vo.setExpiresIn(expireHours * 3600);
        vo.setUser(toUserVO(user));

        operationLogService.recordAs(loginUser, "登录系统", "USER", user.getId(), "登录成功");
        return vo;
    }

    public UserVO me() {
        LoginUser current = UserContext.require();
        SysUser user = sysUserMapper.selectById(current.getId());
        if (user == null) {
            throw BizException.unauthorized("账号不存在或已被删除，请重新登录");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw BizException.unauthorized("该账号已被禁用");
        }
        return toUserVO(user);
    }

    private UserVO toUserVO(SysUser user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRole(user.getRole());
        vo.setRoleName("ADMIN".equals(user.getRole()) ? "管理员" : "负责教师");
        vo.setManageClasses(user.getManageClasses());
        List<String> classes = user.getManageClasses() == null || user.getManageClasses().isBlank()
                ? List.of()
                : Arrays.stream(user.getManageClasses().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        vo.setClassList(classes);
        return vo;
    }
}
