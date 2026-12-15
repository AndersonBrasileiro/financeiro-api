package com.controle.financas.financeiro_api.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.controle.financas.financeiro_api.model.Categoria;
import com.controle.financas.financeiro_api.model.Conta;
import com.controle.financas.financeiro_api.model.Lancamento;
import com.controle.financas.financeiro_api.model.Movimentacao;
import com.controle.financas.financeiro_api.model.Usuario;
import com.controle.financas.financeiro_api.repository.CategoriaRepository;
import com.controle.financas.financeiro_api.repository.ContaRepository;
import com.controle.financas.financeiro_api.repository.LancamentoRepository;
import com.controle.financas.financeiro_api.repository.MovimentacaoRepository;

@Service
public class LancamentoService {

    private final LancamentoRepository lancamentoRepository;
    private final ContaRepository contaRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final CategoriaRepository categoriaRepository;

    private static final DateTimeFormatter FMT_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public LancamentoService(LancamentoRepository lancamentoRepository,
            ContaRepository contaRepository,
            MovimentacaoRepository movimentacaoRepository,
            CategoriaRepository categoriaRepository) {
        this.lancamentoRepository = lancamentoRepository;
        this.contaRepository = contaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    private Usuario getUsuarioLogado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (Usuario) auth.getPrincipal();
    }

    private void validarPeriodoAberto(Conta conta, LocalDate dataOperacao) {
        if (conta != null && conta.getDataFechamento() != null && dataOperacao != null) {
            if (!dataOperacao.isAfter(conta.getDataFechamento())) {
                throw new IllegalStateException(
                        "A conta \"" + conta.getNome() + "\" está fechada/conciliada até "
                                + conta.getDataFechamento().format(FMT_BR)
                                + ". Não é permitido movimentar ou estornar lançamentos até esta data. Reabra o período na tela de Contas Bancárias se precisar ajustar.");
            }
        }
    }

    private void validarCategoriaAnalitica(Categoria categoriaRef) {
        if (categoriaRef == null || categoriaRef.getId() == null) {
            throw new IllegalArgumentException("A categoria do lançamento é obrigatória.");
        }
        Long catId = Objects.requireNonNull(categoriaRef.getId());
        Categoria categoriaCompleta = categoriaRepository.findById(catId)
                .orElseThrow(() -> new IllegalArgumentException("Categoria não encontrada."));

        if (categoriaCompleta.getCategoriaPai() == null) {
            throw new IllegalStateException(
                    "Não é permitido lançar diretamente em uma categoria sintética (Grupo Pai). Selecione uma subcategoria analítica.");
        }
    }

    @Transactional
    public Lancamento salvar(Lancamento lancamento) {
        validarCategoriaAnalitica(lancamento.getCategoria());

        lancamento.setUsuario(getUsuarioLogado());
        if (lancamento.isPago() && lancamento.getDataPagamento() == null) {
            lancamento.setDataPagamento(
                    lancamento.getDataVencimento() != null ? lancamento.getDataVencimento() : LocalDate.now());
        }

        Lancamento lancamentoSalvo = lancamentoRepository.save(lancamento);

        if (lancamentoSalvo.isPago()) {
            efetuarBaixa(lancamentoSalvo);
        }

        return lancamentoSalvo;
    }

    @Transactional
    public List<Lancamento> replicar(Lancamento lancamentoBase, int quantidadeParcelas, boolean numerarParcelas) {
        if (quantidadeParcelas < 2 || quantidadeParcelas > 60) {
            throw new IllegalArgumentException("A quantidade de parcelas/repetições deve ser entre 2 e 60.");
        }

        validarCategoriaAnalitica(lancamentoBase.getCategoria());

        Usuario usuarioLogado = getUsuarioLogado();
        LocalDate dataVencimentoInicial = lancamentoBase.getDataVencimento();
        if (dataVencimentoInicial == null) {
            throw new IllegalArgumentException("A data de vencimento inicial é obrigatória.");
        }

        String descricaoOriginal = lancamentoBase.getDescricao() != null ? lancamentoBase.getDescricao().trim() : "";
        boolean primeiraPaga = lancamentoBase.isPago();
        LocalDate dataPagamentoPrimeira = lancamentoBase.getDataPagamento() != null
                ? lancamentoBase.getDataPagamento()
                : dataVencimentoInicial;

        List<Lancamento> criados = new ArrayList<>();

        for (int i = 0; i < quantidadeParcelas; i++) {
            Lancamento parcela = new Lancamento();
            parcela.setUsuario(usuarioLogado);
            parcela.setTipoLancamento(lancamentoBase.getTipoLancamento());
            parcela.setValor(lancamentoBase.getValor());
            parcela.setConta(lancamentoBase.getConta());
            parcela.setCategoria(lancamentoBase.getCategoria());
            parcela.setCentroCusto(lancamentoBase.getCentroCusto());
            parcela.setFavorecido(lancamentoBase.getFavorecido());
            parcela.setDataVencimento(dataVencimentoInicial.plusMonths(i));

            if (numerarParcelas) {
                parcela.setDescricao(descricaoOriginal + " (" + (i + 1) + "/" + quantidadeParcelas + ")");
            } else {
                parcela.setDescricao(descricaoOriginal);
            }

            if (i == 0 && primeiraPaga) {
                parcela.setPago(true);
                parcela.setDataPagamento(dataPagamentoPrimeira);
            } else {
                parcela.setPago(false);
                parcela.setDataPagamento(null);
            }

            Lancamento salva = lancamentoRepository.save(parcela);
            if (salva.isPago()) {
                efetuarBaixa(salva);
            }
            criados.add(salva);
        }

        return criados;
    }

    @Transactional
    public Lancamento atualizar(Long id, Lancamento dadosAtualizados) {
        Lancamento lancamentoExistente = buscarPorId(id);

        if (lancamentoExistente.isPago()) {
            throw new IllegalStateException("Não é permitido alterar um título que já foi liquidado/baixado.");
        }

        validarCategoriaAnalitica(dadosAtualizados.getCategoria());

        lancamentoExistente.setDescricao(dadosAtualizados.getDescricao());
        lancamentoExistente.setValor(dadosAtualizados.getValor());
        lancamentoExistente.setDataVencimento(dadosAtualizados.getDataVencimento());
        lancamentoExistente.setConta(dadosAtualizados.getConta());
        lancamentoExistente.setCategoria(dadosAtualizados.getCategoria());
        lancamentoExistente.setCentroCusto(dadosAtualizados.getCentroCusto());
        lancamentoExistente.setFavorecido(dadosAtualizados.getFavorecido());

        return lancamentoRepository.save(lancamentoExistente);
    }

    private void efetuarBaixa(Lancamento lancamento) {
        Long contaId = Objects.requireNonNull(lancamento.getConta().getId(), "ID da conta não pode ser nulo");
        Conta conta = contaRepository.findById(contaId)
                .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada com o ID informado."));

        LocalDate dataRef = lancamento.getDataPagamento() != null ? lancamento.getDataPagamento() : LocalDate.now();
        validarPeriodoAberto(conta, dataRef);

        BigDecimal valor = lancamento.getValor();

        if ("RECEITA".equalsIgnoreCase(lancamento.getTipoLancamento())) {
            conta.setSaldoAtual(conta.getSaldoAtual().add(valor));
        } else if ("DESPESA".equalsIgnoreCase(lancamento.getTipoLancamento())) {
            conta.setSaldoAtual(conta.getSaldoAtual().subtract(valor));
        }

        contaRepository.save(conta);
        lancamento.setConta(conta);

        Movimentacao movimento = new Movimentacao();
        movimento.setDataHora(dataRef.atTime(LocalTime.now()));
        movimento.setValor(valor);
        movimento.setConta(conta);
        movimento.setLancamento(lancamento);
        movimento.setCategoria(lancamento.getCategoria());
        movimento.setCentroCusto(lancamento.getCentroCusto());

        if ("RECEITA".equalsIgnoreCase(lancamento.getTipoLancamento())) {
            movimento.setTipoMovimentacao("ENTRADA");
            movimento.setHistorico("Recto " + lancamento.getDescricao());
        } else {
            movimento.setTipoMovimentacao("SAIDA");
            movimento.setHistorico("Pagto " + lancamento.getDescricao());
        }

        movimentacaoRepository.save(movimento);
    }

    @Transactional
    public Lancamento baixarLancamento(Long id, LocalDate dataBaixa) {
        Lancamento lancamento = buscarPorId(id);

        if (lancamento.isPago()) {
            throw new IllegalStateException("Este lançamento já encontra-se baixado/pago.");
        }

        lancamento.setPago(true);
        lancamento.setDataPagamento(dataBaixa != null ? dataBaixa : LocalDate.now());

        Lancamento lancamentoAtualizado = lancamentoRepository.save(lancamento);
        efetuarBaixa(lancamentoAtualizado);

        return lancamentoAtualizado;
    }

    @Transactional
    public List<Lancamento> baixarEmLote(List<Long> ids, LocalDate dataPagamentoUnica) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("Selecione ao menos um lançamento para efetuar a baixa em lote.");
        }

        List<Lancamento> baixados = new ArrayList<>();
        for (Long id : ids) {
            Lancamento lancamento = buscarPorId(id);
            if (lancamento.isPago()) {
                throw new IllegalStateException("O lançamento \"" + lancamento.getDescricao() + "\" já está baixado.");
            }
            LocalDate dataEfetiva = dataPagamentoUnica != null
                    ? dataPagamentoUnica
                    : (lancamento.getDataVencimento() != null ? lancamento.getDataVencimento() : LocalDate.now());

            lancamento.setPago(true);
            lancamento.setDataPagamento(dataEfetiva);

            Lancamento salvo = lancamentoRepository.save(lancamento);
            efetuarBaixa(salvo);
            baixados.add(salvo);
        }
        return baixados;
    }

    @Transactional
    public Lancamento estornarLancamento(Long id) {
        Lancamento lancamento = buscarPorId(id);

        if (!lancamento.isPago()) {
            throw new IllegalStateException("Apenas títulos já baixados/pagos podem ser estornados.");
        }

        Long contaId = Objects.requireNonNull(lancamento.getConta().getId(), "ID da conta não pode ser nulo");
        Conta conta = contaRepository.findById(contaId)
                .orElseThrow(() -> new IllegalArgumentException("Conta vinculada não encontrada."));

        LocalDate dataBaixaOriginal = lancamento.getDataPagamento() != null ? lancamento.getDataPagamento()
                : lancamento.getDataVencimento();
        validarPeriodoAberto(conta, dataBaixaOriginal);

        List<Movimentacao> movimentacoes = movimentacaoRepository.findByLancamentoId(lancamento.getId());
        if (!movimentacoes.isEmpty()) {
            movimentacaoRepository.deleteAll(movimentacoes);
        }

        BigDecimal valor = lancamento.getValor();
        if ("RECEITA".equalsIgnoreCase(lancamento.getTipoLancamento())) {
            conta.setSaldoAtual(conta.getSaldoAtual().subtract(valor));
        } else if ("DESPESA".equalsIgnoreCase(lancamento.getTipoLancamento())) {
            conta.setSaldoAtual(conta.getSaldoAtual().add(valor));
        }
        contaRepository.save(conta);

        lancamento.setPago(false);
        lancamento.setDataPagamento(null);

        return lancamentoRepository.save(lancamento);
    }

        public List<Lancamento> listarTodos() {
        Usuario usuarioLogado = getUsuarioLogado();
        return lancamentoRepository.findAllComDetalhesByUsuarioId(usuarioLogado.getId());
    }

        public List<Lancamento> filtrar(String tipoLancamento, LocalDate dataInicio, LocalDate dataFim,
            Long contaId, Long centroCustoId, Long categoriaId) {
        Usuario usuarioLogado = getUsuarioLogado();

        List<Lancamento> base = (tipoLancamento != null && !tipoLancamento.isBlank() && dataInicio != null && dataFim != null)
                ? lancamentoRepository.filtrarPorPeriodoComDetalhes(usuarioLogado.getId(), tipoLancamento, dataInicio, dataFim)
                : lancamentoRepository.findAllComDetalhesByUsuarioId(usuarioLogado.getId());

        return base.stream()
                .filter(l -> tipoLancamento == null || tipoLancamento.isBlank() || l.getTipoLancamento().equalsIgnoreCase(tipoLancamento))
                .filter(l -> dataInicio == null || !l.getDataVencimento().isBefore(dataInicio))
                .filter(l -> dataFim == null || !l.getDataVencimento().isAfter(dataFim))
                .filter(l -> contaId == null || (l.getConta() != null && l.getConta().getId().equals(contaId)))
                .filter(l -> centroCustoId == null || (l.getCentroCusto() != null && l.getCentroCusto().getId().equals(centroCustoId)))
                .filter(l -> categoriaId == null || (l.getCategoria() != null && l.getCategoria().getId().equals(categoriaId)))
                .collect(Collectors.toList());
    }



    public Lancamento buscarPorId(Long id) {
        Long lancamentoId = Objects.requireNonNull(id, "ID do lançamento não pode ser nulo");
        Lancamento lancamento = lancamentoRepository.findById(lancamentoId)
                .orElseThrow(() -> new IllegalArgumentException("Lançamento não encontrado com o ID: " + lancamentoId));

        if (!lancamento.getUsuario().getId().equals(getUsuarioLogado().getId())) {
            throw new IllegalArgumentException("Acesso negado a este lançamento.");
        }
        return lancamento;
    }

    @Transactional
    public void deletar(Long id) {
        Lancamento lancamento = Objects.requireNonNull(buscarPorId(id));
        if (lancamento.isPago()) {
            throw new IllegalStateException("Não é permitido excluir um lançamento que já foi baixado/pago.");
        }
        lancamentoRepository.delete(lancamento);
    }
}
