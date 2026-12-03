package ucsal.ms_instituicao.exception;

// Regra de negocio violada (ex.: sigla duplicada): responde 409
public class RegraNegocioException extends RuntimeException {
    public RegraNegocioException(String message) {
        super(message);
    }
}
