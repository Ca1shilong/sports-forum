package com.caishilong.sportsforum.controller;

import com.caishilong.sportsforum.entity.UserAccount;
import com.caishilong.sportsforum.service.AuthService;
import com.caishilong.sportsforum.service.BusinessException;
import com.caishilong.sportsforum.service.SessionAuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {
    private final AuthService authService;
    private final SessionAuthService sessionAuthService;

    public AuthController(AuthService authService, SessionAuthService sessionAuthService) {
        this.authService = authService;
        this.sessionAuthService = sessionAuthService;
    }

    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        return sessionAuthService.currentUser(session) == null ? "login" : "redirect:/";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username, @RequestParam String password,
                        HttpSession session, Model model) {
        try {
            UserAccount user = authService.login(username, password);
            session.setAttribute(SessionAuthService.USER_ID, user.getId());
            return "redirect:/";
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("username", username);
            return "login";
        }
    }

    @GetMapping("/register")
    public String registerPage() { return "register"; }

    @PostMapping("/register")
    public String register(@RequestParam String username, @RequestParam String password,
                           @RequestParam String nickname, Model model) {
        try {
            authService.register(username, password, nickname);
            model.addAttribute("message", "注册成功，请登录");
            model.addAttribute("username", username);
            return "login";
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("username", username);
            model.addAttribute("nickname", nickname);
            return "register";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}
