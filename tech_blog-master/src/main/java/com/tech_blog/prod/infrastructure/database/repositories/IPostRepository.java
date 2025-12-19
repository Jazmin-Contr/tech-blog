package com.tech_blog.prod.infrastructure.database.repositories;

import com.tech_blog.prod.infrastructure.database.entities.PostEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface IPostRepository  extends JpaRepository<PostEntity, Long> {

    Page<PostEntity> findByCategory_Id(Long categoryId, Pageable pageable);
    Page<PostEntity> findByIsFeaturedTrue(Pageable pageable);

    // Query para obtener posts ordenados por cantidad de comentarios (más comentados primero)
    @Query("SELECT p FROM PostEntity p LEFT JOIN p.comments c GROUP BY p ORDER BY COUNT(c) DESC, p.createdAt DESC")
    Page<PostEntity> findAllOrderByCommentsCount(Pageable pageable);

    // Query para obtener posts de una categoría ordenados por cantidad de comentarios
    @Query("SELECT p FROM PostEntity p LEFT JOIN p.comments c WHERE p.category.id = :categoryId GROUP BY p ORDER BY COUNT(c) DESC, p.createdAt DESC")
    Page<PostEntity> findByCategoryIdOrderByCommentsCount(@Param("categoryId") Long categoryId, Pageable pageable);
}