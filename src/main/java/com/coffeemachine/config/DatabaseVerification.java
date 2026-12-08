
package com.coffeemachine.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DatabaseVerification implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseVerification(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {

        System.out.println("\n========== CARDAPIO ==========");

        jdbcTemplate.query(
            "SELECT * FROM cardapio",
            (rs, rowNum) -> {
                System.out.printf(
                    "ID: %d | Bebida: %s | Água: %d | Café: %d | Leite: %d | Chocolate: %d | Preparo: %d | Preço: %.2f%n",
                    rs.getInt("id"),
                    rs.getString("bebida"),
                    rs.getInt("quantidade_agua"),
                    rs.getInt("quantidade_cafe"),
                    rs.getInt("quantidade_leite"),
                    rs.getInt("quantidade_chocolate"),
                    rs.getInt("tempo_preparo"),
                    rs.getDouble("preco")
                );
                return null;
            }
        );

        System.out.println("\n========== ESTOQUE ==========");

        jdbcTemplate.query(
            "SELECT * FROM estoque",
            (rs, rowNum) -> {
                System.out.printf(
                    "ID: %d | Item: %s | Atual: %d | Capacidade: %d | Limiar: %d%n",
                    rs.getInt("id"),
                    rs.getString("item"),
                    rs.getInt("quantidade_atual"),
                    rs.getInt("capacidade_maxima"),
                    rs.getInt("limiar")
                );
                return null;
            }
        );

        System.out.println("\n========== VERIFICACAO CONCLUIDA ==========\n");
    }
}
