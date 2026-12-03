package ucsal.ms_instituicao.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ucsal.ms_instituicao.model.entity.CentroAcademico;
import ucsal.ms_instituicao.model.entity.Ies;
import ucsal.ms_instituicao.model.repository.CentroAcademicoRepository;
import ucsal.ms_instituicao.model.repository.IesRepository;

/**
 * Cria na subida a IES UCSAL e o Centro Academico inicial (id 1),
 * como o AdministradorInicial do monolito. O admin do ms-docente usa
 * ADMIN_CENTRO_ACADEMICO_ID=1.
 */
@Component
public class DadosIniciais implements CommandLineRunner {

    private final IesRepository iesRepository;
    private final CentroAcademicoRepository centroRepository;

    public DadosIniciais(IesRepository iesRepository, CentroAcademicoRepository centroRepository) {
        this.iesRepository = iesRepository;
        this.centroRepository = centroRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (iesRepository.count() > 0) {
            return; // ja foi criado em uma subida anterior
        }

        Ies ucsal = new Ies();
        ucsal.setNome("Universidade Catolica do Salvador");
        ucsal.setSigla("UCSAL");
        iesRepository.save(ucsal);

        CentroAcademico ca = new CentroAcademico();
        ca.setNome("Centro Academico Inicial");
        ca.setCoordenador("Administrador");
        ca.setIes(ucsal);
        centroRepository.save(ca);
    }
}
