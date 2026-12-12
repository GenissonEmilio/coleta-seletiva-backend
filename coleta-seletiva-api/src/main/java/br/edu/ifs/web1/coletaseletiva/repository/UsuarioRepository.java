package br.edu.ifs.web1.coletaseletiva.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import br.edu.ifs.web1.coletaseletiva.model.UsuarioModel;

public interface UsuarioRepository extends JpaRepository<UsuarioModel, Long> {
    Optional<UsuarioModel> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByMoradorId(Long moradorId);
    boolean existsByOperadorId(Long operadorId);
}
