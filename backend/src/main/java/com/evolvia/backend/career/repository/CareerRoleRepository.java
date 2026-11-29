package com.evolvia.backend.career.repository;

import com.evolvia.backend.career.entity.CareerRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CareerRoleRepository extends JpaRepository<CareerRole, UUID> {
    List<CareerRole> findAllByOrderByNameAsc();
}

