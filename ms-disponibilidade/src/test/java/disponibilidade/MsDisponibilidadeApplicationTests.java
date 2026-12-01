package disponibilidade;

import disponibilidade.controller.DisponibilidadeController;
import disponibilidade.controller.InteresseDisciplinaController;
import disponibilidade.repository.DiaHorarioUsuarioRepository;
import disponibilidade.repository.InteresseDisciplinaRepository;
import disponibilidade.service.DisponibilidadeService;
import disponibilidade.service.InteresseDisciplinaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("test")
class MsDisponibilidadeApplicationTests {

    @Autowired
    private ApplicationContext context;

    @Test
    void deveCarregarComponentesDoMicrosservico() {
        assertNotNull(context.getBean(DisponibilidadeController.class));
        assertNotNull(context.getBean(InteresseDisciplinaController.class));
        assertNotNull(context.getBean(DisponibilidadeService.class));
        assertNotNull(context.getBean(InteresseDisciplinaService.class));
        assertNotNull(context.getBean(DiaHorarioUsuarioRepository.class));
        assertNotNull(context.getBean(InteresseDisciplinaRepository.class));
    }
}
