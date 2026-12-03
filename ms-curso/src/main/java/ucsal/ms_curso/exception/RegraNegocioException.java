package ucsal.ms_curso.exception;

// Regra de negocio violada: responde 409
public class RegraNegocioException extends RuntimeException {
    public RegraNegocioException(String message) {
        super(message);
    }
}
