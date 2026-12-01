package com.arq_software_project.docente;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// ms-docente: cadastro de docentes (RF005, RF006). Credenciais e login ficam no ms-seguranca.
@SpringBootApplication
public class DocenteApplication {

    public static void main(String[] args) {
        usarPastaTemporariaCompativelNoWindows();
        SpringApplication.run(DocenteApplication.class, args);
    }

    // Contorno para Windows: o Java cria sockets AF_UNIX na pasta temporária do usuário (Selector do Tomcat
    // e do HttpClient). Em alguns perfis (ex.: C:\Users\Usuário) isso falha com
    // "Unable to establish loopback connection" e o serviço não sobe. Usa a pasta temporária do Windows,
    // a menos que -Djdk.net.unixdomain.tmpdir já tenha sido informado. Não afeta Linux/Docker.
    static void usarPastaTemporariaCompativelNoWindows() {
        String propriedade = "jdk.net.unixdomain.tmpdir";
        String pastaWindows = System.getenv("SystemRoot");
        if (System.getProperty("os.name", "").startsWith("Windows")
                && System.getProperty(propriedade) == null && pastaWindows != null) {
            System.setProperty(propriedade, pastaWindows + "\\Temp");
        }
    }
}
