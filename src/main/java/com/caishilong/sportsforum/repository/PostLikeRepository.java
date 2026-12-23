package com.caishilong.sportsforum.repository;

import com.caishilong.sportsforum.entity.PostLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PostLikeRepository extends JpaRepository<PostLike, Long> {
    Optional<PostLike> findByPostIdAndUserId(Long postId, Long userId);
    long countByPostId(Long postId);
    boolean existsByPostIdAndUserId(Long postId, Long userId);

    @Query("select l.postId as postId, count(l.id) as total from PostLike l where l.postId in :postIds group by l.postId")
    List<PostCountView> countByPostIds(@Param("postIds") Collection<Long> postIds);
}
