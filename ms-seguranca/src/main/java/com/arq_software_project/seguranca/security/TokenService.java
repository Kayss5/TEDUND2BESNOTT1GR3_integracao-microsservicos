package com.arq_software_project.seguranca.security;

import com.arq_software_project.seguranca.entity.Credencial;
import com.nimbusds.jose.jwk.RSAKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

// RNF004 / RF001: gera o token JWT devolvido no login.
// Contrato com os outros microsserviços: eles identificam o docente pelo claim "id",
// sem precisar consultar o banco de docentes.
@Service
public class TokenService {

    public static final String CLAIM_ID = "id";
    public static final String CLAIM_MATRICULA = "matricula";
    public static final String CLAIM_NOME = "nome";
    public static final String CLAIM_PERFIS = "perfis";

    private final JwtEncoder jwtEncoder;
    private final String idChave;
    private final String emissor;
    private final long expiracaoMinutos;

    public TokenService(JwtEncoder jwtEncoder,
                        RSAKey chaveRsa,
                        @Value("${app.jwt.emissor}") String emissor,
                        @Value("${app.jwt.expiracao-minutos}") long expiracaoMinutos) {
        this.jwtEncoder = jwtEncoder;
        this.idChave = chaveRsa.getKeyID();
        this.emissor = emissor;
        this.expiracaoMinutos = expiracaoMinutos;
    }

    public String gerar(Credencial credencial) {
        Instant agora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(emissor)
                .issuedAt(agora)
                .expiresAt(agora.plus(expiracaoMinutos, ChronoUnit.MINUTES))
                // O e-mail continua sendo o nome do usuário logado (Principal.getName()), como no monólito
                .subject(credencial.getEmail())
                .claim(CLAIM_ID, credencial.getDocenteId())
                .claim(CLAIM_MATRICULA, credencial.getMatricula())
                .claim(CLAIM_NOME, credencial.getNomeCompleto())
                // RN009: todos os perfis do docente viram ROLE_<PERFIL> na autorização
                .claim(CLAIM_PERFIS, credencial.getPerfis().stream().map(Enum::name).sorted().toList())
                .build();
        JwsHeader cabecalho = JwsHeader.with(SignatureAlgorithm.RS256).keyId(idChave).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
    }
}
