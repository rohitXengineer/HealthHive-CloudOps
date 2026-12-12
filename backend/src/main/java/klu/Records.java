package klu;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
class Records {
    private final JdbcClient db;
    Records(JdbcClient db) { this.db = db; }
    record Patient(Long id, @NotBlank @Size(max=120) String name,
        @NotNull @Min(0) @Max(130) Integer age,
        @NotNull @Size(max=250) String condition, @NotNull @Size(max=2000) String notes,
        @PositiveOrZero Long revision) {}

    @GetMapping("/health")
    Map<String,String> health() {
        db.sql("SELECT 1").query(Integer.class).single();
        return Map.of("status","ok");
    }

    @GetMapping("/api/csrf")
    Map<String,String> csrf(CsrfToken csrf) { return Map.of("token",csrf.getToken()); }

    @GetMapping("/api/auth/me")
    Map<String,String> me(Principal account) {
        return Map.of("name",account.getName(),"email",account.getName(),"role","ADMIN");
    }

    @GetMapping("/api/patients")
    List<Patient> all() {
        return db.sql("SELECT id,name,age,diagnosis,notes,revision FROM patients ORDER BY id")
            .query((r,i) -> new Patient(r.getLong(1), r.getString(2), r.getInt(3),
                r.getString(4),r.getString(5),r.getLong(6))).list();
    }

    @PostMapping("/api/patients")
    @ResponseStatus(HttpStatus.CREATED)
    Patient create(@Valid @RequestBody Patient p) {
        var key = new org.springframework.jdbc.support.GeneratedKeyHolder();
        db.sql("INSERT INTO patients(name,age,diagnosis,notes) VALUES(?,?,?,?)")
            .params(p.name(),p.age(),p.condition(),p.notes()).update(key,"id");
        return new Patient(key.getKey().longValue(),p.name(),p.age(),p.condition(),p.notes(),0L);
    }

    @PutMapping("/api/patients/{id}")
    Patient replace(@PathVariable long id,@Valid @RequestBody Patient p) {
        if (p.revision()==null || db.sql("UPDATE patients SET name=?,age=?,diagnosis=?,notes=?,revision=revision+1 WHERE id=? AND revision=?")
            .params(p.name(),p.age(),p.condition(),p.notes(),id,p.revision()).update()!=1)
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        return new Patient(id,p.name(),p.age(),p.condition(),p.notes(),p.revision()+1);
    }

    @DeleteMapping("/api/patients/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id,@RequestParam long revision) {
        if (db.sql("DELETE FROM patients WHERE id=? AND revision=?").params(id,revision).update()!=1)
            throw new ResponseStatusException(HttpStatus.CONFLICT);
    }
}
