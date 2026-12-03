<#
  Teste de ponta a ponta do sistema em microsserviços, sempre pelo API Gateway (como o front faria).

  Pré-requisito: tudo no ar (na raiz do repositório):  docker compose up -d --build
  Uso:            powershell -ExecutionPolicy Bypass -File scripts\testar-integracao.ps1
  Opções:         -Gateway http://localhost:8080 -Eureka http://localhost:8761 -SenhaAdmin admin12345

  Cada execução cria dados novos (sufixo com a hora), então pode ser repetido sem limpar os bancos.
  Termina com código 0 se tudo passou e 1 se algum passo falhou.
#>
param(
    [string]$Gateway = "http://localhost:8080",
    [string]$Eureka = "http://localhost:8761",
    [string]$SenhaAdmin = "admin12345",
    [int]$EsperaSegundos = 300
)

$ErrorActionPreference = "Stop"
$script:passou = 0
$script:falhou = 0
$script:falhas = New-Object System.Collections.Generic.List[string]

# ------------------------------------------------------------------ utilitários

function Invoke-Api {
    param([string]$Metodo, [string]$Caminho, $Corpo = $null, [string]$Token = $null)
    $cabecalhos = @{}
    if ($Token) { $cabecalhos["Authorization"] = "Bearer $Token" }
    $parametros = @{ Uri = "$Gateway$Caminho"; Method = $Metodo; Headers = $cabecalhos; UseBasicParsing = $true }
    if ($null -ne $Corpo) {
        $json = $Corpo | ConvertTo-Json -Depth 10 -Compress
        $parametros.Body = [System.Text.Encoding]::UTF8.GetBytes($json)
        $parametros.ContentType = "application/json; charset=utf-8"
    }
    try {
        $resposta = Invoke-WebRequest @parametros
        $status = [int]$resposta.StatusCode
        $texto = $resposta.Content
    } catch {
        $erro = $_.Exception.Response
        if ($null -eq $erro) {
            return [pscustomobject]@{ Status = 0; Dados = $null; Texto = $_.Exception.Message }
        }
        $status = [int]$erro.StatusCode
        $leitor = New-Object System.IO.StreamReader($erro.GetResponseStream())
        $texto = $leitor.ReadToEnd()
    }
    $dados = $null
    if ($texto) { try { $dados = $texto | ConvertFrom-Json } catch { } }
    return [pscustomobject]@{ Status = $status; Dados = $dados; Texto = $texto }
}

function Verificar {
    param([string]$Nome, $Resposta, [int[]]$Esperado, [scriptblock]$Condicao = { $true })
    $ok = $Esperado -contains $Resposta.Status
    if ($ok) {
        try { $ok = [bool](& $Condicao) } catch { $ok = $false }
    }
    if ($ok) {
        $script:passou++
        Write-Host ("  [OK]    {0}" -f $Nome) -ForegroundColor Green
    } else {
        $script:falhou++
        $detalhe = if ($Resposta.Texto) { $Resposta.Texto.Substring(0, [Math]::Min(300, $Resposta.Texto.Length)) } else { "" }
        $script:falhas.Add("$Nome (HTTP $($Resposta.Status))")
        Write-Host ("  [FALHA] {0}  -> HTTP {1} (esperado {2}) {3}" -f $Nome, $Resposta.Status, ($Esperado -join "/"), $detalhe) -ForegroundColor Red
    }
    return $ok
}

function Titulo([string]$Texto) { Write-Host ""; Write-Host "== $Texto" -ForegroundColor Cyan }

# ------------------------------------------------------------------ 0. esperar o sistema subir

Titulo "Aguardando os serviços no Eureka e o login do administrador (até $EsperaSegundos s)"
$esperados = @("API-GATEWAY", "MS-AUDITORIA", "MS-SEGURANCA", "MS-INSTITUICAO", "MS-CURSO",
               "MS-GRADE-HORARIOS", "MS-DISPONIBILIDADE", "MS-MAPA-FINAL", "MS-RELATORIOS", "MS-DOCENTE")
$limite = (Get-Date).AddSeconds($EsperaSegundos)
$tokenAdmin = $null
do {
    $registrados = @()
    try {
        $apps = Invoke-RestMethod -Uri "$Eureka/eureka/apps" -Headers @{ Accept = "application/json" } -UseBasicParsing
        $registrados = @($apps.applications.application | ForEach-Object { $_.name })
    } catch { }
    $faltando = @($esperados | Where-Object { $registrados -notcontains $_ })
    if ($faltando.Count -eq 0) {
        $login = Invoke-Api POST "/api/auth/login" @{ matricula = "ADMIN"; senha = $SenhaAdmin }
        if ($login.Status -eq 200) { $tokenAdmin = $login.Dados.token }
    }
    if (-not $tokenAdmin) {
        Write-Host ("  ainda faltando no Eureka: {0}" -f ($(if ($faltando.Count) { $faltando -join ", " } else { "(nenhum; esperando o login)" })))
        Start-Sleep -Seconds 10
    }
} while (-not $tokenAdmin -and (Get-Date) -lt $limite)

if (-not $tokenAdmin) {
    Write-Host "O sistema não ficou pronto a tempo. Confira 'docker compose ps' e 'docker compose logs <serviço>'." -ForegroundColor Red
    exit 1
}
Write-Host "  sistema pronto" -ForegroundColor Green

$sufixo = Get-Date -Format "HHmmss"
$semestre = "T$sufixo"

# ------------------------------------------------------------------ 1. estrutura acadêmica (administrador)

Titulo "Estrutura acadêmica (administrador)"
$r = Invoke-Api POST "/api/ies" @{ sigla = "T$sufixo"; nome = "IES de Teste $sufixo"; emailCentral = "ies$sufixo@teste.br";
                                    telefoneCentral = "71999990000"; nomeReitor = "Reitor Teste"; proReitorias = "Graduação: Fulano" } $tokenAdmin
Verificar "cadastrar IES" $r 201 { $r.Dados.nomeReitor -eq "Reitor Teste" -and $r.Dados.status -eq "ATIVO" } | Out-Null
$iesId = $r.Dados.id
$r = Invoke-Api POST "/api/ies" @{ sigla = "t$sufixo"; nome = "Outra"; emailCentral = "x$sufixo@teste.br"; telefoneCentral = "1"; nomeReitor = "X" } $tokenAdmin
Verificar "IES com sigla repetida -> 409" $r 409 | Out-Null

$r = Invoke-Api POST "/api/centros-academicos" @{ nome = "Centro Teste $sufixo"; emailCentral = "ca$sufixo@teste.br";
                                                   telefoneCentral = "71988880000"; coordenador = "Coord Teste"; iesId = $iesId } $tokenAdmin
Verificar "cadastrar Centro Acadêmico" $r 201 { $r.Dados.iesId -eq $iesId } | Out-Null
$caId = $r.Dados.id
$caNome = $r.Dados.nome

$r = Invoke-Api POST "/api/cursos" @{ sigla = "C$sufixo"; descricao = "Curso Teste $sufixo"; turnos = @("NOTURNO", "MATUTINO");
                                      coordenador = "Coord Curso"; centroAcademicoId = $caId } $tokenAdmin
Verificar "cadastrar curso (gateway valida o CA e envia o nome)" $r 201 { $r.Dados.centroAcademicoNome -eq $caNome } | Out-Null
$cursoId = $r.Dados.id
$r = Invoke-Api POST "/api/cursos" @{ sigla = "X"; descricao = "X"; turnos = @("NOTURNO"); coordenador = "X"; centroAcademicoId = 999999 } $tokenAdmin
Verificar "curso com Centro Acadêmico inexistente -> 404" $r 404 | Out-Null

$r = Invoke-Api POST "/api/disciplinas" @{ sigla = "D$sufixo"; descricao = "Disciplina Teste $sufixo"; cargaHoraria = 60; cursoId = $cursoId } $tokenAdmin
Verificar "cadastrar disciplina" $r 201 { $r.Dados.cursoSigla -eq "C$sufixo" } | Out-Null
$disciplinaId = $r.Dados.id

$senhaDocente = "Senha@$sufixo"
$r = Invoke-Api POST "/api/docentes" @{ matricula = "M$sufixo"; nomeCompleto = "Docente Teste $sufixo"; email = "d$sufixo@teste.br";
                                        telefone = "71977770000"; senha = $senhaDocente; perfis = @("COLABORADOR", "USUARIO");
                                        centroAcademicoId = $caId } $tokenAdmin
Verificar "cadastrar docente (gateway valida o CA e envia o nome)" $r 201 { $r.Dados.centroAcademicoNome -eq $caNome } | Out-Null
$docenteNome = $r.Dados.nomeCompleto

# ------------------------------------------------------------------ 2. login do docente

Titulo "Login do docente (perfis COLABORADOR e USUARIO)"
$r = Invoke-Api POST "/api/auth/login" @{ matricula = "M$sufixo"; senha = $senhaDocente }
Verificar "login do docente" $r 200 { $r.Dados.token } | Out-Null
$tokenDocente = $r.Dados.token

# ------------------------------------------------------------------ 3. grade, disponibilidade e interesses

Titulo "Grade do colaborador, disponibilidade e interesses"
$r = Invoke-Api POST "/api/horarios-colaborador" @{ dia = "SEGUNDA"; horarioInicio = "19:00"; horarioFim = "21:30"; semestre = $semestre } $tokenDocente
Verificar "cadastrar horário na grade (quem cadastrou = usuário do token)" $r 200, 201 { $r.Dados.cadastradoPorNome -eq $docenteNome } | Out-Null

$r = Invoke-Api POST "/api/horarios-usuario" @{ dia = "SEGUNDA"; horarioInicio = "19:00"; horarioFim = "21:30"; semestre = $semestre } $tokenDocente
Verificar "lançar disponibilidade dentro da grade" $r 200, 201 { $r.Dados.docenteNome -eq $docenteNome } | Out-Null
$disponibilidadeId = $r.Dados.id
$r = Invoke-Api POST "/api/horarios-usuario" @{ dia = "TERCA"; horarioInicio = "19:00"; horarioFim = "21:30"; semestre = $semestre } $tokenDocente
Verificar "disponibilidade fora da grade é recusada" $r 400, 409, 422 | Out-Null

$r = Invoke-Api GET "/api/horarios-usuario/minhas?semestre=$semestre" $null $tokenDocente
Verificar "listar minhas disponibilidades" $r 200 { @($r.Dados | Where-Object { $_.id -eq $disponibilidadeId }).Count -eq 1 } | Out-Null

$r = Invoke-Api POST "/api/interesses-disciplinas" @{ disciplinaId = $disciplinaId; prioridade = 1; semestre = $semestre } $tokenDocente
Verificar "registrar interesse (gateway envia sigla e descrição)" $r 200, 201 { $r.Dados.disciplinaSigla -eq "D$sufixo" } | Out-Null
$r = Invoke-Api GET "/api/interesses-disciplinas/meus?semestre=$semestre" $null $tokenDocente
Verificar "listar meus interesses" $r 200 { @($r.Dados | Where-Object { $_.disciplinaId -eq $disciplinaId }).Count -eq 1 } | Out-Null

# ------------------------------------------------------------------ 4. mapa final

Titulo "Mapa Final (colaborador)"
$r = Invoke-Api POST "/api/mapa-final" @{ diaHorarioUsuarioId = $disponibilidadeId; disciplinaId = $disciplinaId } $tokenDocente
Verificar "cadastrar no Mapa Final (regra 8.1.1 validada no gateway)" $r 201 { $r.Dados.docenteNome -eq $docenteNome -and $r.Dados.disciplinaSigla -eq "D$sufixo" } | Out-Null
$r = Invoke-Api POST "/api/mapa-final" @{ diaHorarioUsuarioId = $disponibilidadeId; disciplinaId = $disciplinaId } $tokenDocente
Verificar "mesmo horário de novo -> 409" $r 409 | Out-Null
$r = Invoke-Api GET "/api/mapa-final?semestre=$semestre" $null $tokenDocente
Verificar "listar Mapa Final do semestre" $r 200 { @($r.Dados).Count -eq 1 } | Out-Null

# ------------------------------------------------------------------ 5. relatórios

Titulo "Relatórios (gateway busca os dados e o ms-relatorios monta)"
$r = Invoke-Api GET "/api/relatorios/administrador/estrutura" $null $tokenAdmin
Verificar "estrutura IES > Centro > Curso" $r 200 {
    $ies = @($r.Dados.instituicoes | Where-Object { $_.id -eq $iesId })
    @($ies[0].centrosAcademicos[0].cursos | Where-Object { $_.sigla -eq "C$sufixo" }).Count -eq 1 } | Out-Null
$r = Invoke-Api GET "/api/relatorios/administrador/docentes" $null $tokenAdmin
Verificar "docentes com o Centro Acadêmico" $r 200 { @($r.Dados.docentes | Where-Object { $_.matricula -eq "M$sufixo" -and $_.centroAcademico -eq $caNome }).Count -eq 1 } | Out-Null
$r = Invoke-Api GET "/api/relatorios/colaborador/dias-horarios?semestre=$semestre" $null $tokenDocente
Verificar "dias e horários da grade" $r 200 { $r.Dados.dias[0].horarios[0].cadastradoPor -eq $docenteNome } | Out-Null
$r = Invoke-Api GET "/api/relatorios/colaborador/mapa-disponibilidade?semestre=$semestre" $null $tokenDocente
Verificar "mapa de disponibilidade" $r 200 { $r.Dados.docentes[0].disciplinasInteresse[0].sigla -eq "D$sufixo" } | Out-Null
$r = Invoke-Api GET "/api/relatorios/usuario?semestre=$semestre" $null $tokenDocente
Verificar "relatório do próprio docente" $r 200 { $r.Dados.disciplinasInteresse[0].sigla -eq "D$sufixo" -and @($r.Dados.dias).Count -eq 1 } | Out-Null
$r = Invoke-Api GET "/api/relatorios/emitidos" $null $tokenAdmin
Verificar "histórico de relatórios emitidos" $r 200 { @($r.Dados).Count -ge 5 } | Out-Null

# ------------------------------------------------------------------ 6. permissões e auditoria

Titulo "Permissões e auditoria"
$r = Invoke-Api POST "/api/ies" @{ sigla = "Z"; nome = "Z" } $tokenDocente
Verificar "docente sem perfil ADMINISTRADOR não cadastra IES -> 403" $r 403 | Out-Null
$r = Invoke-Api GET "/api/cursos"
Verificar "sem token -> 401" $r 401 | Out-Null
Start-Sleep -Seconds 2   # a auditoria é gravada depois da resposta
$r = Invoke-Api GET "/api/auditoria?pagina=0&tamanho=50" $null $tokenAdmin
Verificar "auditoria registrou as operações" $r 200 { @($r.Dados.conteudo).Count -gt 0 } | Out-Null

# ------------------------------------------------------------------ resumo

Write-Host ""
if ($script:falhou -eq 0) {
    Write-Host ("RESULTADO: {0} passos OK, nenhuma falha." -f $script:passou) -ForegroundColor Green
    exit 0
}
Write-Host ("RESULTADO: {0} OK, {1} com falha:" -f $script:passou, $script:falhou) -ForegroundColor Red
$script:falhas | ForEach-Object { Write-Host "  - $_" -ForegroundColor Red }
exit 1
