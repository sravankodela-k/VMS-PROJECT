package com.example.potla_vms.auth.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.potla_vms.auth.entity.Role;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByName(String name);

    boolean existsByNameIgnoreCase(String name);

    @Query("select distinct r from Role r left join fetch r.permissions order by r.id")
    List<Role> findAllWithPermissions();

    @Query("select r.id from Role r join r.permissions p where p.code = :code")
    List<Long> findIdsByPermissionCode(@Param("code") String code);

    @Query("select r from Role r left join fetch r.permissions where r.id = :id")
    Optional<Role> findWithPermissionsById(@Param("id") Long id);
}
