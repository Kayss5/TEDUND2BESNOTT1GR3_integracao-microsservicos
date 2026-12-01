ALTER TABLE dia_horario_colaborador ADD COLUMN horario_ativo BOOLEAN
    GENERATED ALWAYS AS (CASE WHEN status = 'ATIVO' THEN TRUE ELSE NULL END);
CREATE UNIQUE INDEX uk_horario_ativo
    ON dia_horario_colaborador (semestre, dia, horario_inicio, horario_fim, horario_ativo);
