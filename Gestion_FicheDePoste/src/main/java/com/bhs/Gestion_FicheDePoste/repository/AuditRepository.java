package com.bhs.Gestion_FicheDePoste.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.bhs.Gestion_FicheDePoste.entity.Audit;
import com.bhs.Gestion_FicheDePoste.entity.Audit.AuditAction;

@Repository
public interface AuditRepository extends JpaRepository<Audit, Integer> {

    @Query("select a from Audit a where a.fiche.fiche_id = :ficheId order by a.dateAction desc, a.audit_id desc")
    List<Audit> findByFicheId(@Param("ficheId") Integer ficheId);

    @Query("select a from Audit a where a.user.user_id = :userId order by a.dateAction desc, a.audit_id desc")
    List<Audit> findByUserId(@Param("userId") Integer userId);

    List<Audit> findByActionOrderByDateActionDesc(AuditAction action);

    @Query("select count(a) from Audit a where a.user.user_id = :userId and a.action = :action and a.dateAction >= :depuis")
    long countByUserAndActionSince(@Param("userId") Integer userId, @Param("action") AuditAction action,
                                   @Param("depuis") LocalDateTime depuis);

    List<Audit> findByDateActionBetweenOrderByDateActionDesc(LocalDateTime start, LocalDateTime end);
}