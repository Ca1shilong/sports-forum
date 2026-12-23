package com.caishilong.sportsforum.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "post", indexes = {
    @Index(name = "idx_post_section_created", columnList = "section_id,created_at"),
    @Index(name = "idx_post_status_created", columnList = "status,created_at")
})
public class Post {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private UserAccount author;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "section_id", nullable = false)
    private Section section;
    @Column(nullable = false, length = 100)
    private String title;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;
    @Column(nullable = false, length = 30)
    private String sportType;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12)
    private PostStatus status = PostStatus.DRAFT;
    @Column(nullable = false)
    private long views = 0;
    @Column(nullable = false)
    private boolean pinned = false;
    @Column(nullable = false)
    private boolean featured = false;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    protected Post() {}
    public Post(UserAccount author, Section section, String title, String content, String sportType) {
        this.author = author;
        this.section = section;
        this.title = title;
        this.content = content;
        this.sportType = sportType;
    }
    public void publish() {
        this.status = PostStatus.PUBLISHED;
        this.views = 0;
        this.createdAt = LocalDateTime.now();
    }
    public void update(Section section, String title, String content, String sportType) {
        this.section = section;
        this.title = title;
        this.content = content;
        this.sportType = sportType;
        this.updatedAt = LocalDateTime.now();
    }
    public void hide() { this.status = PostStatus.HIDDEN; }
    public void restore() { this.status = PostStatus.PUBLISHED; }
    public void softDelete() { this.status = PostStatus.DELETED; }
    public void setPinned(boolean pinned) { this.pinned = pinned; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public void incrementViews() { this.views++; }
    public Long getId() { return id; }
    public UserAccount getAuthor() { return author; }
    public Section getSection() { return section; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public String getSportType() { return sportType; }
    public PostStatus getStatus() { return status; }
    public long getViews() { return views; }
    public boolean isPinned() { return pinned; }
    public boolean isFeatured() { return featured; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
