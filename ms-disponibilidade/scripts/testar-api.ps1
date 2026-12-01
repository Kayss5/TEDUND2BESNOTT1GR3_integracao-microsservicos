param(
    [string]$BaseUrl = 'http://localhost:8086',
    [int]$IntervaloMs = 250
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http
$client = [System.Net.Http.HttpClient]::new()
$client.Timeout = [TimeSpan]::FromSeconds(15)
$resultados = [System.Collections.Generic.List[object]]::new()
$docenteId = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
$semestre = '2026.2'
$raiz = Split-Path $PSScriptRoot -Parent
$saida = Join-Path $raiz 'target\testes-api'
New-Item -ItemType Directory -Path $saida -Force | Out-Null
$Host.UI.RawUI.WindowTitle = 'ms-disponibilidade - testes da API'

function Testar {
    param(
        [string]$Nome,
        [string]$Metodo,
        [string]$Caminho,
        [int]$Esperado,
        $Corpo,
        [scriptblock]$Verificar,
        [switch]$MostrarResposta
    )

    $requisicao = [System.Net.Http.HttpRequestMessage]::new(
        [System.Net.Http.HttpMethod]::new($Metodo), "$BaseUrl$Caminho")
    $resposta = $null
    $status = 0
    $texto = ''
    $dados = $null
    $erro = $null
    try {
        if ($PSBoundParameters.ContainsKey('Corpo')) {
            $json = if ($Corpo -is [string]) { $Corpo } else { ConvertTo-Json -InputObject $Corpo -Depth 10 }
            $requisicao.Content = [System.Net.Http.StringContent]::new(
                $json, [System.Text.Encoding]::UTF8, 'application/json')
        }
        $resposta = $client.SendAsync($requisicao).GetAwaiter().GetResult()
        $status = [int]$resposta.StatusCode
        $texto = $resposta.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        if ($texto) { $dados = ConvertFrom-Json -InputObject $texto }
        if ($status -ne $Esperado) { throw "HTTP esperado: $Esperado; recebido: $status" }
        if ($Verificar -and -not (& $Verificar $dados)) { throw 'Conteudo da resposta diferente do esperado' }
    } catch {
        $erro = $_.Exception.Message
    } finally {
        if ($resposta) { $resposta.Dispose() }
        $requisicao.Dispose()
    }

    $ok = $null -eq $erro
    $resultado = [pscustomobject]@{
        teste = $Nome; metodo = $Metodo; caminho = $Caminho
        esperado = $Esperado; recebido = $status; aprovado = $ok
        erro = $erro; resposta = $dados
    }
    $resultados.Add($resultado)
    $marca = if ($ok) { 'OK' } else { 'FALHOU' }
    $cor = if ($ok) { 'Green' } else { 'Red' }
    Write-Host ('[{0}] {1:00} | HTTP {2} | {3}' -f $marca, $resultados.Count, $status, $Nome) -ForegroundColor $cor
    if ($MostrarResposta -or -not $ok) {
        Write-Host "$Metodo $Caminho" -ForegroundColor DarkGray
        Write-Host $texto
        if ($erro) { Write-Host $erro -ForegroundColor Red }
    }
    if ($IntervaloMs -gt 0) { Start-Sleep -Milliseconds $IntervaloMs }
    return $dados
}

function Nova-Disponibilidade {
    param([string]$Dia = 'SEGUNDA', [string]$Inicio = '08:00', [string]$Fim = '10:00')
    return @{
        dia = $Dia; horarioInicio = $Inicio; horarioFim = $Fim
        semestre = $semestre; docenteId = $docenteId
        docenteNome = 'Docente Teste API'; docenteMatricula = "TESTE-$docenteId"
        gradeAtiva = @(@{
            dia = $Dia; horarioInicio = '07:00'; horarioFim = '18:00'
            semestre = $semestre; status = 'ATIVO'
        })
    }
}

function Novo-Interesse {
    param([long]$Disciplina = 701, [int]$Prioridade = 3)
    return @{
        disciplinaId = $Disciplina; disciplinaSigla = "TESTE-$Disciplina"
        disciplinaDescricao = 'Disciplina de teste'; prioridade = $Prioridade
        semestre = $semestre; docenteId = $docenteId
    }
}

Write-Host "`nTESTES DA API - $BaseUrl" -ForegroundColor Cyan
Write-Host "Docente de teste: $docenteId | Semestre: $semestre`n"

$horarios = '/api/horarios-usuario'
$interesses = '/api/interesses-disciplinas'
$filtro = "semestre=$semestre&docenteId=$docenteId"

Write-Host 'DISPONIBILIDADES' -ForegroundColor Cyan
$principal = Testar 'Cadastrar disponibilidade' POST $horarios 201 -Corpo (Nova-Disponibilidade) -Verificar {
    param($r) $r.id -gt 0 -and $r.status -eq 'ATIVO' -and $r.docenteId -eq $docenteId -and $r.dataCadastramento
} -MostrarResposta
$id = $principal.id
if (-not $id) { throw 'Nao foi possivel cadastrar a disponibilidade inicial. Confira os logs da aplicacao.' }
$null = Testar 'Buscar disponibilidade por ID' GET "$horarios/$id" 200 -Verificar { param($r) $r.id -eq $id }
$null = Testar 'Rejeitar disponibilidade duplicada' POST $horarios 409 -Corpo (Nova-Disponibilidade) -MostrarResposta

foreach ($item in @(
    @('SEXTA', '11:00', '12:00'), @('SEGUNDA', '11:00', '12:00'),
    @('QUARTA', '15:00', '16:00'), @('TERCA', '09:00', '10:00'),
    @('QUINTA', '09:00', '10:00'), @('SABADO', '10:00', '11:00')
)) {
    $null = Testar "Cadastrar $($item[0]) $($item[1])" POST $horarios 201 -Corpo (Nova-Disponibilidade $item[0] $item[1] $item[2])
}
$null = Testar 'Listar todas as disponibilidades' GET $horarios 200 -Verificar { param($r) @($r | Where-Object id -eq $id).Count -eq 1 }
$null = Testar 'Filtrar por semestre e docente' GET "$horarios`?$filtro" 200 -Verificar { param($r) @($r).Count -eq 7 }
$null = Testar 'Ordenar por dia da semana e horario' GET "$horarios`?$filtro" 200 -Verificar {
    param($r) (@($r | ForEach-Object dia) -join ',') -eq 'SEGUNDA,SEGUNDA,TERCA,QUARTA,QUINTA,SEXTA,SABADO' -and $r[0].horarioInicio -lt $r[1].horarioInicio
}
$null = Testar 'Filtrar disponibilidades ativas' GET "$horarios`?$filtro&status=ATIVO" 200 -Verificar { param($r) @($r).Count -eq 7 }
$null = Testar 'Retornar lista vazia para outro semestre' GET "$horarios`?docenteId=$docenteId&semestre=2099.1" 200 -Verificar { param($r) -not $r }
$null = Testar 'Buscar ID inexistente' GET "$horarios/9223372036854775806" 404
$null = Testar 'Inativar ID inexistente' PATCH "$horarios/9223372036854775806/inativar" 404
$null = Testar 'Rejeitar status invalido no filtro' GET "$horarios`?status=INVALIDO" 400
$null = Testar 'Rejeitar ID com texto' GET "$horarios/abc" 400

foreach ($campo in @('dia', 'horarioInicio', 'horarioFim', 'semestre', 'docenteId', 'docenteNome', 'docenteMatricula', 'gradeAtiva')) {
    $corpo = Nova-Disponibilidade
    $corpo.Remove($campo)
    $null = Testar "Rejeitar disponibilidade sem $campo" POST $horarios 400 -Corpo $corpo
}
foreach ($campo in @('semestre', 'docenteNome', 'docenteMatricula')) {
    $corpo = Nova-Disponibilidade
    $corpo[$campo] = ' '
    $null = Testar "Rejeitar $campo em branco" POST $horarios 400 -Corpo $corpo
}
foreach ($intervalo in @(@('10:00', '08:00'), @('08:00', '08:00'), @('06:00', '08:00'), @('17:00', '19:00'))) {
    $null = Testar "Rejeitar intervalo $($intervalo[0])-$($intervalo[1])" POST $horarios 409 -Corpo (Nova-Disponibilidade 'SEGUNDA' $intervalo[0] $intervalo[1])
}
foreach ($campo in @('dia', 'semestre', 'status')) {
    $corpo = Nova-Disponibilidade
    $corpo.gradeAtiva[0][$campo] = switch ($campo) { 'dia' { 'TERCA' }; 'semestre' { '2099.1' }; 'status' { 'INATIVO' } }
    $null = Testar "Rejeitar grade com $campo diferente" POST $horarios 409 -Corpo $corpo
}
$corpo = Nova-Disponibilidade
$corpo.gradeAtiva = @()
$null = Testar 'Rejeitar grade vazia' POST $horarios 409 -Corpo $corpo
foreach ($campo in @('dia', 'horarioInicio', 'horarioFim', 'semestre', 'status')) {
    $corpo = Nova-Disponibilidade
    $corpo.gradeAtiva[0][$campo] = $null
    $null = Testar "Rejeitar item da grade sem $campo" POST $horarios 400 -Corpo $corpo
}
$corpo = Nova-Disponibilidade
$corpo.gradeAtiva = @($null)
$null = Testar 'Rejeitar item nulo na grade' POST $horarios 400 -Corpo $corpo
$corpo = Nova-Disponibilidade
$corpo.dia = 'INVALIDO'
$null = Testar 'Rejeitar dia inexistente' POST $horarios 400 -Corpo $corpo
$corpo = Nova-Disponibilidade
$corpo.horarioInicio = '25:00'
$null = Testar 'Rejeitar horario malformado' POST $horarios 400 -Corpo $corpo
$null = Testar 'Rejeitar JSON malformado' POST $horarios 400 -Corpo '{'
$null = Testar 'Rejeitar corpo vazio' POST $horarios 400 -Corpo ''
$null = Testar 'Inativar disponibilidade' PATCH "$horarios/$id/inativar" 200 -Verificar { param($r) $r.status -eq 'INATIVO' } -MostrarResposta
$null = Testar 'Conferir inativacao persistida' GET "$horarios/$id" 200 -Verificar { param($r) $r.status -eq 'INATIVO' }
$null = Testar 'Filtrar disponibilidades inativas' GET "$horarios`?$filtro&status=INATIVO" 200 -Verificar { param($r) @($r).Count -eq 1 -and $r[0].id -eq $id }
$null = Testar 'Excluir inativada da lista de ativas' GET "$horarios`?$filtro&status=ATIVO" 200 -Verificar { param($r) @($r).Count -eq 6 }
$null = Testar 'Permitir novo cadastro depois de inativar' POST $horarios 201 -Corpo (Nova-Disponibilidade)

Write-Host "`nINTERESSES EM DISCIPLINAS" -ForegroundColor Cyan
$null = Testar 'Cadastrar interesse com prioridade 3' POST $interesses 201 -Corpo (Novo-Interesse) -Verificar { param($r) $r.id -gt 0 -and $r.prioridade -eq 3 } -MostrarResposta
$null = Testar 'Rejeitar interesse duplicado' POST $interesses 409 -Corpo (Novo-Interesse)
$null = Testar 'Cadastrar prioridade minima' POST $interesses 201 -Corpo (Novo-Interesse 702 1)
$null = Testar 'Cadastrar prioridade maxima' POST $interesses 201 -Corpo (Novo-Interesse 703 5)
$null = Testar 'Listar todos os interesses' GET $interesses 200 -Verificar { param($r) @($r | Where-Object docenteId -eq $docenteId).Count -eq 3 }
$null = Testar 'Filtrar e ordenar interesses por prioridade' GET "$interesses`?$filtro" 200 -Verificar { param($r) (@($r | ForEach-Object prioridade) -join ',') -eq '1,3,5' }
$null = Testar 'Filtrar interesses apenas por docente' GET "$interesses`?docenteId=$docenteId" 200 -Verificar { param($r) @($r).Count -eq 3 }
$null = Testar 'Filtrar interesses apenas por semestre' GET "$interesses`?semestre=$semestre" 200 -Verificar { param($r) @($r | Where-Object docenteId -eq $docenteId).Count -eq 3 }
$null = Testar 'Listar interesses de outro semestre' GET "$interesses`?docenteId=$docenteId&semestre=2099.1" 200 -Verificar { param($r) -not $r }
foreach ($campo in @('disciplinaId', 'disciplinaSigla', 'disciplinaDescricao', 'prioridade', 'semestre', 'docenteId')) {
    $corpo = Novo-Interesse 704
    $corpo.Remove($campo)
    $null = Testar "Rejeitar interesse sem $campo" POST $interesses 400 -Corpo $corpo
}
foreach ($campo in @('disciplinaSigla', 'disciplinaDescricao', 'semestre')) {
    $corpo = Novo-Interesse 704
    $corpo[$campo] = ' '
    $null = Testar "Rejeitar interesse com $campo em branco" POST $interesses 400 -Corpo $corpo
}
foreach ($prioridade in @(0, 6)) {
    $null = Testar "Rejeitar prioridade $prioridade" POST $interesses 400 -Corpo (Novo-Interesse 704 $prioridade)
}
$corpo = Novo-Interesse
$corpo.semestre = '2099.1'
$null = Testar 'Permitir mesma disciplina em outro semestre' POST $interesses 201 -Corpo $corpo
$corpo = Novo-Interesse
$corpo.docenteId = $docenteId + 1
$null = Testar 'Permitir mesma disciplina para outro docente' POST $interesses 201 -Corpo $corpo
$null = Testar 'Rejeitar filtro de docente malformado' GET "$interesses`?docenteId=abc" 400

$client.Dispose()
$falhas = @($resultados | Where-Object { -not $_.aprovado })
$relatorio = [pscustomobject]@{
    executadoEm = [DateTimeOffset]::Now.ToString('o'); baseUrl = $BaseUrl
    docenteId = $docenteId; semestre = $semestre; total = $resultados.Count
    aprovados = $resultados.Count - $falhas.Count; falhas = $falhas.Count; testes = $resultados
}
$relatorio | ConvertTo-Json -Depth 14 | Set-Content -LiteralPath (Join-Path $saida 'ultimo-resultado.json') -Encoding UTF8
Write-Host "`nRESULTADO: $($relatorio.aprovados)/$($relatorio.total) aprovados; $($relatorio.falhas) falhas." -ForegroundColor $(if ($falhas.Count) { 'Red' } else { 'Green' })
Write-Host "Relatorio: $saida\ultimo-resultado.json"
Write-Host "Consultar: $BaseUrl$horarios`?$filtro"
if ($falhas.Count) { exit 1 }
