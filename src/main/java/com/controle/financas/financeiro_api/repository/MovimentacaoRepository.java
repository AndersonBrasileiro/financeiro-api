package com.controle.financas.financeiro_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.controle.financas.financeiro_api.model.Movimentacao;
import java.util.List;

public interface MovimentacaoRepository extends JpaRepository<Movimentacao, Long> {

    @Query("""
        SELECT m FROM Movimentacao m
        LEFT JOIN FETCH m.conta
        LEFT JOIN FETCH m.categoria c
        LEFT JOIN FETCH c.categoriaPai
        LEFT JOIN FETCH m.centroCusto
        WHERE m.conta.id = :contaId
        ORDER BY m.dataHora DESC
    """)
    List<Movimentacao> findByContaIdOrderByDataHoraDesc(@Param("contaId") Long contaId);

    List<Movimentacao> findByLancamentoId(Long lancamentoId);
    List<Movimentacao> findByTransferenciaId(Long transferenciaId);
}
