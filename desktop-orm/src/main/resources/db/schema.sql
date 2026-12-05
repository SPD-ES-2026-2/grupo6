CREATE TABLE cliente (
    id TEXT NOT NULL PRIMARY KEY CHECK (
        length(id) = 36 AND length(CAST(id AS BLOB)) = 36 AND length(replace(id, '-', '')) = 32
        AND substr(id, 9, 1) = '-' AND substr(id, 14, 1) = '-'
        AND substr(id, 19, 1) = '-' AND substr(id, 24, 1) = '-'
        AND replace(id, '-', '') NOT GLOB '*[^0-9a-f]*'
    ),
    nome TEXT NOT NULL CHECK (length(trim(nome)) > 0),
    cpf TEXT NOT NULL UNIQUE CHECK (length(cpf) = 11 AND length(CAST(cpf AS BLOB)) = 11 AND cpf NOT GLOB '*[^0-9]*'),
    telefone TEXT NOT NULL CHECK (length(trim(telefone)) > 0),
    email TEXT NOT NULL CHECK (length(trim(email)) > 0)
) STRICT;

CREATE TABLE equipamento (
    id TEXT NOT NULL PRIMARY KEY CHECK (
        length(id) = 36 AND length(CAST(id AS BLOB)) = 36 AND length(replace(id, '-', '')) = 32
        AND substr(id, 9, 1) = '-' AND substr(id, 14, 1) = '-'
        AND substr(id, 19, 1) = '-' AND substr(id, 24, 1) = '-'
        AND replace(id, '-', '') NOT GLOB '*[^0-9a-f]*'
    ),
    tipo TEXT NOT NULL CHECK (length(trim(tipo)) > 0),
    marca TEXT NOT NULL CHECK (length(trim(marca)) > 0),
    modelo TEXT NOT NULL CHECK (length(trim(modelo)) > 0),
    numero_serie TEXT NOT NULL CHECK (length(trim(numero_serie)) > 0),
    cliente_id TEXT NOT NULL REFERENCES cliente(id) ON DELETE RESTRICT
) STRICT;

CREATE TABLE tecnico (
    id TEXT NOT NULL PRIMARY KEY CHECK (
        length(id) = 36 AND length(CAST(id AS BLOB)) = 36 AND length(replace(id, '-', '')) = 32
        AND substr(id, 9, 1) = '-' AND substr(id, 14, 1) = '-'
        AND substr(id, 19, 1) = '-' AND substr(id, 24, 1) = '-'
        AND replace(id, '-', '') NOT GLOB '*[^0-9a-f]*'
    ),
    nome TEXT NOT NULL CHECK (length(trim(nome)) > 0),
    especialidade TEXT NOT NULL CHECK (length(trim(especialidade)) > 0),
    telefone TEXT NOT NULL CHECK (length(trim(telefone)) > 0),
    email TEXT NOT NULL CHECK (length(trim(email)) > 0)
) STRICT;

CREATE TABLE servico (
    id TEXT NOT NULL PRIMARY KEY CHECK (
        length(id) = 36 AND length(CAST(id AS BLOB)) = 36 AND length(replace(id, '-', '')) = 32
        AND substr(id, 9, 1) = '-' AND substr(id, 14, 1) = '-'
        AND substr(id, 19, 1) = '-' AND substr(id, 24, 1) = '-'
        AND replace(id, '-', '') NOT GLOB '*[^0-9a-f]*'
    ),
    nome TEXT NOT NULL CHECK (length(trim(nome)) > 0),
    descricao TEXT NOT NULL CHECK (length(trim(descricao)) > 0),
    valor_base INTEGER NOT NULL CHECK (valor_base >= 0)
) STRICT;

CREATE TABLE ordem_servico (
    id TEXT NOT NULL PRIMARY KEY CHECK (
        length(id) = 36 AND length(CAST(id AS BLOB)) = 36 AND length(replace(id, '-', '')) = 32
        AND substr(id, 9, 1) = '-' AND substr(id, 14, 1) = '-'
        AND substr(id, 19, 1) = '-' AND substr(id, 24, 1) = '-'
        AND replace(id, '-', '') NOT GLOB '*[^0-9a-f]*'
    ),
    equipamento_id TEXT NOT NULL REFERENCES equipamento(id) ON DELETE RESTRICT,
    tecnico_id TEXT REFERENCES tecnico(id) ON DELETE RESTRICT,
    data_abertura INTEGER NOT NULL,
    data_conclusao INTEGER CHECK (data_conclusao IS NULL OR data_conclusao >= data_abertura),
    descricao_problema TEXT NOT NULL CHECK (length(trim(descricao_problema)) > 0),
    status TEXT NOT NULL CHECK (status IN (
        'ABERTA', 'EM_DIAGNOSTICO', 'AGUARDANDO_APROVACAO',
        'EM_MANUTENCAO', 'CONCLUIDA', 'ENTREGUE', 'CANCELADA'
    )),
    valor_total INTEGER NOT NULL CHECK (valor_total >= 0),
    CHECK ((status IN ('CONCLUIDA', 'ENTREGUE')) = (data_conclusao IS NOT NULL))
) STRICT;

CREATE TABLE diagnostico (
    id TEXT NOT NULL PRIMARY KEY CHECK (
        length(id) = 36 AND length(CAST(id AS BLOB)) = 36 AND length(replace(id, '-', '')) = 32
        AND substr(id, 9, 1) = '-' AND substr(id, 14, 1) = '-'
        AND substr(id, 19, 1) = '-' AND substr(id, 24, 1) = '-'
        AND replace(id, '-', '') NOT GLOB '*[^0-9a-f]*'
    ),
    ordem_servico_id TEXT NOT NULL UNIQUE REFERENCES ordem_servico(id) ON DELETE RESTRICT,
    descricao TEXT NOT NULL CHECK (length(trim(descricao)) > 0),
    data_diagnostico INTEGER NOT NULL
) STRICT;

CREATE TABLE item_ordem_servico (
    id TEXT NOT NULL PRIMARY KEY CHECK (
        length(id) = 36 AND length(CAST(id AS BLOB)) = 36 AND length(replace(id, '-', '')) = 32
        AND substr(id, 9, 1) = '-' AND substr(id, 14, 1) = '-'
        AND substr(id, 19, 1) = '-' AND substr(id, 24, 1) = '-'
        AND replace(id, '-', '') NOT GLOB '*[^0-9a-f]*'
    ),
    ordem_servico_id TEXT NOT NULL REFERENCES ordem_servico(id) ON DELETE RESTRICT,
    servico_id TEXT NOT NULL REFERENCES servico(id) ON DELETE RESTRICT,
    quantidade INTEGER NOT NULL CHECK (quantidade BETWEEN 1 AND 2147483647),
    valor_unitario INTEGER NOT NULL CHECK (valor_unitario >= 0)
) STRICT;

CREATE INDEX idx_equipamento_cliente ON equipamento (cliente_id);
CREATE INDEX idx_ordem_equipamento_abertura ON ordem_servico (equipamento_id, data_abertura DESC);
CREATE INDEX idx_ordem_tecnico_abertura ON ordem_servico (tecnico_id, data_abertura DESC);
CREATE INDEX idx_ordem_status_abertura ON ordem_servico (status, data_abertura DESC);
CREATE INDEX idx_item_ordem ON item_ordem_servico (ordem_servico_id);
CREATE INDEX idx_item_servico ON item_ordem_servico (servico_id);
