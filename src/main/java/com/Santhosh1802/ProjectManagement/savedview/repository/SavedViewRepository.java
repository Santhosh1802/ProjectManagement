package com.Santhosh1802.ProjectManagement.savedview.repository;

import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.savedview.entity.SavedView;
import com.Santhosh1802.ProjectManagement.savedview.entity.ViewTarget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SavedViewRepository extends JpaRepository<SavedView, UUID> {

    List<SavedView> findByOwnerAndViewTargetOrderByCreatedAtDesc(User owner, ViewTarget viewTarget);

    @Query("""
    SELECT sv FROM SavedView sv
    WHERE sv.owner.id = :userId
       OR (sv.isShared = true AND sv.project.id IN :projectIds)
    ORDER BY sv.isDefault DESC, sv.createdAt DESC
    """)
    List<SavedView> findAccessibleViews(
            @Param("userId") UUID userId,
            @Param("projectIds") Collection<UUID> projectIds
    );

    @Query("""
    SELECT sv FROM SavedView sv
    WHERE sv.viewTarget = :viewTarget
      AND (
          sv.owner.id = :userId
          OR (sv.isShared = true AND sv.project.id IN :projectIds)
      )
    ORDER BY sv.isDefault DESC, sv.createdAt DESC
    """)
    List<SavedView> findAccessibleViewsByTarget(
            @Param("viewTarget") ViewTarget viewTarget,
            @Param("userId") UUID userId,
            @Param("projectIds") Collection<UUID> projectIds
    );

    Optional<SavedView> findByOwnerAndViewTargetAndIsDefaultTrue(User owner, ViewTarget viewTarget);

    @Modifying
    @Query("UPDATE SavedView sv SET sv.isDefault = false WHERE sv.owner = :owner AND sv.viewTarget = :viewTarget")
    void clearDefaultViewsForOwnerAndTarget(@Param("owner") User owner, @Param("viewTarget") ViewTarget viewTarget);

    boolean existsByOwnerAndNameIgnoreCaseAndViewTarget(User owner, String name, ViewTarget viewTarget);
}
