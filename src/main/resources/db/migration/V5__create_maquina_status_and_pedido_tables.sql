CREATE TABLE pedido (
    id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cardapio_id INTEGER NOT NULL,
    porcoes_acucar INTEGER NOT NULL,
    valor_cobrado NUMERIC(10, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    criado_em TIMESTAMP NOT NULL,
    previsao_termino TIMESTAMP,

    CONSTRAINT fk_pedido_cardapio
        FOREIGN KEY (cardapio_id)
        REFERENCES cardapio(id),

    CONSTRAINT check_pedido_status
        CHECK (status IN ('EM_PREPARO', 'CONCLUIDO', 'CANCELADO')),

    CONSTRAINT check_porcoes_acucar
        CHECK (porcoes_acucar BETWEEN 0 AND 3)
);

CREATE TABLE maquina_status (
    id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    estado VARCHAR(30) NOT NULL,
    credito_atual NUMERIC(10,2) NOT NULL DEFAULT 0,
    preparos_desde_ultima_limpeza INTEGER NOT NULL DEFAULT 0,
    pedido_atual_id INTEGER,

    CONSTRAINT fk_maquina_status_pedido
        FOREIGN KEY (pedido_atual_id)
        REFERENCES pedido(id),

    CONSTRAINT check_estado
        CHECK (estado IN (
            'PRONTA',
            'PREPARANDO',
            'AGUARDANDO_LIMPEZA',
            'MANUTENCAO'
        )),

    CONSTRAINT check_credito_atual
        CHECK (credito_atual >= 0),

    CONSTRAINT check_preparos
        CHECK (preparos_desde_ultima_limpeza >= 0)
);