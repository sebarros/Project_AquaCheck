package cl.aquacheck.api;
import jakarta.persistence.*;
@Entity
@Table(name = "registros")
public class Registro {
    @Id String clave;
    @Column(nullable = false) String tipo;
    @Column String faenaId;
    @Lob @Column(nullable = false) String contenido;
    @Lob byte[] foto;
    protected Registro() {}
    Registro(String clave, String tipo, String faenaId, String contenido, byte[] foto) {
        this.clave = clave;
        this.tipo = tipo;
        this.faenaId = faenaId;
        this.contenido = contenido;
        this.foto = foto;
    }
}
