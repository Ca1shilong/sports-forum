package com.caishilong.sportsforum.controller;

import com.caishilong.sportsforum.entity.TargetType;
import com.caishilong.sportsforum.entity.UserAccount;
import com.caishilong.sportsforum.service.InteractionService;
import com.caishilong.sportsforum.service.SessionAuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
public class InteractionController {
    private final InteractionService interactionService;
    private final SessionAuthService sessionAuthService;

    public InteractionController(InteractionService interactionService, SessionAuthService sessionAuthService) {
        this.interactionService = interactionService;
        this.sessionAuthService = sessionAuthService;
    }

    @PostMapping("/posts/{id}/like")
    public String like(@PathVariable Long id, HttpSession session) {
        UserAccount user = sessionAuthService.requireLogin(session);
        interactionService.toggleLike(user.getId(), id);
        return "redirect:/posts/" + id;
    }

    @PostMapping("/posts/{id}/favorite")
    public String favorite(@PathVariable Long id, HttpSession session) {
        UserAccount user = sessionAuthService.requireLogin(session);
        interactionService.toggleFavorite(user.getId(), id);
        return "redirect:/posts/" + id;
    }

    @PostMapping("/reports")
    public String report(@RequestParam TargetType targetType, @RequestParam Long targetId,
                         @RequestParam Long postId, @RequestParam String reason, HttpSession session) {
        UserAccount user = sessionAuthService.requireLogin(session);
        interactionService.submitReport(user.getId(), targetType, targetId, reason);
        return "redirect:/posts/" + postId + "?reported=true";
    }
}
