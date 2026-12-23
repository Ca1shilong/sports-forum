package com.caishilong.sportsforum.service;

import com.caishilong.sportsforum.entity.Role;
import com.caishilong.sportsforum.entity.UserAccount;
import com.caishilong.sportsforum.repository.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserAccountRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserAccountRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserAccount register(String username, String rawPassword, String nickname) {
        username = username == null ? "" : username.trim();
        nickname = nickname == null ? "" : nickname.trim();
        if (!username.matches("[A-Za-z0-9_]{4,20}")) {
            throw new BusinessException("用户名须为4至20位字母、数字或下划线");
        }
        if (rawPassword == null || rawPassword.length() < 6 || rawPassword.length() > 50) {
            throw new BusinessException("密码长度须为6至50位");
        }
        if (nickname.isEmpty() || nickname.length() > 20) {
            throw new BusinessException("昵称不能为空且不能超过20字");
        }
        if (userRepository.existsByUsername(username)) {
            throw new BusinessException("用户名已被注册");
        }
        return userRepository.save(new UserAccount(username,
            passwordEncoder.encode(rawPassword), nickname, Role.MEMBER));
    }

    @Transactional(readOnly = true)
    public UserAccount login(String username, String rawPassword) {
        UserAccount user = userRepository.findByUsername(username == null ? "" : username.trim())
            .orElseThrow(() -> new BusinessException("用户名或密码错误"));
        if (!passwordEncoder.matches(rawPassword == null ? "" : rawPassword, user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (!user.isActive()) {
            throw new BusinessException("账号已被停用，请联系管理员");
        }
        return user;
    }
}
