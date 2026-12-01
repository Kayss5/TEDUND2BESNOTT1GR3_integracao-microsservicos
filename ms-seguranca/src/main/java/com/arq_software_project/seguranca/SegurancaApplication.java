package com.arq_software_project.seguranca;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// ms-seguranca: login (matrícula + senha BCrypt) e emissão do JWT usado por todos os microsserviços
@SpringBootApplication
public class SegurancaApplication {

    public static void main(String[] args) {
        usarPastaTemporariaCompativelNoWindows();
        SpringApplication.run(SegurancaApplication.class, args);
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
