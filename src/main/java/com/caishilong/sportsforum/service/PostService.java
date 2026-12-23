package com.caishilong.sportsforum.service;

import com.caishilong.sportsforum.entity.*;
import com.caishilong.sportsforum.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PostService {
    private final UserAccountRepository userRepository;
    private final SectionRepository sectionRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final PostImageRepository imageRepository;
    private final FileStorageService fileStorageService;

    public PostService(UserAccountRepository userRepository, SectionRepository sectionRepository,
                       PostRepository postRepository, CommentRepository commentRepository,
                       PostImageRepository imageRepository, FileStorageService fileStorageService) {
        this.userRepository = userRepository;
        this.sectionRepository = sectionRepository;
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.imageRepository = imageRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public Page<Post> list(Long sectionId, String keyword, String sort, int page, int size) {
        String cleanKeyword = keyword == null ? "" : keyword.trim();
        int safePage = Math.max(0, page);
        int safeSize = size == 5 || size == 20 ? size : 10;
        PageRequest pageable = PageRequest.of(safePage, safeSize);
        return switch (sort == null ? "latest" : sort) {
            case "oldest" -> postRepository.searchOldest(sectionId, cleanKeyword, pageable);
            case "views" -> postRepository.searchMostViewed(sectionId, cleanKeyword, pageable);
            case "comments" -> postRepository.searchMostCommented(sectionId, cleanKeyword, pageable);
            case "likes" -> postRepository.searchMostLiked(sectionId, cleanKeyword, pageable);
            default -> postRepository.searchLatest(sectionId, cleanKeyword, pageable);
        };
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> commentCounts(Collection<Post> posts) {
        List<Long> ids = posts.stream().map(Post::getId).toList();
        if (ids.isEmpty()) return Collections.emptyMap();
        return commentRepository.countVisibleByPostIds(ids, PostStatus.PUBLISHED).stream()
            .collect(Collectors.toMap(PostCountView::getPostId, PostCountView::getTotal));
    }

    @Transactional
    public Post publish(Long userId, Long sectionId, String title, String content, String sportType) {
        return publish(userId, sectionId, title, content, sportType, List.of(), List.of());
    }

    @Transactional(readOnly = true)
    public Map<Long, String> coverImages(Collection<Post> posts) {
        List<Long> ids = posts.stream().map(Post::getId).toList();
        if (ids.isEmpty()) return Collections.emptyMap();
        Map<Long, String> covers = new LinkedHashMap<>();
        for (PostImage image : imageRepository.findByPostIds(ids)) {
            covers.putIfAbsent(image.getPost().getId(), image.getImageUrl());
        }
        return covers;
    }

    @Transactional
    public Post publish(Long userId, Long sectionId, String title, String content, String sportType,
                        List<MultipartFile> images, List<Integer> imagePositions) {
        UserAccount user = requireActiveUser(userId, "当前账号不可发布内容");
        Section section = sectionRepository.findById(sectionId)
            .orElseThrow(() -> new BusinessException("板块不存在"));
        PostInput input = validatePostInput(title, content, sportType, section);
        Post post = new Post(user, section, input.title(), input.content(), input.sportType());
        post.publish();
        Post saved = postRepository.save(post);
        addImages(saved, input.content(), images, imagePositions);
        return saved;
    }

    @Transactional(readOnly = true)
    public Post getEditablePost(Long userId, Long postId) {
        UserAccount user = requireActiveUser(userId, "当前账号不可编辑内容");
        Post post = postRepository.findDetailById(postId)
            .orElseThrow(() -> new BusinessException("帖子不存在"));
        if (post.getStatus() == PostStatus.DELETED) throw new BusinessException("帖子已删除");
        requireAuthor(user, post);
        return post;
    }

    @Transactional
    public Post update(Long userId, Long postId, Long sectionId, String title, String content,
                       String sportType, List<MultipartFile> images, List<Integer> imagePositions) {
        UserAccount user = requireActiveUser(userId, "当前账号不可编辑内容");
        Post post = postRepository.findDetailById(postId)
            .orElseThrow(() -> new BusinessException("帖子不存在"));
        requireAuthor(user, post);
        if (post.getStatus() == PostStatus.DELETED) throw new BusinessException("已删除的帖子不能编辑");
        Section section = sectionRepository.findById(sectionId)
            .orElseThrow(() -> new BusinessException("板块不存在"));
        PostInput input = validatePostInput(title, content, sportType, section);
        post.update(section, input.title(), input.content(), input.sportType());
        addImages(post, input.content(), images, imagePositions);
        return post;
    }

    @Transactional
    public void softDelete(Long operatorId, Long postId) {
        UserAccount operator = requireActiveUser(operatorId, "当前账号不可删除内容");
        if (operator.getRole() != Role.ADMIN) {
            throw new BusinessException("只有管理员可以删除帖子");
        }
        Post post = postRepository.findById(postId)
            .orElseThrow(() -> new BusinessException("帖子不存在"));
        post.softDelete();
    }

    @Transactional
    public Post getPublishedDetail(Long postId) {
        Post post = postRepository.findDetailById(postId)
            .orElseThrow(() -> new BusinessException("帖子不存在"));
        if (post.getStatus() != PostStatus.PUBLISHED) {
            throw new BusinessException("帖子未发布或已被隐藏");
        }
        post.incrementViews();
        return post;
    }

    @Transactional(readOnly = true)
    public List<PostImage> getPostImages(Long postId) {
        return imageRepository.findByPostIdOrderByPositionAscSortOrderAsc(postId);
    }

    @Transactional(readOnly = true)
    public List<ContentBlock> buildContentBlocks(Post post) {
        String[] paragraphs = post.getContent().split("\\R", -1);
        List<PostImage> images = imageRepository.findByPostIdOrderByPositionAscSortOrderAsc(post.getId());
        Map<Integer, List<PostImage>> imagesByPosition = images.stream().collect(Collectors.groupingBy(
            image -> Math.max(0, Math.min(image.getPosition(), paragraphs.length)), Collectors.toList()));
        List<ContentBlock> blocks = new ArrayList<>();
        for (int position = 0; position <= paragraphs.length; position++) {
            for (PostImage image : imagesByPosition.getOrDefault(position, List.of())) {
                blocks.add(ContentBlock.image(image.getImageUrl(), image.getOriginalName()));
            }
            if (position < paragraphs.length && !paragraphs[position].isBlank()) {
                blocks.add(ContentBlock.text(paragraphs[position]));
            }
        }
        return blocks;
    }

    @Transactional
    public void deleteImage(Long userId, Long postId, Long imageId) {
        UserAccount user = requireActiveUser(userId, "当前账号不可删除图片");
        Post post = postRepository.findById(postId)
            .orElseThrow(() -> new BusinessException("帖子不存在"));
        requireAuthor(user, post);
        PostImage image = imageRepository.findByIdAndPostId(imageId, postId)
            .orElseThrow(() -> new BusinessException("图片不存在"));
        imageRepository.delete(image);
        fileStorageService.delete(image.getImageUrl());
    }

    @Transactional(readOnly = true)
    public List<Comment> getVisibleComments(Long postId) {
        return commentRepository.findVisibleByPost(postId, PostStatus.PUBLISHED);
    }

    @Transactional
    public void addComment(Long userId, Long postId, String content) {
        UserAccount user = requireActiveUser(userId, "当前账号不可评论");
        Post post = postRepository.findById(postId)
            .orElseThrow(() -> new BusinessException("帖子不存在"));
        if (post.getStatus() != PostStatus.PUBLISHED) {
            throw new BusinessException("当前帖子不可评论");
        }
        content = content == null ? "" : content.trim();
        if (content.isEmpty() || content.length() > 1000) {
            throw new BusinessException("评论不能为空且不能超过1000字");
        }
        commentRepository.save(new Comment(post, user, content));
    }

    @Transactional
    public void deleteComment(Long userId, Long postId, Long commentId) {
        UserAccount user = requireActiveUser(userId, "当前账号不可删除评论");
        Comment comment = commentRepository.findById(commentId)
            .orElseThrow(() -> new BusinessException("评论不存在"));
        if (!comment.getPost().getId().equals(postId)) throw new BusinessException("评论与帖子不匹配");
        if (!comment.getAuthor().getId().equals(userId)) requirePostOwnerOrAdmin(user, comment.getPost());
        comment.softDelete();
    }

    @Transactional(readOnly = true)
    public Page<Post> myPosts(Long userId, int page, int size) {
        return postRepository.findMine(userId, pageRequest(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Post> myLikedPosts(Long userId, int page, int size) {
        return postRepository.findLikedBy(userId, pageRequest(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Post> myFavoritePosts(Long userId, int page, int size) {
        return postRepository.findFavoritedBy(userId, pageRequest(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Comment> myComments(Long userId, int page, int size) {
        return commentRepository.findMine(userId, PostStatus.PUBLISHED, pageRequest(page, size));
    }

    private PageRequest pageRequest(int page, int size) {
        int safeSize = size == 5 || size == 20 ? size : 10;
        return PageRequest.of(Math.max(0, page), safeSize);
    }

    private void addImages(Post post, String content, List<MultipartFile> images, List<Integer> positions) {
        List<MultipartFile> selected = images == null ? List.of() : images.stream()
            .filter(file -> file != null && !file.isEmpty()).toList();
        long existingCount = imageRepository.countByPostId(post.getId());
        if (existingCount + selected.size() > FileStorageService.MAX_IMAGES) {
            throw new BusinessException("每篇帖子最多保留6张图片，请先删除不需要的旧图片");
        }
        List<FileStorageService.StoredImage> stored = fileStorageService.store(selected);
        int paragraphCount = content.split("\\R", -1).length;
        for (int index = 0; index < stored.size(); index++) {
            int position = paragraphCount;
            if (positions != null && index < positions.size() && positions.get(index) != null) {
                position = Math.max(0, Math.min(positions.get(index), paragraphCount));
            }
            FileStorageService.StoredImage file = stored.get(index);
            imageRepository.save(new PostImage(post, file.url(), file.originalName(), position, index));
        }
    }

    private PostInput validatePostInput(String title, String content, String sportType, Section section) {
        if (!section.isEnabled()) throw new BusinessException("该板块已停用");
        title = title == null ? "" : title.trim();
        content = content == null ? "" : content.trim();
        sportType = sportType == null ? "" : sportType.trim();
        if (title.isEmpty() || title.length() > 100) throw new BusinessException("标题不能为空且不能超过100字");
        if (content.isEmpty() || content.length() > 20000) throw new BusinessException("正文不能为空且不能超过20000字");
        if (sportType.length() > 30) throw new BusinessException("运动类型不能超过30字");
        return new PostInput(title, content, sportType.isEmpty() ? section.getSportType() : sportType);
    }

    private UserAccount requireActiveUser(Long userId, String inactiveMessage) {
        UserAccount user = userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException("用户不存在"));
        if (!user.isActive()) throw new BusinessException(inactiveMessage);
        return user;
    }

    private void requireAuthor(UserAccount user, Post post) {
        if (!post.getAuthor().getId().equals(user.getId())) {
            throw new BusinessException("只能编辑自己发布的帖子，他人的帖子不能编辑");
        }
    }

    private void requirePostOwnerOrAdmin(UserAccount user, Post post) {
        if (user.getRole() != Role.ADMIN && !post.getAuthor().getId().equals(user.getId())) {
            throw new BusinessException("只能管理自己发布帖子下的评论");
        }
    }

    private record PostInput(String title, String content, String sportType) {}
}
