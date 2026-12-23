package com.caishilong.sportsforum.service;

import com.caishilong.sportsforum.entity.UserAccount;
import com.caishilong.sportsforum.repository.UserAccountRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

@Service
public class SessionAuthService {
    public static final String USER_ID = "LOGIN_USER_ID";
    private final UserAccountRepository userRepository;

    public SessionAuthService(UserAccountRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserAccount currentUser(HttpSession session) {
        Object id = session.getAttribute(USER_ID);
        if (id == null) return null;
        return userRepository.findById((Long) id).filter(UserAccount::isActive).orElse(null);
    }

    public UserAccount requireLogin(HttpSession session) {
        UserAccount user = currentUser(session);
        if (user == null) throw new BusinessException("请先登录后再操作");
        return user;
    }

    public UserAccount requireAdmin(HttpSession session) {
        UserAccount user = requireLogin(session);
        if (user.getRole() != com.caishilong.sportsforum.entity.Role.ADMIN) {
            throw new BusinessException("没有后台管理权限");
        }
        return user;
    }
}
