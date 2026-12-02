package com.tickethub.repository;

import com.tickethub.entity.Estatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EstatusRepository extends JpaRepository<Estatus, Short> {
}
