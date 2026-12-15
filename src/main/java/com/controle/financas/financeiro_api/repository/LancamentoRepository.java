package com.controle.financas.financeiro_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.controle.financas.financeiro_api.model.Lancamento;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface LancamentoRepository extends JpaRepository<Lancamento, Long> {

    @Query("SELECT COALESCE(SUM(l.valor), 0) FROM Lancamento l WHERE l.usuario.id = :usuarioId AND l.pago = false AND l.tipoLancamento = :tipo")
    BigDecimal somarValoresEmAberto(@Param("usuarioId") Long usuarioId, @Param("tipo") String tipo);

    @Query("""
        SELECT l FROM Lancamento l
        LEFT JOIN FETCH l.conta
        LEFT JOIN FETCH l.categoria c
        LEFT JOIN FETCH c.categoriaPai
        LEFT JOIN FETCH l.centroCusto
        WHERE l.usuario.id = :usuarioId
        ORDER BY l.dataVencimento ASC, l.descricao ASC
    """)
    List<Lancamento> findAllComDetalhesByUsuarioId(@Param("usuarioId") Long usuarioId);

    @Query("""
        SELECT l FROM Lancamento l
        LEFT JOIN FETCH l.conta
        LEFT JOIN FETCH l.categoria c
        LEFT JOIN FETCH c.categoriaPai
        LEFT JOIN FETCH l.centroCusto
        WHERE l.usuario.id = :usuarioId
          AND UPPER(l.tipoLancamento) = UPPER(:tipo)
          AND l.dataVencimento >= :dataInicio
          AND l.dataVencimento <= :dataFim
        ORDER BY l.dataVencimento ASC, l.descricao ASC
    """)
    List<Lancamento> filtrarPorPeriodoComDetalhes(
            @Param("usuarioId") Long usuarioId,
            @Param("tipo") String tipo,
            @Param("dataInicio") LocalDate dataInicio,
            @Param("dataFim") LocalDate dataFim
    );

    boolean existsByCategoriaId(Long categoriaId);
    boolean existsByContaId(Long contaId);
    boolean existsByCentroCustoId(Long centroCustoId);
}
