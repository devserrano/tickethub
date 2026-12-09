package com.tickethub.repository;

import com.tickethub.entity.Categoria;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaRepository extends JpaRepository<Categoria, Short> {

    List<Categoria> findByActivaTrueOrderByNombreAsc();
}
