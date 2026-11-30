package cl.aquacheck.api;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
public interface RegistroRepository extends JpaRepository<Registro, String> {
    List<Registro> findByTipo(String tipo);
    List<Registro> findByTipoAndFaenaId(String tipo, String faenaId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select r from Registro r where r.clave=:clave") Optional<Registro> bloquear(@Param("clave") String clave);
}
