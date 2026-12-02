package com.tickethub.repository;

import com.tickethub.dto.response.TicketSummary;
import com.tickethub.entity.Folio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FolioRepository extends JpaRepository<Folio, Long> {

    /**
     * Lista de folios con lo necesario para mostrarla, en una sola consulta (sin N+1). Cada filtro es opcional:
     * si llega vacío (null) no filtra. Así las cuatro listas (míos, bandeja, pendientes, todos) comparten consulta.
     */
    @Query(value = """
            select new com.tickethub.dto.response.TicketSummary(
                f.id, f.titulo, f.idEstatus, e.nombre, e.etiquetaSolicitante, p.clave,
                concat(c.nombres, ' ', c.apellidoPaterno), f.creadoEn)
            from Folio f
            join Estatus e on e.id = f.idEstatus
            join User c on c.id = f.idCreador
            left join FolioDetalle d on d.idFolio = f.id
            left join Prioridad p on p.id = d.idPrioridad
            where (:idCreador is null or f.idCreador = :idCreador)
              and (:idEstatus is null or f.idEstatus = :idEstatus)
              and (:idRevisor is null or d.idRevisor = :idRevisor)
              and (:idAgente is null or d.idAgente = :idAgente)
            order by f.creadoEn desc, f.id desc
            """,
            countQuery = """
            select count(f)
            from Folio f
            left join FolioDetalle d on d.idFolio = f.id
            where (:idCreador is null or f.idCreador = :idCreador)
              and (:idEstatus is null or f.idEstatus = :idEstatus)
              and (:idRevisor is null or d.idRevisor = :idRevisor)
              and (:idAgente is null or d.idAgente = :idAgente)
            """)
    Page<TicketSummary> findSummaries(@Param("idCreador") Long idCreador, @Param("idEstatus") Short idEstatus,
                                      @Param("idRevisor") Long idRevisor, @Param("idAgente") Long idAgente,
                                      Pageable pageable);
}
