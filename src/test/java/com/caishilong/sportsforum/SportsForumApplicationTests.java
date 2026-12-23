package com.caishilong.sportsforum;

import com.caishilong.sportsforum.entity.*;
import com.caishilong.sportsforum.repository.*;
import com.caishilong.sportsforum.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SportsForumApplicationTests {
    @Autowired AuthService authService;
    @Autowired PostService postService;
    @Autowired InteractionService interactionService;
    @Autowired ModerationService moderationService;
    @Autowired SectionRepository sectionRepository;
    @Autowired UserAccountRepository userRepository;
    @Autowired PostRepository postRepository;
    @Autowired ReportRepository reportRepository;
    @Autowired MockMvc mockMvc;

    @Test
    void coreBusinessFlow() {
        UserAccount member = authService.register("member01", "123456", "测试会员");
        UserAccount admin = userRepository.save(new UserAccount("admin01", "encoded", "管理员", Role.ADMIN));
        Section section = sectionRepository.save(new Section("篮球", "篮球讨论", "篮球", 1));

        Post post = postService.publish(member.getId(), section.getId(), "测试标题", "测试正文", "篮球");
        assertEquals(PostStatus.PUBLISHED, post.getStatus());
        assertTrue(interactionService.toggleLike(member.getId(), post.getId()));
        assertEquals(1, interactionService.likeCount(post.getId()));
        assertFalse(interactionService.toggleLike(member.getId(), post.getId()));
        assertEquals(0, interactionService.likeCount(post.getId()));

        postService.addComment(member.getId(), post.getId(), "第一条评论");
        assertEquals(1, postService.getVisibleComments(post.getId()).size());
        interactionService.submitReport(member.getId(), TargetType.POST, post.getId(), "测试举报");
        Report report = reportRepository.findAll().get(0);
        moderationService.handle(admin.getId(), report.getId(), ModerationAction.HIDE_CONTENT, "测试审核");
        assertEquals(ReportStatus.RESOLVED, reportRepository.findById(report.getId()).orElseThrow().getStatus());
        assertEquals(PostStatus.HIDDEN, postRepository.findById(post.getId()).orElseThrow().getStatus());
    }

    @Test
    void imagePostEditPermissionAndDeleteFlow() throws Exception {
        UserAccount member = authService.register("member02", "123456", "图文作者");
        UserAccount other = authService.register("other02", "123456", "其他用户");
        UserAccount admin = userRepository.save(new UserAccount("admin05", "encoded", "删除管理员", Role.ADMIN));
        Section section = sectionRepository.save(new Section("图文测试", "图片发帖测试", "综合", 2));
        byte[] png = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=");
        MockMultipartFile image = new MockMultipartFile("images", "court.png", "image/png", png);

        Post post = postService.publish(member.getId(), section.getId(), "图文混排测试", "第一段\n第二段", "综合",
            List.of(image), List.of(1));
        assertEquals(1, postService.getPostImages(post.getId()).size());
        List<ContentBlock> blocks = postService.buildContentBlocks(post);
        assertEquals(3, blocks.size());
        assertFalse(blocks.get(0).isImage());
        assertTrue(blocks.get(1).isImage());
        assertFalse(blocks.get(2).isImage());

        mockMvc.perform(get("/posts/{id}", post.getId())).andExpect(status().isOk());
        mockMvc.perform(get("/posts/{id}/edit", post.getId())
            .sessionAttr(SessionAuthService.USER_ID, member.getId())).andExpect(status().isOk());

        assertThrows(BusinessException.class, () -> postService.update(other.getId(), post.getId(), section.getId(),
            "越权修改", "不能修改别人的帖子", "综合", List.of(), List.of()));
        postService.update(member.getId(), post.getId(), section.getId(), "修改后的标题", "修改后的正文", "综合",
            List.of(), List.of());
        assertEquals("修改后的标题", postRepository.findById(post.getId()).orElseThrow().getTitle());

        PostImage savedImage = postService.getPostImages(post.getId()).get(0);
        postService.deleteImage(member.getId(), post.getId(), savedImage.getId());
        assertEquals(0, postService.getPostImages(post.getId()).size());

        assertThrows(BusinessException.class, () -> postService.softDelete(member.getId(), post.getId()));
        assertThrows(BusinessException.class, () -> postService.softDelete(other.getId(), post.getId()));
        assertThrows(BusinessException.class, () -> postService.update(admin.getId(), post.getId(), section.getId(),
            "管理员改名", "管理员也不能修改他人帖子", "综合", List.of(), List.of()));
        assertEquals(PostStatus.PUBLISHED, postRepository.findById(post.getId()).orElseThrow().getStatus());

        mockMvc.perform(get("/posts/{id}", post.getId())
                .sessionAttr(SessionAuthService.USER_ID, member.getId()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("编辑帖子")))
            .andExpect(content().string(not(containsString("删除帖子"))));
        mockMvc.perform(get("/posts/{id}", post.getId())
                .sessionAttr(SessionAuthService.USER_ID, admin.getId()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("删除帖子")));

        postService.softDelete(admin.getId(), post.getId());
        assertEquals(PostStatus.DELETED, postRepository.findById(post.getId()).orElseThrow().getStatus());
        assertThrows(BusinessException.class, () -> postService.getPublishedDetail(post.getId()));
    }

    @Test
    void fuzzySearchSortAndPaginationFlow() {
        UserAccount member = authService.register("member03", "123456", "检索用户");
        UserAccount admin = userRepository.save(new UserAccount("admin03", "encoded", "检索管理员", Role.ADMIN));
        Section section = sectionRepository.save(new Section("检索测试", "排序分页测试", "综合", 3));
        Post first = null;
        Post mostCommented = null;
        Post mostLiked = null;
        Post mostViewed = null;
        for (int i = 1; i <= 12; i++) {
            Post post = postService.publish(member.getId(), section.getId(), "检索测试标题" + i,
                "这是第" + i + "篇分页测试正文", "综合");
            if (i == 1) first = post;
            if (i == 2) mostCommented = post;
            if (i == 3) mostLiked = post;
            if (i == 4) mostViewed = post;
        }

        Page<Post> page = postService.list(section.getId(), "分页测试", "latest", 0, 5);
        assertEquals(12, page.getTotalElements());
        assertEquals(3, page.getTotalPages());
        assertEquals(5, page.getContent().size());
        assertEquals(5, postService.list(section.getId(), "分页测试", "latest", 1, 5).getContent().size());
        assertEquals(2, postService.list(section.getId(), "分页测试", "latest", 2, 5).getContent().size());
        assertEquals(12, postService.list(section.getId(), "检索用户", "latest", 0, 20).getTotalElements());

        moderationService.togglePostPinned(admin.getId(), first.getId());
        moderationService.togglePostFeatured(admin.getId(), first.getId());
        Page<Post> pinnedFirst = postService.list(section.getId(), "分页测试", "latest", 0, 5);
        assertEquals(first.getId(), pinnedFirst.getContent().get(0).getId());
        assertTrue(pinnedFirst.getContent().get(0).isFeatured());
        moderationService.togglePostPinned(admin.getId(), first.getId());

        postService.addComment(member.getId(), mostCommented.getId(), "用于评论排序");
        Page<Post> byComments = postService.list(section.getId(), "分页测试", "comments", 0, 5);
        assertEquals(mostCommented.getId(), byComments.getContent().get(0).getId());
        assertEquals(1, postService.commentCounts(byComments.getContent()).get(mostCommented.getId()));

        interactionService.toggleLike(member.getId(), mostLiked.getId());
        Page<Post> byLikes = postService.list(section.getId(), "分页测试", "likes", 0, 5);
        assertEquals(mostLiked.getId(), byLikes.getContent().get(0).getId());
        assertEquals(1, interactionService.likeCounts(byLikes.getContent()).get(mostLiked.getId()));

        postService.getPublishedDetail(mostViewed.getId());
        postService.getPublishedDetail(mostViewed.getId());
        assertEquals(mostViewed.getId(), postService.list(section.getId(), "分页测试", "views", 0, 5)
            .getContent().get(0).getId());
        assertEquals(12, postService.list(section.getId(), "分页测试", "oldest", 0, 20).getTotalElements());
    }

    @Test
    void myCenterListsOwnPostsLikesFavoritesAndComments() throws Exception {
        UserAccount me = authService.register("member06", "123456", "个人中心用户");
        UserAccount other = authService.register("member07", "123456", "他人用户");
        Section section = sectionRepository.save(new Section("个人中心测试", "个人中心", "综合", 6));
        Post mine = postService.publish(me.getId(), section.getId(), "我的图文帖", "我的正文", "综合");
        Post theirs = postService.publish(other.getId(), section.getId(), "别人的帖子", "别人正文", "综合");
        interactionService.toggleLike(me.getId(), theirs.getId());
        interactionService.toggleFavorite(me.getId(), theirs.getId());
        postService.addComment(me.getId(), theirs.getId(), "我在别人帖子下的评论");

        assertEquals(1, postService.myPosts(me.getId(), 0, 10).getTotalElements());
        assertEquals(mine.getId(), postService.myPosts(me.getId(), 0, 10).getContent().get(0).getId());
        assertEquals(1, postService.myLikedPosts(me.getId(), 0, 10).getTotalElements());
        assertEquals(theirs.getId(), postService.myLikedPosts(me.getId(), 0, 10).getContent().get(0).getId());
        assertEquals(1, postService.myFavoritePosts(me.getId(), 0, 10).getTotalElements());
        assertEquals(1, postService.myComments(me.getId(), 0, 10).getTotalElements());
        assertEquals("我在别人帖子下的评论",
            postService.myComments(me.getId(), 0, 10).getContent().get(0).getContent());

        mockMvc.perform(get("/me").param("tab", "posts").sessionAttr(SessionAuthService.USER_ID, me.getId()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("我的图文帖")))
            .andExpect(content().string(not(containsString("别人的帖子"))));
        mockMvc.perform(get("/me").param("tab", "likes").sessionAttr(SessionAuthService.USER_ID, me.getId()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("别人的帖子")));
        mockMvc.perform(get("/me").param("tab", "favorites").sessionAttr(SessionAuthService.USER_ID, me.getId()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("别人的帖子")));
        mockMvc.perform(get("/me").param("tab", "comments").sessionAttr(SessionAuthService.USER_ID, me.getId()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("我在别人帖子下的评论")));
        mockMvc.perform(get("/posts/{id}", mine.getId()).sessionAttr(SessionAuthService.USER_ID, other.getId()))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString("编辑帖子"))));
        mockMvc.perform(get("/posts/{id}", mine.getId()).sessionAttr(SessionAuthService.USER_ID, me.getId()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("编辑帖子")));
    }

    @Test
    void homeAndAdminPagesRender() throws Exception {
        for (String sort : List.of("latest", "oldest", "views", "comments", "likes")) {
            mockMvc.perform(get("/").param("sort", sort).param("size", "5")).andExpect(status().isOk());
        }
        UserAccount admin = userRepository.save(new UserAccount("admin04", "encoded", "后台管理员", Role.ADMIN));
        mockMvc.perform(get("/admin").sessionAttr(SessionAuthService.USER_ID, admin.getId()))
            .andExpect(status().isOk());
    }
}
