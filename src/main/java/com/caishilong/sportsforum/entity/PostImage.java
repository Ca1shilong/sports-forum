package com.caishilong.sportsforum.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "post_image", indexes = @Index(name = "idx_image_post_position", columnList = "post_id,position,sort_order"))
public class PostImage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;
    @Column(nullable = false, length = 300)
    private String imageUrl;
    @Column(nullable = false, length = 120)
    private String originalName;
    @Column(nullable = false)
    private int position;
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected PostImage() {}

    public PostImage(Post post, String imageUrl, String originalName, int position, int sortOrder) {
        this.post = post;
        this.imageUrl = imageUrl;
        this.originalName = originalName;
        this.position = position;
        this.sortOrder = sortOrder;
    }

    public Long getId() { return id; }
    public Post getPost() { return post; }
    public String getImageUrl() { return imageUrl; }
    public String getOriginalName() { return originalName; }
    public int getPosition() { return position; }
    public int getSortOrder() { return sortOrder; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
