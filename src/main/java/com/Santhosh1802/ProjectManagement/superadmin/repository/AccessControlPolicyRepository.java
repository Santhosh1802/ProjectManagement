package com.Santhosh1802.ProjectManagement.superadmin.repository;

import com.Santhosh1802.ProjectManagement.superadmin.entity.AccessControlPolicyEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AccessControlPolicyRepository extends JpaRepository<AccessControlPolicyEntity, String> {
}
