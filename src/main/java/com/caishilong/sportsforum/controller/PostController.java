package com.caishilong.sportsforum.controller;

import com.caishilong.sportsforum.entity.Post;
import com.caishilong.sportsforum.entity.Role;
import com.caishilong.sportsforum.entity.UserAccount;
import com.caishilong.sportsforum.service.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Set;

@Controller
public class PostController {
    private final PostService postService;
    private final InteractionService interactionService;
    private final SessionAuthService sessionAuthService;

    public PostController(PostService postService, InteractionService interactionService,
                          SessionAuthService sessionAuthService) {
        this.postService = postService;
        this.interactionService = interactionService;
        this.sessionAuthService = sessionAuthService;
    }

    @GetMapping("/")
    public String home(@RequestParam(required = false) Long sectionId,
                       @RequestParam(defaultValue = "") String keyword,
                       @RequestParam(defaultValue = "latest") String sort,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size, Model model) {
        if (!Set.of("latest", "oldest", "views", "comments", "likes").contains(sort)) sort = "latest";
        Page<Post> posts = postService.list(sectionId, keyword, sort, page, size);
        model.addAttribute("posts", posts);
        model.addAttribute("commentCounts", postService.commentCounts(posts.getContent()));
        model.addAttribute("likeCounts", interactionService.likeCounts(posts.getContent()));
        model.addAttribute("covers", postService.coverImages(posts.getContent()));
        model.addAttribute("sectionId", sectionId);
        model.addAttribute("keyword", keyword);
        model.addAttribute("sort", sort);
        model.addAttribute("size", posts.getSize());
        return "home";
    }

    @GetMapping("/posts/new")
    public String newPost(HttpSession session, Model model) {
        sessionAuthService.requireLogin(session);
        model.addAttribute("sportType", "综合");
        model.addAttribute("editing", false);
        return "post-form";
    }

    @PostMapping("/posts")
    public String publish(@RequestParam Long sectionId, @RequestParam String title,
                          @RequestParam String content, @RequestParam(defaultValue = "") String sportType,
                          @RequestParam(required = false) List<MultipartFile> images,
                          @RequestParam(required = false) List<Integer> imagePositions,
                          HttpSession session) {
        UserAccount user = sessionAuthService.requireLogin(session);
        Long id = postService.publish(user.getId(), sectionId, title, content, sportType,
            images, imagePositions).getId();
        return "redirect:/posts/" + id;
    }

    @GetMapping("/posts/{id}/edit")
    public String editPost(@PathVariable Long id, HttpSession session, Model model) {
        UserAccount user = sessionAuthService.requireLogin(session);
        model.addAttribute("post", postService.getEditablePost(user.getId(), id));
        model.addAttribute("postImages", postService.getPostImages(id));
        model.addAttribute("editing", true);
        return "post-form";
    }

    @PostMapping("/posts/{id}/edit")
    public String updatePost(@PathVariable Long id, @RequestParam Long sectionId,
                             @RequestParam String title, @RequestParam String content,
                             @RequestParam(defaultValue = "") String sportType,
                             @RequestParam(required = false) List<MultipartFile> images,
                             @RequestParam(required = false) List<Integer> imagePositions,
                             HttpSession session) {
        UserAccount user = sessionAuthService.requireLogin(session);
        Post updated = postService.update(user.getId(), id, sectionId, title, content, sportType, images, imagePositions);
        if (updated.getStatus() != com.caishilong.sportsforum.entity.PostStatus.PUBLISHED) {
            return "redirect:/posts/" + id + "/edit";
        }
        return "redirect:/posts/" + id;
    }

    @PostMapping("/posts/{id}/delete")
    public String deletePost(@PathVariable Long id, HttpSession session) {
        UserAccount user = sessionAuthService.requireLogin(session);
        postService.softDelete(user.getId(), id);
        return "redirect:/";
    }

    @PostMapping("/posts/{postId}/images/{imageId}/delete")
    public String deleteImage(@PathVariable Long postId, @PathVariable Long imageId, HttpSession session) {
        UserAccount user = sessionAuthService.requireLogin(session);
        postService.deleteImage(user.getId(), postId, imageId);
        return "redirect:/posts/" + postId + "/edit";
    }

    @GetMapping("/posts/{id}")
    public String detail(@PathVariable Long id, HttpSession session, Model model) {
        UserAccount current = sessionAuthService.currentUser(session);
        Post post = postService.getPublishedDetail(id);
        model.addAttribute("post", post);
        model.addAttribute("contentBlocks", postService.buildContentBlocks(post));
        model.addAttribute("comments", postService.getVisibleComments(id));
        model.addAttribute("likeCount", interactionService.likeCount(id));
        model.addAttribute("favoriteCount", interactionService.favoriteCount(id));
        model.addAttribute("liked", current != null && interactionService.isLiked(current.getId(), id));
        model.addAttribute("favorited", current != null && interactionService.isFavorited(current.getId(), id));
        model.addAttribute("canEdit", current != null && current.getId().equals(post.getAuthor().getId()));
        model.addAttribute("canDelete", current != null && current.getRole() == Role.ADMIN);
        return "post-detail";
    }

    @PostMapping("/posts/{id}/comments")
    public String comment(@PathVariable Long id, @RequestParam String content, HttpSession session) {
        UserAccount user = sessionAuthService.requireLogin(session);
        postService.addComment(user.getId(), id, content);
        return "redirect:/posts/" + id + "#comments";
    }

    @PostMapping("/posts/{postId}/comments/{commentId}/delete")
    public String deleteComment(@PathVariable Long postId, @PathVariable Long commentId, HttpSession session) {
        UserAccount user = sessionAuthService.requireLogin(session);
        postService.deleteComment(user.getId(), postId, commentId);
        return "redirect:/posts/" + postId + "#comments";
    }
}
