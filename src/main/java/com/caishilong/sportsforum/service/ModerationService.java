package com.caishilong.sportsforum.service;

import com.caishilong.sportsforum.entity.*;
import com.caishilong.sportsforum.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ModerationService {
    private final UserAccountRepository userRepository;
    private final ReportRepository reportRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final ModerationRecordRepository recordRepository;
    private final SectionRepository sectionRepository;

    public ModerationService(UserAccountRepository userRepository, ReportRepository reportRepository,
                             PostRepository postRepository, CommentRepository commentRepository,
                             ModerationRecordRepository recordRepository, SectionRepository sectionRepository) {
        this.userRepository = userRepository;
        this.reportRepository = reportRepository;
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.recordRepository = recordRepository;
        this.sectionRepository = sectionRepository;
    }

    @Transactional
    public void handle(Long adminId, Long reportId, ModerationAction action, String note) {
        UserAccount admin = userRepository.findById(adminId)
            .orElseThrow(() -> new BusinessException("管理员不存在"));
        if (admin.getRole() != Role.ADMIN) throw new BusinessException("无审核权限");

        Report report = reportRepository.findByIdForUpdate(reportId)
            .orElseThrow(() -> new BusinessException("举报单不存在"));
        if (report.getStatus() == ReportStatus.PENDING) report.startHandle();
        if (report.getStatus() != ReportStatus.PROCESSING) {
            throw new BusinessException("该举报已完成处理");
        }
        if (action == ModerationAction.HIDE_CONTENT) {
            hideTarget(report.getTargetType(), report.getTargetId());
            report.resolve();
        } else if (action == ModerationAction.REJECT) {
            report.reject();
        } else {
            throw new BusinessException("不支持的处理动作");
        }
        report.completeBy(adminId, note == null ? "" : note.trim(), LocalDateTime.now());
        recordRepository.save(new ModerationRecord(reportId, adminId, report.getTargetType(),
            report.getTargetId(), action, note, LocalDateTime.now()));
        reportRepository.save(report);
    }

    @Transactional(readOnly = true)
    public List<Report> pendingReports() { return reportRepository.findByStatusOrderByCreatedAtAsc(ReportStatus.PENDING); }
    @Transactional(readOnly = true)
    public List<Report> allReports() { return reportRepository.findAllByOrderByCreatedAtDesc(); }
    @Transactional(readOnly = true)
    public List<ModerationRecord> recentRecords() { return recordRepository.findTop20ByOrderByCreatedAtDesc(); }
    @Transactional(readOnly = true)
    public List<UserAccount> allUsers() { return userRepository.findAllByOrderByCreatedAtDesc(); }
    @Transactional(readOnly = true)
    public List<Section> allSections() { return sectionRepository.findAllByOrderBySortOrderAsc(); }
    @Transactional(readOnly = true)
    public List<Post> recentPosts() { return postRepository.findRecentForAdmin(PageRequest.of(0, 100)); }
    @Transactional(readOnly = true)
    public List<Comment> recentComments() { return commentRepository.findRecentForAdmin(PageRequest.of(0, 100)); }

    @Transactional
    public void togglePostPinned(Long adminId, Long postId) {
        requireAdmin(adminId);
        Post post = postRepository.findById(postId).orElseThrow(() -> new BusinessException("帖子不存在"));
        if (post.getStatus() == PostStatus.DELETED) throw new BusinessException("已删除的帖子不能置顶");
        post.setPinned(!post.isPinned());
    }

    @Transactional
    public void togglePostFeatured(Long adminId, Long postId) {
        requireAdmin(adminId);
        Post post = postRepository.findById(postId).orElseThrow(() -> new BusinessException("帖子不存在"));
        if (post.getStatus() == PostStatus.DELETED) throw new BusinessException("已删除的帖子不能加精");
        post.setFeatured(!post.isFeatured());
    }

    @Transactional
    public void togglePostVisibility(Long adminId, Long postId) {
        requireAdmin(adminId);
        Post post = postRepository.findById(postId).orElseThrow(() -> new BusinessException("帖子不存在"));
        if (post.getStatus() == PostStatus.PUBLISHED) post.hide();
        else if (post.getStatus() == PostStatus.HIDDEN) post.restore();
        else throw new BusinessException("当前帖子状态不可切换");
    }

    @Transactional
    public void toggleCommentVisibility(Long adminId, Long commentId) {
        requireAdmin(adminId);
        Comment comment = commentRepository.findById(commentId)
            .orElseThrow(() -> new BusinessException("评论不存在"));
        if (comment.getStatus() == PostStatus.PUBLISHED) comment.hide();
        else if (comment.getStatus() == PostStatus.HIDDEN) comment.restore();
        else throw new BusinessException("已删除的评论不能恢复");
    }

    @Transactional
    public void addSection(Long adminId, String name, String description, String sportType, int sortOrder) {
        requireAdmin(adminId);
        name = name == null ? "" : name.trim();
        if (name.isEmpty() || name.length() > 30) throw new BusinessException("板块名称不能为空且不能超过30字");
        sectionRepository.save(new Section(name, description == null ? "" : description.trim(),
            sportType == null ? "综合" : sportType.trim(), sortOrder));
    }

    @Transactional
    public void toggleSection(Long adminId, Long sectionId) {
        requireAdmin(adminId);
        Section section = sectionRepository.findById(sectionId)
            .orElseThrow(() -> new BusinessException("板块不存在"));
        section.setEnabled(!section.isEnabled());
    }

    @Transactional
    public void toggleUser(Long adminId, Long userId) {
        requireAdmin(adminId);
        if (adminId.equals(userId)) throw new BusinessException("不能停用当前登录的管理员账号");
        UserAccount user = userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException("用户不存在"));
        user.setActive(!user.isActive());
    }

    private void requireAdmin(Long adminId) {
        UserAccount admin = userRepository.findById(adminId)
            .orElseThrow(() -> new BusinessException("管理员不存在"));
        if (admin.getRole() != Role.ADMIN) throw new BusinessException("无管理权限");
    }

    private void hideTarget(TargetType type, Long targetId) {
        if (type == TargetType.POST) {
            postRepository.findById(targetId).ifPresent(Post::hide);
        } else if (type == TargetType.COMMENT) {
            commentRepository.findById(targetId).ifPresent(Comment::hide);
        }
    }
}
