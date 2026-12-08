INSERT INTO cardapio (
    bebida,
    quantidade_agua,
    quantidade_cafe,
    quantidade_leite,
    quantidade_chocolate,
    tempo_preparo,
    preco
)
VALUES
    ('Café expresso',      40,  8,   0,  0,  5, 4.00),
    ('Café longo',        120,  8,   0,  0,  8, 4.50),
    ('Café com leite',     40,  8, 150,  0, 10, 6.00),
    ('Cappuccino',         40,  8, 100,  5, 12, 6.50),
    ('Chocolate quente',   50,  0, 120, 30, 12, 7.00);

INSERT INTO estoque (
    item,
    quantidade_atual,
    capacidade_maxima,
    limiar
)
VALUES
    ('Água',              2000, 2000, 400),
    ('Café em grãos',      500,  500, 100),
    ('Leite',             1000, 1000, 200),
    ('Chocolate em pó',    400,  400,  80),
    ('Açúcar',             300,  300,  60),
    ('Copos',               50,   50,  10);