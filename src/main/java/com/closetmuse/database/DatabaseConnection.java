package com.closetmuse.database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/** SQL Server connection and schema initialization for ClosetMuse. */
public final class DatabaseConnection {

    private static final String CONFIG_FILE = "database.properties";

    private DatabaseConnection() {
    }

    private static Properties loadProperties() throws SQLException {
        Properties properties = new Properties();
        Path configPath = Path.of(CONFIG_FILE).toAbsolutePath().normalize();

        if (Files.isRegularFile(configPath)) {
            try (InputStream input = Files.newInputStream(configPath)) {
                properties.load(input);
            } catch (IOException e) {
                throw new SQLException("Не може да бъде прочетен " + configPath, e);
            }
        }

        return properties;
    }

    public static Connection connect() throws SQLException {
        Properties properties = loadProperties();

        String url = value(properties, "db.url", "CLOSETMUSE_DB_URL",
                "jdbc:sqlserver://localhost:1433;databaseName=ClosetMuse;encrypt=true;trustServerCertificate=true;");
        String user = value(properties, "db.user", "CLOSETMUSE_DB_USER", "");
        String password = value(properties, "db.password", "CLOSETMUSE_DB_PASSWORD", "");

        if (user.isBlank() || password.isBlank()) {
            throw new SQLException(
                    "Липсват данни за вход в SQL Server. Създай database.properties " +
                    "от database.properties.example и попълни db.user и db.password."
            );
        }

        return DriverManager.getConnection(url, user, password);
    }

    private static String value(Properties properties, String propertyName,
                                String environmentName, String defaultValue) {
        String environmentValue = System.getenv(environmentName);
        if (environmentValue != null && !environmentValue.isBlank()) {
            return environmentValue;
        }
        return properties.getProperty(propertyName, defaultValue).trim();
    }

    /** Creates the application's tables if they do not already exist. */
    public static void initializeDatabase() {
        String[] statements = {
            """
            IF OBJECT_ID(N'dbo.users', N'U') IS NULL
            CREATE TABLE dbo.users (
                id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
                name NVARCHAR(150) NOT NULL,
                email NVARCHAR(254) NOT NULL UNIQUE,
                password NVARCHAR(255) NOT NULL
            )
            """,
            """
            IF OBJECT_ID(N'dbo.clothing_items', N'U') IS NULL
            CREATE TABLE dbo.clothing_items (
                id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
                name NVARCHAR(150) NOT NULL,
                category NVARCHAR(100) NULL,
                brand NVARCHAR(100) NULL,
                size NVARCHAR(30) NULL,
                color NVARCHAR(80) NULL,
                price DECIMAL(10,2) NULL,
                image_path NVARCHAR(1000) NULL,
                user_id INT NULL,
                is_favorite BIT NOT NULL CONSTRAINT DF_clothing_items_is_favorite DEFAULT (0),
                CONSTRAINT FK_clothing_items_users FOREIGN KEY (user_id) REFERENCES dbo.users(id)
            )
            """,
            """
            IF COL_LENGTH(N'dbo.clothing_items', N'is_favorite') IS NULL
                ALTER TABLE dbo.clothing_items ADD is_favorite BIT NOT NULL
                    CONSTRAINT DF_clothing_items_is_favorite_migration DEFAULT (0)
            """,
            """
            IF OBJECT_ID(N'dbo.wishlists', N'U') IS NULL
            CREATE TABLE dbo.wishlists (
                id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
                name NVARCHAR(150) NOT NULL,
                user_id INT NOT NULL,
                CONSTRAINT FK_wishlists_users FOREIGN KEY (user_id) REFERENCES dbo.users(id)
            )
            """,
            """
            IF OBJECT_ID(N'dbo.wishlist_items', N'U') IS NULL
            CREATE TABLE dbo.wishlist_items (
                id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
                wishlist_id INT NOT NULL,
                clothing_item_id INT NOT NULL,
                CONSTRAINT FK_wishlist_items_wishlists FOREIGN KEY (wishlist_id)
                    REFERENCES dbo.wishlists(id) ON DELETE CASCADE,
                CONSTRAINT FK_wishlist_items_clothing FOREIGN KEY (clothing_item_id)
                    REFERENCES dbo.clothing_items(id) ON DELETE CASCADE,
                CONSTRAINT UQ_wishlist_items_pair UNIQUE (wishlist_id, clothing_item_id)
            )
            """,
            """
            IF OBJECT_ID(N'dbo.outfits', N'U') IS NULL
            CREATE TABLE dbo.outfits (
                id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
                name NVARCHAR(150) NOT NULL,
                user_id INT NOT NULL,
                created_at DATETIME2 NOT NULL CONSTRAINT DF_outfits_created_at DEFAULT (SYSDATETIME()),
                CONSTRAINT FK_outfits_users FOREIGN KEY (user_id) REFERENCES dbo.users(id)
            )
            """,
            """
            IF OBJECT_ID(N'dbo.outfit_items', N'U') IS NULL
            CREATE TABLE dbo.outfit_items (
                id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
                outfit_id INT NOT NULL,
                clothing_item_id INT NOT NULL,
                CONSTRAINT FK_outfit_items_outfits FOREIGN KEY (outfit_id)
                    REFERENCES dbo.outfits(id) ON DELETE CASCADE,
                CONSTRAINT FK_outfit_items_clothing FOREIGN KEY (clothing_item_id)
                    REFERENCES dbo.clothing_items(id) ON DELETE CASCADE,
                CONSTRAINT UQ_outfit_items_pair UNIQUE (outfit_id, clothing_item_id)
            )
            """
        };

        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
            System.out.println("ClosetMuse SQL Server schema is ready.");
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Неуспешна връзка или инициализация на базата ClosetMuse. " +
                    "Провери SQL Server, database.properties и изпълни setup.sql в SSMS.", e
            );
        }
    }
}
