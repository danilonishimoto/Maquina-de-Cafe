
package com.coffeemachine;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DatabaseConnectionTest {

    @Autowired
    private DataSource dataSource;

    
@Test
void checkFlywayHistory() throws Exception {

    try (Connection connection = dataSource.getConnection();
         Statement statement = connection.createStatement()) {

        ResultSet result = statement.executeQuery("""
            SELECT
                installed_rank,
                version,
                description,
                success
            FROM flyway_schema_history
            ORDER BY installed_rank
        """);

        while (result.next()) {
            System.out.println(
                "Version: " + result.getString("version")
                + " | Description: " + result.getString("description")
                + " | Success: " + result.getBoolean("success")
            );
        }
    }
}


@Test
void listDatabaseTables() throws Exception {

    try (Connection connection = dataSource.getConnection();
         Statement statement = connection.createStatement();
         ResultSet result = statement.executeQuery("""
             SELECT table_schema, table_name
             FROM information_schema.tables
             WHERE table_schema = 'public'
             ORDER BY table_name
         """)) {

        System.out.println("\n=== TABELAS NO NEON ===");

        while (result.next()) {
            System.out.println(
                result.getString("table_schema")
                + "."
                + result.getString("table_name")
            );
        }
    }
}


}
