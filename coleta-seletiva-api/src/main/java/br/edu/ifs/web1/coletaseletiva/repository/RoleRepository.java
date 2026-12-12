package br.edu.ifs.web1.coletaseletiva.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import br.edu.ifs.web1.coletaseletiva.model.RoleModel;
import br.edu.ifs.web1.coletaseletiva.services.contexto.TipoAtor;

public interface RoleRepository extends JpaRepository<RoleModel, Long> {
    Optional<RoleModel> findByNome(TipoAtor nome);
}
