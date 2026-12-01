package com.arq_software_project.docente.config;

import com.arq_software_project.docente.client.CredencialSincronizador;
import com.arq_software_project.docente.entity.Docente;
import com.arq_software_project.docente.entity.enums.Perfil;
import com.arq_software_project.docente.exception.ServicoIndisponivelException;
import com.arq_software_project.docente.repository.DocenteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;

// Cria o primeiro administrador para ser possível fazer o primeiro login:
// 1) o docente "ADMIN" aqui no ms-docente (se ainda não existir);
// 2) a credencial dele no ms-seguranca (se ainda não existir).
// O passo 2 roda em segundo plano e tenta de novo enquanto o ms-seguranca não estiver no ar.
@Slf4j
@Component
@RequiredArgsConstructor
public class AdministradorInicial implements ApplicationRunner {

    static final String MATRICULA_ADMIN = "ADMIN";

    private final DocenteRepository docenteRepository;
    private final CredencialSincronizador credencialSincronizador;
    private final TransactionTemplate transactionTemplate;

    @Value("${app.admin.habilitado:true}")
    private boolean habilitado;

    @Value("${app.admin.email}")
    private String email;

    @Value("${app.admin.senha:}")
    private String senha;

    // O CA pertence a outro microsserviço: o id do CA inicial vem da configuração
    @Value("${app.admin.centro-academico-id}")
    private Long centroAcademicoId;

    @Value("${app.admin.tentativas:20}")
    private int tentativas;

    @Value("${app.admin.intervalo-segundos:3}")
    private long intervaloSegundos;

    @Override
    public void run(ApplicationArguments args) {
        if (!habilitado) {
            return;
        }
        Docente admin = transactionTemplate.execute(status -> docenteRepository
                .findByMatriculaIgnoreCase(MATRICULA_ADMIN)
                .orElseGet(this::criarDocenteAdmin));

        if (senha == null || senha.isBlank()) {
            log.warn("ADMIN_SENHA não configurada: a credencial do administrador não será criada no ms-seguranca");
            return;
        }
        Thread.ofVirtual().name("administrador-inicial").start(() -> garantirCredencial(admin));
    }

    private Docente criarDocenteAdmin() {
        Docente admin = new Docente();
        admin.setMatricula(MATRICULA_ADMIN);
        admin.setNomeCompleto("Administrador do Sistema");
        admin.setEmail(email);
        admin.getPerfis().add(Perfil.ADMINISTRADOR);
        admin.setCentroAcademicoId(centroAcademicoId);
        Docente salvo = docenteRepository.save(admin);
        log.info("Docente administrador criado: id {}, {}", salvo.getId(), email);
        return salvo;
    }

    private void garantirCredencial(Docente admin) {
        for (int tentativa = 1; tentativa <= tentativas; tentativa++) {
            try {
                if (credencialSincronizador.existe(admin.getId())) {
                    log.info("Credencial do administrador já existe no ms-seguranca");
                } else {
                    credencialSincronizador.criar(admin, senha);
                    log.info("Credencial do administrador criada no ms-seguranca (login: {})", MATRICULA_ADMIN);
                }
                return;
            } catch (ServicoIndisponivelException e) {
                log.warn("ms-seguranca indisponível ao criar a credencial do administrador (tentativa {}/{})",
                        tentativa, tentativas);
                dormir();
            } catch (RuntimeException e) {
                log.error("Não foi possível criar a credencial do administrador: {}", e.getMessage());
                return;
            }
        }
        log.error("Credencial do administrador NÃO criada: ms-seguranca não respondeu. Reinicie o ms-docente.");
    }

    private void dormir() {
        try {
            Thread.sleep(Duration.ofSeconds(intervaloSegundos));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
