package cl.aquacheck.api;
import static cl.aquacheck.api.Model.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@Component
class AccesoFaena {
    private final long centro;
    AccesoFaena(@Value("${aquacheck.jefe.centro:2}") long centro){this.centro=centro;}
    boolean visible(Faena f){var a=SecurityContextHolder.getContext().getAuthentication();if(a==null)return false;return a.getAuthorities().stream().anyMatch(r->RevisionPolicy.visible(r.getAuthority().replace("ROLE_",""),a.getName(),centro,f));}
    void exigir(Faena f){if(!visible(f))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Faena fuera de tu ámbito");}
}
