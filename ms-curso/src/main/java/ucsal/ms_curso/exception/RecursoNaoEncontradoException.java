package ucsal.ms_curso.exception;

// Id inexistente: responde 404
public class RecursoNaoEncontradoException extends RuntimeException {
    public RecursoNaoEncontradoException(String message) {
        super(message);
    }
}
