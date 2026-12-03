package com.Santhosh1802.ProjectManagement.timetracking.repository;

import com.Santhosh1802.ProjectManagement.timetracking.entity.ProjectExpense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProjectExpenseRepository extends JpaRepository<ProjectExpense, UUID> {

    @Query("""
            SELECT pe FROM ProjectExpense pe
            JOIN FETCH pe.createdBy cb
            WHERE pe.project.id = :projectId
            ORDER BY pe.incurredDate DESC, pe.createdAt DESC
            """)
    List<ProjectExpense> findAllByProjectIdOrderByDateDesc(@Param("projectId") UUID projectId);

    Optional<ProjectExpense> findByIdAndProjectId(UUID id, UUID projectId);

    @Query("""
            SELECT COALESCE(SUM(pe.amount), 0)
            FROM ProjectExpense pe
            WHERE pe.project.id = :projectId
            """)
    BigDecimal sumTotalAmountByProjectId(@Param("projectId") UUID projectId);

    @Query("""
            SELECT COALESCE(SUM(pe.amount), 0)
            FROM ProjectExpense pe
            WHERE pe.project.id = :projectId AND pe.billable = true
            """)
    BigDecimal sumBillableAmountByProjectId(@Param("projectId") UUID projectId);

    @Query("""
            SELECT pe.project.id, COALESCE(SUM(pe.amount), 0)
            FROM ProjectExpense pe
            WHERE pe.project.id IN :projectIds
            GROUP BY pe.project.id
            """)
    List<Object[]> sumTotalAmountByProjectIds(@Param("projectIds") Collection<UUID> projectIds);
}
