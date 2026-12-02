package com.tickethub.repository;

import com.tickethub.entity.Categoria;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaRepository extends JpaRepository<Categoria, Short> {

    /** Solo las activas: las inactivas no se pueden elegir al crear ni al corregir un folio (TIC-01). */
    List<Categoria> findByActivaTrueOrderByNombreAsc();
}
