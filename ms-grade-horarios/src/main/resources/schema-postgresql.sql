CREATE UNIQUE INDEX IF NOT EXISTS uk_horario_ativo
    ON dia_horario_colaborador (semestre, dia, horario_inicio, horario_fim)
    WHERE status = 'ATIVO';
