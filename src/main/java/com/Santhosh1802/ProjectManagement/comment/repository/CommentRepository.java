package com.Santhosh1802.ProjectManagement.comment.repository;

import com.Santhosh1802.ProjectManagement.comment.entity.Comment;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface CommentRepository extends JpaRepository<Comment, UUID> {

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"author"})
    Page<Comment> findByTaskAndParentCommentIsNullOrderByCreatedAtAsc(Task task, Pageable pageable);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"author"})
    Page<Comment> findByTaskOrderByCreatedAtAsc(Task task, Pageable pageable);

    long countByTask(Task task);

    long countByTaskAndParentCommentIsNull(Task task);

    @org.springframework.data.jpa.repository.Query("""
    SELECT c FROM Comment c
    JOIN c.task t
    WHERE t.project.id IN :projectIds
      AND LOWER(c.content) LIKE LOWER(CONCAT('%', :keyword, '%'))
    ORDER BY c.createdAt DESC
    """)
    org.springframework.data.domain.Page<Comment> searchComments(
            @org.springframework.data.repository.query.Param("projectIds") java.util.Collection<UUID> projectIds,
            @org.springframework.data.repository.query.Param("keyword") String keyword,
            Pageable pageable
    );
}
