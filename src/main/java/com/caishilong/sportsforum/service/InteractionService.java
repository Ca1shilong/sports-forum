package com.caishilong.sportsforum.service;

import com.caishilong.sportsforum.entity.*;
import com.caishilong.sportsforum.repository.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class InteractionService {
    private final UserAccountRepository userRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final PostLikeRepository likeRepository;
    private final FavoriteRepository favoriteRepository;
    private final ReportRepository reportRepository;

    public InteractionService(UserAccountRepository userRepository, PostRepository postRepository,
                              CommentRepository commentRepository, PostLikeRepository likeRepository,
                              FavoriteRepository favoriteRepository, ReportRepository reportRepository) {
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.likeRepository = likeRepository;
        this.favoriteRepository = favoriteRepository;
        this.reportRepository = reportRepository;
    }

    @Transactional
    public boolean toggleLike(Long userId, Long postId) {
        checkUserAndPost(userId, postId);
        return likeRepository.findByPostIdAndUserId(postId, userId)
            .map(existing -> { likeRepository.delete(existing); return false; })
            .orElseGet(() -> {
                try {
                    likeRepository.saveAndFlush(new PostLike(postId, userId, LocalDateTime.now()));
                    return true;
                } catch (DataIntegrityViolationException ex) {
                    throw new BusinessException("操作冲突，请刷新后重试");
                }
            });
    }

    @Transactional
    public boolean toggleFavorite(Long userId, Long postId) {
        checkUserAndPost(userId, postId);
        return favoriteRepository.findByPostIdAndUserId(postId, userId)
            .map(existing -> { favoriteRepository.delete(existing); return false; })
            .orElseGet(() -> {
                try {
                    favoriteRepository.saveAndFlush(new Favorite(postId, userId, LocalDateTime.now()));
                    return true;
                } catch (DataIntegrityViolationException ex) {
                    throw new BusinessException("操作冲突，请刷新后重试");
                }
            });
    }

    @Transactional
    public void submitReport(Long userId, TargetType targetType, Long targetId, String reason) {
        UserAccount user = userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException("用户不存在"));
        if (!user.isActive()) throw new BusinessException("当前账号不可举报");
        if (targetType == TargetType.POST) {
            postRepository.findById(targetId).orElseThrow(() -> new BusinessException("帖子不存在"));
        } else if (targetType == TargetType.COMMENT) {
            commentRepository.findById(targetId).orElseThrow(() -> new BusinessException("评论不存在"));
        }
        reason = reason == null ? "" : reason.trim();
        if (reason.isEmpty() || reason.length() > 500) {
            throw new BusinessException("举报理由不能为空且不能超过500字");
        }
        reportRepository.save(new Report(userId, targetType, targetId, reason));
    }

    @Transactional(readOnly = true)
    public long likeCount(Long postId) { return likeRepository.countByPostId(postId); }
    @Transactional(readOnly = true)
    public long favoriteCount(Long postId) { return favoriteRepository.countByPostId(postId); }
    @Transactional(readOnly = true)
    public boolean isLiked(Long userId, Long postId) {
        return userId != null && likeRepository.existsByPostIdAndUserId(postId, userId);
    }
    @Transactional(readOnly = true)
    public boolean isFavorited(Long userId, Long postId) {
        return userId != null && favoriteRepository.existsByPostIdAndUserId(postId, userId);
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> likeCounts(Collection<Post> posts) {
        List<Long> ids = posts.stream().map(Post::getId).toList();
        if (ids.isEmpty()) return Collections.emptyMap();
        return likeRepository.countByPostIds(ids).stream()
            .collect(Collectors.toMap(PostCountView::getPostId, PostCountView::getTotal));
    }

    private void checkUserAndPost(Long userId, Long postId) {
        UserAccount user = userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException("用户不存在"));
        if (!user.isActive()) throw new BusinessException("当前账号不可执行互动操作");
        Post post = postRepository.findById(postId)
            .orElseThrow(() -> new BusinessException("帖子不存在"));
        if (post.getStatus() != PostStatus.PUBLISHED) {
            throw new BusinessException("当前帖子不可执行该操作");
        }
    }
}
