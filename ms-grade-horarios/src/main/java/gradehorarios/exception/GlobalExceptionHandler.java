package gradehorarios.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail regraDeNegocio(ResponseStatusException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                exception.getStatusCode(), exception.getReason());
        problem.setTitle(exception.getStatusCode().value() == 404
                ? "Recurso não encontrado" : "Regra de negócio violada");
        return problem;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail horarioDuplicado(DataIntegrityViolationException exception) {
        Throwable causa = exception.getMostSpecificCause();
        if (!(causa instanceof SQLException sql)
                || !"23505".equals(sql.getSQLState())
                || !sql.getMessage().toLowerCase(Locale.ROOT).contains("uk_horario_ativo")) {
            throw exception;
        }
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "Já existe um horário ativo igual nesse dia e semestre");
        problem.setTitle("Regra de negócio violada");
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validacao(MethodArgumentNotValidException exception) {
        Map<String, String> erros = exception.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage,
                        (primeiro, segundo) -> primeiro));
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Dados inválidos");
        problem.setTitle("Erro de validação");
        problem.setProperty("erros", erros);
        return problem;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ProblemDetail parametroInvalido(MethodArgumentTypeMismatchException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Valor inválido para o parâmetro '" + exception.getName() + "'");
        problem.setTitle("Erro de validação");
        problem.setProperty("erros", Map.of(exception.getName(), "valor inválido"));
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail corpoInvalido(HttpMessageNotReadableException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Corpo da requisição inválido. Verifique o formato dos campos enviados.");
        problem.setTitle("Erro de validação");
        return problem;
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ProblemDetail parametroAusente(MissingServletRequestParameterException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Parâmetro obrigatório ausente: '" + exception.getParameterName() + "'");
        problem.setTitle("Erro de validação");
        problem.setProperty("erros", Map.of(exception.getParameterName(), "obrigatório"));
        return problem;
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ProblemDetail parametroForaDaRegra(HandlerMethodValidationException exception) {
        Map<String, String> erros = exception.getParameterValidationResults().stream()
                .collect(Collectors.toMap(
                        resultado -> resultado.getMethodParameter().getParameterName(),
                        resultado -> resultado.getResolvableErrors().getFirst().getDefaultMessage(),
                        (primeiro, segundo) -> primeiro));
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Dados inválidos");
        problem.setTitle("Erro de validação");
        problem.setProperty("erros", erros);
        return problem;
    }
}
