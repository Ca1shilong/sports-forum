package com.caishilong.sportsforum.repository;

import com.caishilong.sportsforum.entity.PostImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PostImageRepository extends JpaRepository<PostImage, Long> {
    List<PostImage> findByPostIdOrderByPositionAscSortOrderAsc(Long postId);
    Optional<PostImage> findByIdAndPostId(Long id, Long postId);
    long countByPostId(Long postId);

    @Query("select i from PostImage i where i.post.id in :postIds order by i.post.id asc, i.position asc, i.sortOrder asc")
    List<PostImage> findByPostIds(@Param("postIds") Collection<Long> postIds);
}
