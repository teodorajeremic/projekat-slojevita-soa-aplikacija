package rs.ac.fink.voznipark.exception;

import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

// jedno mesto za sve greske
// odgovor je ProblemDetail: { type, title, status, detail, instance } + polje errors kod validacije
// to je isti oblik koji vraca deoo A, pa ista Postman kolekcija prolazi nad oba dela
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail notFound(NotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Nije pronadjeno", e.getMessage());
    }

    @ExceptionHandler(ValidationException.class)
    public ProblemDetail validation(ValidationException e) {
        return problem(HttpStatus.BAD_REQUEST, "Neispravan zahtev", e.getMessage());
    }

    @ExceptionHandler(BusinessException.class)
    public ProblemDetail business(BusinessException e) {
        return problem(HttpStatus.CONFLICT, "Krsenje poslovnog pravila", e.getMessage());
    }

    // greske iz @Valid: Bean Validation anotacije na DTO-u (@NotBlank, @Size...) nisu ispunjene
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail beanValidation(MethodArgumentNotValidException e) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "Neispravan zahtev", "Neispravni podaci u zahtevu");
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fe : e.getBindingResult().getFieldErrors()) {
            errors.put(fe.getField(), fe.getDefaultMessage());
        }
        pd.setProperty("errors", errors);
        return pd;
    }

    // telo zahteva nije ispravan JSON, ili ima vrednost koja ne postoji u enum-u (npr. "AVION")
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail neispravanJson(HttpMessageNotReadableException e) {
        return problem(HttpStatus.BAD_REQUEST, "Neispravan zahtev", "Neispravan JSON: " + e.getMostSpecificCause().getMessage());
    }

    // optimisticko zakljucavanje: neko je u medjuvremenu promenio isti red (@Version se ne poklapa)
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail optimistickiKonflikt(ObjectOptimisticLockingFailureException e) {
        return problem(HttpStatus.CONFLICT, "Krsenje poslovnog pravila",
                "Vozilo je u medjuvremenu izmenio neko drugi, pokusajte ponovo");
    }

    // ostali konflikti pri istovremenom pristupu (npr. istekao lock timeout kod FOR UPDATE)
    @ExceptionHandler(ConcurrencyFailureException.class)
    public ProblemDetail konflikt(ConcurrencyFailureException e) {
        return problem(HttpStatus.CONFLICT, "Krsenje poslovnog pravila", "Resurs je zauzet, pokusajte ponovo");
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(title);
        return pd;   // type je "about:blank", a instance (putanju zahteva) Spring popuni sam
    }
}
