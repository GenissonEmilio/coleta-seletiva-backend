package br.edu.ifs.web1.coletaseletiva.security;

import java.util.List;
import br.edu.ifs.web1.coletaseletiva.dto.common.ErroResponse;
import org.springframework.core.annotation.Order;
import org.springframework.core.Ordered;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SegurancaExceptionHandler {
    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<ErroResponse> credenciaisInvalidas() {
        return ResponseEntity.status(401).body(new ErroResponse("NAO_AUTENTICADO", "E-mail ou senha inválidos.", List.of()));
    }
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErroResponse> acessoNegado() {
        return ResponseEntity.status(403).body(new ErroResponse("ACESSO_NEGADO", "Operação não permitida para este perfil.", List.of()));
    }
}
