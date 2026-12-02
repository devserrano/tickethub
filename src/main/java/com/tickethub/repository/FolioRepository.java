package com.tickethub.repository;

import com.tickethub.dto.response.TicketSummary;
import com.tickethub.entity.Folio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FolioRepository extends JpaRepository<Folio, Long> {

    /** Los folios que creó una persona, ya con lo necesario para listarlos (una sola consulta, sin N+1). */
    @Query(value = """
            select new com.tickethub.dto.response.TicketSummary(
                f.id, f.titulo, f.idEstatus, e.nombre, e.etiquetaSolicitante, p.clave, f.creadoEn)
            from Folio f
            join Estatus e on e.id = f.idEstatus
            left join FolioDetalle d on d.idFolio = f.id
            left join Prioridad p on p.id = d.idPrioridad
            where f.idCreador = :idCreador
            order by f.creadoEn desc, f.id desc
            """,
            countQuery = "select count(f) from Folio f where f.idCreador = :idCreador")
    Page<TicketSummary> findSummariesByCreator(@Param("idCreador") Long idCreador, Pageable pageable);
}
