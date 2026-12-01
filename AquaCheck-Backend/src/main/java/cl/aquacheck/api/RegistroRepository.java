package cl.aquacheck.api;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
public interface RegistroRepository extends JpaRepository<Registro, String> {
    @Query("select r.contenido from Registro r where r.tipo=:tipo")
    List<String> contenidosPorTipo(@Param("tipo") String tipo);
    @Query("select r.contenido from Registro r where r.tipo=:tipo and r.faenaId=:faenaId")
    List<String> contenidosAsociados(@Param("tipo") String tipo, @Param("faenaId") String faenaId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select r from Registro r where r.clave=:clave") Optional<Registro> bloquear(@Param("clave") String clave);
}
