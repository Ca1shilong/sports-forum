package com.caishilong.sportsforum.controller;

import com.caishilong.sportsforum.entity.ModerationAction;
import com.caishilong.sportsforum.entity.UserAccount;
import com.caishilong.sportsforum.service.ModerationService;
import com.caishilong.sportsforum.service.PostService;
import com.caishilong.sportsforum.service.SessionAuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final ModerationService moderationService;
    private final PostService postService;
    private final SessionAuthService sessionAuthService;

    public AdminController(ModerationService moderationService, PostService postService,
                           SessionAuthService sessionAuthService) {
        this.moderationService = moderationService;
        this.postService = postService;
        this.sessionAuthService = sessionAuthService;
    }

    @GetMapping
    public String admin(HttpSession session, Model model) {
        sessionAuthService.requireAdmin(session);
        model.addAttribute("pendingReports", moderationService.pendingReports());
        model.addAttribute("allReports", moderationService.allReports());
        model.addAttribute("records", moderationService.recentRecords());
        model.addAttribute("users", moderationService.allUsers());
        model.addAttribute("allSections", moderationService.allSections());
        model.addAttribute("managedPosts", moderationService.recentPosts());
        model.addAttribute("managedComments", moderationService.recentComments());
        return "admin";
    }

    @PostMapping("/reports/{id}")
    public String handle(@PathVariable Long id, @RequestParam ModerationAction action,
                         @RequestParam(defaultValue = "") String note, HttpSession session) {
        UserAccount admin = sessionAuthService.requireAdmin(session);
        moderationService.handle(admin.getId(), id, action, note);
        return "redirect:/admin";
    }

    @PostMapping("/posts/{id}/pin")
    public String pinPost(@PathVariable Long id, HttpSession session) {
        UserAccount admin = sessionAuthService.requireAdmin(session);
        moderationService.togglePostPinned(admin.getId(), id);
        return "redirect:/admin#posts";
    }

    @PostMapping("/posts/{id}/feature")
    public String featurePost(@PathVariable Long id, HttpSession session) {
        UserAccount admin = sessionAuthService.requireAdmin(session);
        moderationService.togglePostFeatured(admin.getId(), id);
        return "redirect:/admin#posts";
    }

    @PostMapping("/posts/{id}/visibility")
    public String togglePostVisibility(@PathVariable Long id, HttpSession session) {
        UserAccount admin = sessionAuthService.requireAdmin(session);
        moderationService.togglePostVisibility(admin.getId(), id);
        return "redirect:/admin#posts";
    }

    @PostMapping("/posts/{id}/delete")
    public String deletePost(@PathVariable Long id, HttpSession session) {
        UserAccount admin = sessionAuthService.requireAdmin(session);
        postService.softDelete(admin.getId(), id);
        return "redirect:/admin#posts";
    }

    @PostMapping("/comments/{id}/visibility")
    public String toggleCommentVisibility(@PathVariable Long id, HttpSession session) {
        UserAccount admin = sessionAuthService.requireAdmin(session);
        moderationService.toggleCommentVisibility(admin.getId(), id);
        return "redirect:/admin#comments";
    }

    @PostMapping("/sections")
    public String addSection(@RequestParam String name, @RequestParam(defaultValue = "") String description,
                             @RequestParam(defaultValue = "综合") String sportType,
                             @RequestParam(defaultValue = "0") int sortOrder, HttpSession session) {
        UserAccount admin = sessionAuthService.requireAdmin(session);
        moderationService.addSection(admin.getId(), name, description, sportType, sortOrder);
        return "redirect:/admin#sections";
    }

    @PostMapping("/sections/{id}/toggle")
    public String toggleSection(@PathVariable Long id, HttpSession session) {
        UserAccount admin = sessionAuthService.requireAdmin(session);
        moderationService.toggleSection(admin.getId(), id);
        return "redirect:/admin#sections";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id, HttpSession session) {
        UserAccount admin = sessionAuthService.requireAdmin(session);
        moderationService.toggleUser(admin.getId(), id);
        return "redirect:/admin#users";
    }
}
