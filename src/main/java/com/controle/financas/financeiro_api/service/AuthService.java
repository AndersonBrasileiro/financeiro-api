package com.controle.financas.financeiro_api.service;

import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.controle.financas.financeiro_api.dto.AuthDTO;
import com.controle.financas.financeiro_api.dto.RegistroDTO;
import com.controle.financas.financeiro_api.model.Categoria;
import com.controle.financas.financeiro_api.model.Moeda;
import com.controle.financas.financeiro_api.model.Usuario;
import com.controle.financas.financeiro_api.repository.CategoriaRepository;
import com.controle.financas.financeiro_api.repository.MoedaRepository;
import com.controle.financas.financeiro_api.repository.UsuarioRepository;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final MoedaRepository moedaRepository;
    private final CategoriaRepository categoriaRepository;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, 
                       TokenService tokenService, MoedaRepository moedaRepository,
                       CategoriaRepository categoriaRepository) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.moedaRepository = moedaRepository;
        this.categoriaRepository = categoriaRepository;
    }

    /**
     * REGRA DE NEGÓCIO: Registra um novo usuário e popula moeda e categorias padrão de forma automática
     */
    @Transactional
    public Usuario registrar(RegistroDTO dados) {
        if (usuarioRepository.findByEmail(dados.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Este e-mail já está cadastrado no sistema.");
        }

        Usuario novoUsuario = new Usuario();
        novoUsuario.setNome(dados.getNome());
        novoUsuario.setEmail(dados.getEmail());

        String senhaCriptografada = passwordEncoder.encode(dados.getSenha());
        novoUsuario.setSenha(senhaCriptografada);

        // 1. Salva o usuário no banco de dados primeiro para gerar o ID legítimo
        Usuario usuarioSalvo = usuarioRepository.save(novoUsuario);

        // 2. Criação da moeda padrão isolada
        Moeda moedaPadrao = new Moeda();
        moedaPadrao.setNome("Real");
        moedaPadrao.setCodigoIso("BRL");
        moedaPadrao.setSimbolo("R$");
        moedaPadrao.setUsuario(usuarioSalvo);
        moedaRepository.save(moedaPadrao);

        // 3. Criação do plano de contas padrão conforme planilha
        criarCategoriasPadrao(usuarioSalvo);

        return usuarioSalvo;
    }

    /**
     * Popula a árvore inicial de categorias (Receitas e Despesas) para o novo usuário
     */
    private void criarCategoriasPadrao(Usuario usuario) {
        // ==========================================
        // RECEITAS
        // ==========================================
        criarGrupoCategoria(usuario, "Proventos", "RECEITA", List.of(
            "Bônus",
            "Comissão",
            "FGTS",
            "Horas Extras",
            "Salários",
            "Vale Refeição"
        ));

        criarGrupoCategoria(usuario, "Rendimentos de Investimentos", "RECEITA", List.of(
            "CDB",
            "Poupança",
            "Renda de Aluguel"
        ));

        // ==========================================
        // DESPESAS
        // ==========================================
        criarGrupoCategoria(usuario, "Alimentação", "DESPESA", List.of(
            "Ifood",
            "Restaurantes",
            "Supermercados"
        ));

        criarGrupoCategoria(usuario, "Animal Pet", "DESPESA", List.of(
            "Animal Pet"
        ));

        criarGrupoCategoria(usuario, "Bancos", "DESPESA", List.of(
            "Juros",
            "Tarifas",
            "Taxas de serviço"
        ));

        criarGrupoCategoria(usuario, "Despesas com Filhos", "DESPESA", List.of(
            "Escola",
            "Material Escolar",
            "Reforço"
        ));

        criarGrupoCategoria(usuario, "Educação", "DESPESA", List.of(
            "Cursos e Treinamento",
            "Livros",
            "Universidade"
        ));

        criarGrupoCategoria(usuario, "Empregados", "DESPESA", List.of(
            "Diarista"
        ));

        criarGrupoCategoria(usuario, "Estética", "DESPESA", List.of(
            "Academia",
            "Salão/Barbearia"
        ));

        criarGrupoCategoria(usuario, "Impostos", "DESPESA", List.of(
            "IPTU",
            "IPVA",
            "IRRF"
        ));

        criarGrupoCategoria(usuario, "Investimentos", "DESPESA", List.of(
            "Imóvel",
            "Rendimento negativo"
        ));

        criarGrupoCategoria(usuario, "Lazer", "DESPESA", List.of(
            "Brinquedos e jogos",
            "Cinema",
            "Eventos",
            "Férias",
            "Livros",
            "Viagem"
        ));

        criarGrupoCategoria(usuario, "Moradia", "DESPESA", List.of(
            "Água e esgoto",
            "Aluguel",
            "Condomínio",
            "Energia",
            "Gás",
            "Móveis",
            "Reformas",
            "Reparos",
            "Utensílios"
        ));

        criarGrupoCategoria(usuario, "Saúde", "DESPESA", List.of(
            "Dentista",
            "Farmácia",
            "Fisioterapia",
            "Médico",
            "Ótica",
            "Plano de Saúde"
        ));

        criarGrupoCategoria(usuario, "Seguros", "DESPESA", List.of(
            "Seguro Auto",
            "Seguro de Vida"
        ));

        criarGrupoCategoria(usuario, "Telecomunicações", "DESPESA", List.of(
            "Celular",
            "Internet",
            "TV"
        ));

        criarGrupoCategoria(usuario, "Transportes", "DESPESA", List.of(
            "Combustível",
            "Manutenção",
            "Passagens",
            "Uber/Táxi"
        ));

        criarGrupoCategoria(usuario, "Vestuário", "DESPESA", List.of(
            "Lavanderia",
            "Roupas e Acessórios"
        ));
    }

    private void criarGrupoCategoria(Usuario usuario, String nomePai, String tipo, List<String> nomesFilhas) {
        Categoria pai = new Categoria();
        pai.setNome(nomePai);
        pai.setTipo(tipo);
        pai.setCategoriaPai(null);
        pai.setUsuario(usuario);
        Categoria paiSalvo = categoriaRepository.save(pai);

        List<Categoria> filhas = nomesFilhas.stream().map(nomeFilha -> {
            Categoria filha = new Categoria();
            filha.setNome(nomeFilha);
            filha.setTipo(tipo);
            filha.setCategoriaPai(paiSalvo);
            filha.setUsuario(usuario);
            return filha;
        }).toList();

        categoriaRepository.saveAll(filhas);
    }

    /**
     * REGRA DE NEGÓCIO: Valida as credenciais e gera o Token JWT caso o login esteja correto
     */
    public String autenticar(AuthDTO dados) {
        Usuario usuario = usuarioRepository.findByEmail(dados.getEmail())
            .orElseThrow(() -> new IllegalArgumentException("E-mail ou senha inválidos."));

        if (!passwordEncoder.matches(dados.getSenha(), usuario.getSenha())) {
            throw new IllegalArgumentException("E-mail ou senha inválidos.");
        }

        return tokenService.gerarToken(usuario);
    }
}
