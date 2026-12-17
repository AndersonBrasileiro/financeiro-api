package com.controle.financas.financeiro_api.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.controle.financas.financeiro_api.dto.AuthDTO;
import com.controle.financas.financeiro_api.dto.RegistroDTO;
import com.controle.financas.financeiro_api.model.Usuario;
import com.controle.financas.financeiro_api.service.AuthService;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*", allowedHeaders = "*") 
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * ENDPOINT PÚBLICO: Permite novos cadastros na plataforma.
     * Rota: POST http://localhost:8080/api/auth/registrar
     */
    @PostMapping("/registrar")
    public ResponseEntity<Usuario> registrar(@RequestBody RegistroDTO dados) {
        Usuario novoUsuario = authService.registrar(dados);
        return ResponseEntity.status(HttpStatus.CREATED).body(novoUsuario);
    }

    /**
     * ENDPOINT PÚBLICO: Realiza o login e devolve o Token JWT.
     * Rota: POST http://localhost:8080/api/auth/login
     */
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody AuthDTO dados) {
        String token = authService.autenticar(dados);
        // Retorna o token envelopado de forma amigável em um JSON
        return ResponseEntity.ok(Map.of("token", token));
    }

        @PostMapping("/esqueci-senha")
    public ResponseEntity<Map<String, String>> esqueciSenha(@RequestBody Map<String, String> body) {
        authService.solicitarRecuperacaoSenha(body.get("email"));
        return ResponseEntity.ok(Map.of(
                "mensagem", "Se o e-mail estiver cadastrado, você receberá um link para redefinir sua senha em instantes."
        ));
    }

    @PostMapping("/redefinir-senha")
    public ResponseEntity<Map<String, String>> redefinirSenha(@RequestBody Map<String, String> body) {
        authService.redefinirSenha(body.get("token"), body.get("novaSenha"));
        return ResponseEntity.ok(Map.of(
                "mensagem", "Senha redefinida com sucesso! Você já pode entrar com a nova senha."
        ));
    }

}

