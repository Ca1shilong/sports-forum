package com.caishilong.sportsforum.repository;

import com.caishilong.sportsforum.entity.Comment;
import com.caishilong.sportsforum.entity.PostStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    @Query("select c from Comment c join fetch c.author where c.post.id = :postId and c.status = :status order by c.createdAt asc")
    List<Comment> findVisibleByPost(@Param("postId") Long postId, @Param("status") PostStatus status);

    @Query("select c.post.id as postId, count(c.id) as total from Comment c where c.post.id in :postIds and c.status = :status group by c.post.id")
    List<PostCountView> countVisibleByPostIds(@Param("postIds") Collection<Long> postIds, @Param("status") PostStatus status);

    @Query("select c from Comment c join fetch c.author join fetch c.post order by c.createdAt desc")
    List<Comment> findRecentForAdmin(Pageable pageable);

    @Query(value = "select c from Comment c join fetch c.author join fetch c.post p join fetch p.section " +
        "where c.author.id = :userId and c.status = :status order by c.createdAt desc",
        countQuery = "select count(c) from Comment c where c.author.id = :userId and c.status = :status")
    Page<Comment> findMine(@Param("userId") Long userId, @Param("status") PostStatus status, Pageable pageable);

    long countByPostIdAndStatus(Long postId, PostStatus status);
}
