package ifce.sglif.backend.shared.interfaces;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.DomainException;
import ifce.sglif.backend.shared.domain.ForbiddenDomainException;
import ifce.sglif.backend.shared.domain.ImportacaoValidationException;
import ifce.sglif.backend.shared.domain.ResourceConflictException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import ifce.sglif.backend.shared.domain.UnauthorizedDomainException;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
public class ProblemDetailsGlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ProblemDetailsGlobalExceptionHandler.class);

    @ExceptionHandler(ImportacaoValidationException.class)
    public ProblemDetail handleImportacaoValidation(ImportacaoValidationException ex) {
        ProblemDetail problem = buildProblem(
                HttpStatus.UNPROCESSABLE_CONTENT,
                "Erro de validação na importação",
                ex.getMessage(),
                ex.getCode());
        problem.setProperty("totalLinhas", ex.getTotalLinhas());
        problem.setProperty("erros", ex.getErros());
        return problem;
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ProblemDetail handleBusinessRule(BusinessRuleException ex) {
        return buildProblem(HttpStatus.UNPROCESSABLE_CONTENT, "Regra de negócio violada", ex.getMessage(), ex.getCode());
    }

    @ExceptionHandler(ResourceConflictException.class)
    public ProblemDetail handleConflict(ResourceConflictException ex) {
        return buildProblem(HttpStatus.CONFLICT, "Conflito de recurso", ex.getMessage(), ex.getCode());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return buildProblem(HttpStatus.NOT_FOUND, "Recurso não encontrado", ex.getMessage(), ex.getCode());
    }

    @ExceptionHandler(UnauthorizedDomainException.class)
    public ProblemDetail handleUnauthorizedDomain(UnauthorizedDomainException ex) {
        return buildProblem(HttpStatus.UNAUTHORIZED, "Não autenticado", ex.getMessage(), ex.getCode());
    }

    @ExceptionHandler(ForbiddenDomainException.class)
    public ProblemDetail handleForbiddenDomain(ForbiddenDomainException ex) {
        return buildProblem(HttpStatus.FORBIDDEN, "Acesso negado", ex.getMessage(), ex.getCode());
    }

    @ExceptionHandler(DomainException.class)
    public ProblemDetail handleGenericDomain(DomainException ex) {
        return buildProblem(HttpStatus.UNPROCESSABLE_CONTENT, "Erro de domínio", ex.getMessage(), ex.getCode());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        List<Map<String, String>> violations = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> Map.of(
                        "field", err.getField(),
                        "message", err.getDefaultMessage() != null ? err.getDefaultMessage() : "Valor inválido"))
                .toList();

        ProblemDetail problem = buildProblem(
                HttpStatus.UNPROCESSABLE_CONTENT,
                "Dados de entrada inválidos",
                "Um ou mais campos possuem valores inválidos.",
                "VALIDATION_ERROR");
        problem.setProperty("violations", violations);
        return problem;
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex) {
        List<Map<String, String>> violations = ex.getConstraintViolations().stream()
                .map(v -> Map.of(
                        "field", v.getPropertyPath().toString(),
                        "message", v.getMessage()))
                .toList();
        ProblemDetail problem = buildProblem(
                HttpStatus.UNPROCESSABLE_CONTENT,
                "Dados de entrada inválidos",
                "Parâmetros da requisição inválidos.",
                "VALIDATION_ERROR");
        problem.setProperty("violations", violations);
        return problem;
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            MissingServletRequestPartException.class
    })
    public ProblemDetail handleBadRequest(Exception ex) {
        return buildProblem(
                HttpStatus.BAD_REQUEST,
                "Requisição malformada",
                "Não foi possível interpretar o conteúdo enviado na requisição.",
                "BAD_REQUEST");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        return buildProblem(
                HttpStatus.CONTENT_TOO_LARGE,
                "Arquivo excede o limite permitido",
                "O arquivo enviado excede o tamanho máximo suportado (5 MB).",
                "FILE_TOO_LARGE");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return buildProblem(
                HttpStatus.FORBIDDEN,
                "Acesso negado",
                "Você não possui permissão para executar esta operação.",
                "FORBIDDEN");
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(AuthenticationException ex) {
        return buildProblem(
                HttpStatus.UNAUTHORIZED,
                "Não autenticado",
                "Sessão ausente, inválida ou expirada.",
                "UNAUTHORIZED");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Erro inesperado não tratado no processamento HTTP", ex);
        return buildProblem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro interno do servidor",
                "Ocorreu uma falha inesperada ao processar sua solicitação.",
                "INTERNAL_ERROR");
    }

    public static ProblemDetail buildProblem(HttpStatus status, String title, String detail, String code) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setType(URI.create("https://sglif.ifce.edu.br/errors/" + code.toLowerCase().replace('_', '-')));
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("code", code);
        props.put("timestamp", Instant.now().toString());
        props.forEach(problem::setProperty);
        return problem;
    }
}
