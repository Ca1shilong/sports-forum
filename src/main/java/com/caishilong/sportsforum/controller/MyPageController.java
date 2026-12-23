package com.caishilong.sportsforum.controller;

import com.caishilong.sportsforum.entity.UserAccount;
import com.caishilong.sportsforum.service.InteractionService;
import com.caishilong.sportsforum.service.PostService;
import com.caishilong.sportsforum.service.SessionAuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class MyPageController {
    private final PostService postService;
    private final InteractionService interactionService;
    private final SessionAuthService sessionAuthService;

    public MyPageController(PostService postService, InteractionService interactionService,
                            SessionAuthService sessionAuthService) {
        this.postService = postService;
        this.interactionService = interactionService;
        this.sessionAuthService = sessionAuthService;
    }

    @GetMapping("/me")
    public String myPage(@RequestParam(defaultValue = "posts") String tab,
                         @RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "10") int size,
                         HttpSession session, Model model) {
        UserAccount user = sessionAuthService.requireLogin(session);
        if (!"posts".equals(tab) && !"likes".equals(tab) && !"favorites".equals(tab) && !"comments".equals(tab)) {
            tab = "posts";
        }
        model.addAttribute("tab", tab);
        model.addAttribute("size", size);
        model.addAttribute("myPostCount", postService.myPosts(user.getId(), 0, 20).getTotalElements());
        model.addAttribute("myLikeCount", postService.myLikedPosts(user.getId(), 0, 20).getTotalElements());
        model.addAttribute("myFavoriteCount", postService.myFavoritePosts(user.getId(), 0, 20).getTotalElements());
        model.addAttribute("myCommentCount", postService.myComments(user.getId(), 0, 20).getTotalElements());

        if ("likes".equals(tab)) {
            var posts = postService.myLikedPosts(user.getId(), page, size);
            model.addAttribute("posts", posts);
            model.addAttribute("commentCounts", postService.commentCounts(posts.getContent()));
            model.addAttribute("likeCounts", interactionService.likeCounts(posts.getContent()));
            model.addAttribute("covers", postService.coverImages(posts.getContent()));
        } else if ("favorites".equals(tab)) {
            var posts = postService.myFavoritePosts(user.getId(), page, size);
            model.addAttribute("posts", posts);
            model.addAttribute("commentCounts", postService.commentCounts(posts.getContent()));
            model.addAttribute("likeCounts", interactionService.likeCounts(posts.getContent()));
            model.addAttribute("covers", postService.coverImages(posts.getContent()));
        } else if ("comments".equals(tab)) {
            model.addAttribute("comments", postService.myComments(user.getId(), page, size));
        } else {
            var posts = postService.myPosts(user.getId(), page, size);
            model.addAttribute("posts", posts);
            model.addAttribute("commentCounts", postService.commentCounts(posts.getContent()));
            model.addAttribute("likeCounts", interactionService.likeCounts(posts.getContent()));
            model.addAttribute("covers", postService.coverImages(posts.getContent()));
        }
        return "my";
    }
}