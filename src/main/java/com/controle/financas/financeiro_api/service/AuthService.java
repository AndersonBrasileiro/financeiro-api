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
            "Ifood/Lanches",
            "Restaurantes",
            "Supermercados"
        ));

        criarGrupoCategoria(usuario, "Animal Pet", "DESPESA", List.of(
            "Animal Pet"
        ));

        criarGrupoCategoria(usuario, "Bancos", "DESPESA", List.of(
            "Juros",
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
            "Festas e Eventos",
            "Férias",            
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

        @Transactional
    public void solicitarRecuperacaoSenha(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Informe um e-mail válido.");
        }

        var usuarioOpt = usuarioRepository.findByEmail(email.trim().toLowerCase());
        if (usuarioOpt.isEmpty()) {
            return;
        }

        Usuario usuario = usuarioOpt.get();
        String token = java.util.UUID.randomUUID().toString();
        usuario.setResetToken(token);
        usuario.setResetTokenExpiracao(java.time.LocalDateTime.now().plusMinutes(30));
        usuarioRepository.save(usuario);

        String frontUrl = System.getenv("APP_FRONTEND_URL");
        if (frontUrl == null || frontUrl.isBlank()) {
            frontUrl = "https://saldus.app.br";
        }
        String linkRedefinicao = frontUrl.replaceAll("/+$", "") + "/index.html?token=" + token;

        enviarEmailResend(usuario.getEmail(), usuario.getNome(), linkRedefinicao);
    }

    @Transactional
    public void redefinirSenha(String token, String novaSenha) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token de recuperação inválido.");
        }
        if (novaSenha == null || novaSenha.length() < 6) {
            throw new IllegalStateException("A nova senha deve ter pelo menos 6 caracteres.");
        }

        Usuario usuario = usuarioRepository.findByResetToken(token.trim())
                .orElseThrow(() -> new IllegalArgumentException("Link de recuperação inválido ou já utilizado."));

        if (usuario.getResetTokenExpiracao() == null || usuario.getResetTokenExpiracao().isBefore(java.time.LocalDateTime.now())) {
            throw new IllegalArgumentException("Este link de recuperação expirou. Solicite um novo na tela de login.");
        }

        usuario.setSenha(passwordEncoder.encode(novaSenha));
        usuario.setResetToken(null);
        usuario.setResetTokenExpiracao(null);
        usuarioRepository.save(usuario);
    }

    private void enviarEmailResend(String destino, String nomeUsuario, String link) {
        String apiKey = System.getenv("RESEND_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("Serviço de envio de e-mail não configurado (RESEND_API_KEY ausente).");
        }

        String remetente = System.getenv("RESEND_FROM_EMAIL");
        if (remetente == null || remetente.isBlank()) {
            remetente = "Saldus <onboarding@resend.dev>";
        }

        try {
            String html = "<div style='font-family:sans-serif;max-width:480px;margin:auto;padding:20px;border:1px solid #eee;border-radius:8px;'>"
                    + "<h2 style='color:#0d6efd;margin-bottom:8px;'>Saldus — Recuperação de Senha</h2>"
                    + "<p>Olá, <strong>" + (nomeUsuario != null ? nomeUsuario : "") + "</strong>!</p>"
                    + "<p>Recebemos uma solicitação para redefinir a senha da sua conta no <strong>Saldus</strong>.</p>"
                    + "<p style='margin:24px 0;'><a href='" + link + "' style='background:#0d6efd;color:#fff;padding:12px 20px;text-decoration:none;border-radius:6px;font-weight:bold;'>Redefinir Minha Senha</a></p>"
                    + "<p style='font-size:12px;color:#666;'>Este link é válido por 30 minutos. Se você não solicitou essa alteração, ignore este e-mail.</p>"
                    + "</div>";

            var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            String jsonBody = mapper.writeValueAsString(java.util.Map.of(
                    "from", remetente,
                    "to", java.util.List.of(destino),
                    "subject", "Saldus — Redefinição de Senha",
                    "html", html
            ));

            var client = java.net.http.HttpClient.newHttpClient();
            var request = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create("https://api.resend.com/emails"))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            var response = client.send(request, java.net.http.HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("Falha ao disparar e-mail de recuperação (" + response.statusCode() + "): " + response.body());
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Erro ao comunicar com o provedor de e-mail: " + e.getMessage());
        }
    }

}
