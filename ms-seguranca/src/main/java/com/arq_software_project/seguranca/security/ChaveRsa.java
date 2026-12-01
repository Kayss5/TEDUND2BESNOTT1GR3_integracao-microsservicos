package com.arq_software_project.seguranca.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.ParseException;
import java.util.UUID;

// Par de chaves RSA que assina os tokens (RS256).
// Com arquivo configurado, a chave é lida dele (ou gerada e gravada na primeira vez): os tokens continuam
// válidos depois de reiniciar o serviço. Sem arquivo (testes), a chave vive só na memória.
@Slf4j
final class ChaveRsa {

    private static final int TAMANHO_BITS = 2048;

    private ChaveRsa() {
    }

    static RSAKey carregarOuGerar(String arquivo) {
        if (arquivo == null || arquivo.isBlank()) {
            return gerar();
        }
        Path caminho = Path.of(arquivo);
        try {
            if (Files.exists(caminho)) {
                RSAKey chave = RSAKey.parse(Files.readString(caminho, StandardCharsets.UTF_8));
                if (!chave.isPrivate()) {
                    throw new IllegalStateException("O arquivo " + caminho + " não contém a chave privada");
                }
                log.info("Chave RSA do JWT carregada de {}", caminho.toAbsolutePath());
                return chave;
            }
            RSAKey chave = gerar();
            if (caminho.getParent() != null) {
                Files.createDirectories(caminho.getParent());
            }
            Files.writeString(caminho, chave.toJSONString(), StandardCharsets.UTF_8);
            log.info("Nova chave RSA do JWT gerada em {}", caminho.toAbsolutePath());
            return chave;
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível ler/gravar a chave RSA em " + caminho, e);
        } catch (ParseException e) {
            throw new IllegalStateException("Arquivo de chave RSA inválido: " + caminho, e);
        }
    }

    private static RSAKey gerar() {
        try {
            return new RSAKeyGenerator(TAMANHO_BITS)
                    .keyID(UUID.randomUUID().toString())
                    .keyUse(KeyUse.SIGNATURE)
                    .algorithm(JWSAlgorithm.RS256)
                    .generate();
        } catch (JOSEException e) {
            throw new IllegalStateException("Não foi possível gerar a chave RSA", e);
        }
    }
}
