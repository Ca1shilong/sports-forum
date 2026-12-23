package com.caishilong.sportsforum.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "comment", indexes = @Index(name = "idx_comment_post_created", columnList = "post_id,created_at"))
public class Comment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private UserAccount author;
    @Column(nullable = false, length = 1000)
    private String content;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12)
    private PostStatus status = PostStatus.PUBLISHED;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Comment() {}
    public Comment(Post post, UserAccount author, String content) {
        this.post = post;
        this.author = author;
        this.content = content;
    }
    public void hide() { this.status = PostStatus.HIDDEN; }
    public void restore() { this.status = PostStatus.PUBLISHED; }
    public void softDelete() { this.status = PostStatus.DELETED; }
    public Long getId() { return id; }
    public Post getPost() { return post; }
    public UserAccount getAuthor() { return author; }
    public String getContent() { return content; }
    public PostStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
