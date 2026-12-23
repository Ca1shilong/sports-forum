package com.caishilong.sportsforum.repository;

import com.caishilong.sportsforum.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {
    String SEARCH = """
        select p from Post p join fetch p.author join fetch p.section
        where p.status = com.caishilong.sportsforum.entity.PostStatus.PUBLISHED
          and (:sectionId is null or p.section.id = :sectionId)
          and (:keyword = '' or lower(p.title) like lower(concat('%', :keyword, '%'))
               or lower(p.content) like lower(concat('%', :keyword, '%'))
               or lower(p.author.nickname) like lower(concat('%', :keyword, '%'))
               or lower(p.section.name) like lower(concat('%', :keyword, '%')))
        """;
    String COUNT_SEARCH = """
        select count(p) from Post p
        where p.status = com.caishilong.sportsforum.entity.PostStatus.PUBLISHED
          and (:sectionId is null or p.section.id = :sectionId)
          and (:keyword = '' or lower(p.title) like lower(concat('%', :keyword, '%'))
               or lower(p.content) like lower(concat('%', :keyword, '%'))
               or lower(p.author.nickname) like lower(concat('%', :keyword, '%'))
               or lower(p.section.name) like lower(concat('%', :keyword, '%')))
        """;

    @Query(value = SEARCH + " order by p.pinned desc, p.createdAt desc", countQuery = COUNT_SEARCH)
    Page<Post> searchLatest(@Param("sectionId") Long sectionId, @Param("keyword") String keyword, Pageable pageable);

    @Query(value = SEARCH + " order by p.pinned desc, p.createdAt asc", countQuery = COUNT_SEARCH)
    Page<Post> searchOldest(@Param("sectionId") Long sectionId, @Param("keyword") String keyword, Pageable pageable);

    @Query(value = SEARCH + " order by p.pinned desc, p.views desc, p.createdAt desc", countQuery = COUNT_SEARCH)
    Page<Post> searchMostViewed(@Param("sectionId") Long sectionId, @Param("keyword") String keyword, Pageable pageable);

    @Query(value = SEARCH + " order by p.pinned desc, " +
        "(select count(c.id) from Comment c where c.post = p and c.status = com.caishilong.sportsforum.entity.PostStatus.PUBLISHED) desc, " +
        "p.createdAt desc", countQuery = COUNT_SEARCH)
    Page<Post> searchMostCommented(@Param("sectionId") Long sectionId, @Param("keyword") String keyword, Pageable pageable);

    @Query(value = SEARCH + " order by p.pinned desc, " +
        "(select count(l.id) from PostLike l where l.postId = p.id) desc, p.createdAt desc", countQuery = COUNT_SEARCH)
    Page<Post> searchMostLiked(@Param("sectionId") Long sectionId, @Param("keyword") String keyword, Pageable pageable);

    @Query(value = "select p from Post p join fetch p.author join fetch p.section " +
        "where p.author.id = :userId and p.status <> com.caishilong.sportsforum.entity.PostStatus.DELETED " +
        "order by p.createdAt desc", countQuery = "select count(p) from Post p " +
        "where p.author.id = :userId and p.status <> com.caishilong.sportsforum.entity.PostStatus.DELETED")
    Page<Post> findMine(@Param("userId") Long userId, Pageable pageable);

    @Query(value = "select p from Post p join fetch p.author join fetch p.section " +
        "where p.status = com.caishilong.sportsforum.entity.PostStatus.PUBLISHED " +
        "and p.id in (select l.postId from PostLike l where l.userId = :userId) order by p.createdAt desc",
        countQuery = "select count(p) from Post p where p.status = com.caishilong.sportsforum.entity.PostStatus.PUBLISHED " +
        "and p.id in (select l.postId from PostLike l where l.userId = :userId)")
    Page<Post> findLikedBy(@Param("userId") Long userId, Pageable pageable);

    @Query(value = "select p from Post p join fetch p.author join fetch p.section " +
        "where p.status = com.caishilong.sportsforum.entity.PostStatus.PUBLISHED " +
        "and p.id in (select f.postId from Favorite f where f.userId = :userId) order by p.createdAt desc",
        countQuery = "select count(p) from Post p where p.status = com.caishilong.sportsforum.entity.PostStatus.PUBLISHED " +
        "and p.id in (select f.postId from Favorite f where f.userId = :userId)")
    Page<Post> findFavoritedBy(@Param("userId") Long userId, Pageable pageable);

    @Query("select p from Post p join fetch p.author join fetch p.section where p.id = :id")
    Optional<Post> findDetailById(@Param("id") Long id);

    @Query("select p from Post p join fetch p.author join fetch p.section order by p.createdAt desc")
    List<Post> findRecentForAdmin(Pageable pageable);

    long countBySection_Id(Long sectionId);

    Optional<Post> findByTitleAndSection_Id(String title, Long sectionId);
}
