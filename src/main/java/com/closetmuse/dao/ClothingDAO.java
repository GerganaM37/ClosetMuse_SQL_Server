
package com.closetmuse.dao;

import com.closetmuse.database.DatabaseConnection;
import com.closetmuse.model.ClothingItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ClothingDAO {

    // Добавяне на нов артикул
    public boolean addItem(ClothingItem item) {

        String sql = """
            INSERT INTO clothing_items
            (name, category, brand, size, color, price, image_path, is_favorite)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, item.getName());
            statement.setString(2, item.getCategory());
            statement.setString(3, item.getBrand());
            statement.setString(4, item.getSize());
            statement.setString(5, item.getColor());
            statement.setDouble(6, item.getPrice());
            statement.setString(7, item.getImagePath());
            statement.setInt(8, item.isFavorite() ? 1 : 0);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Грешка при добавяне на артикул:");
            e.printStackTrace();
            return false;
        }
    }

    // Зареждане на всички артикули
    public List<ClothingItem> getAllItems() {

        List<ClothingItem> items = new ArrayList<>();

        String sql = "SELECT * FROM clothing_items ORDER BY id ASC";

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {

                ClothingItem item = createItemFromResult(result);
                items.add(item);
            }

        } catch (SQLException e) {
            System.err.println("Грешка при зареждане на артикулите:");
            e.printStackTrace();
        }

        return items;
    }

    // Зареждане само на любимите артикули
    public List<ClothingItem> getFavoriteItems() {

        List<ClothingItem> items = new ArrayList<>();

        String sql = """
            SELECT * FROM clothing_items
            WHERE is_favorite = 1
            ORDER BY id ASC
            """;

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                ClothingItem item = createItemFromResult(result);
                items.add(item);
            }

        } catch (SQLException e) {
            System.err.println("Грешка при зареждане на любимите артикули:");
            e.printStackTrace();
        }

        return items;
    }

    // Преобразуване на резултата от базата данни в ClothingItem
    private ClothingItem createItemFromResult(ResultSet result)
            throws SQLException {

        ClothingItem item = new ClothingItem(
            result.getString("name"),
            result.getString("category"),
            result.getString("brand"),
            result.getString("size"),
            result.getString("color"),
            result.getDouble("price"),
            result.getString("image_path")
        );

        item.setId(result.getInt("id"));
        item.setFavorite(result.getInt("is_favorite") == 1);

        return item;
    }

    // Редактиране на съществуващ артикул
    public boolean updateItem(ClothingItem item) {

        String sql = """
            UPDATE clothing_items
            SET name = ?,
                category = ?,
                brand = ?,
                size = ?,
                color = ?,
                price = ?,
                image_path = ?,
                is_favorite = ?
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, item.getName());
            statement.setString(2, item.getCategory());
            statement.setString(3, item.getBrand());
            statement.setString(4, item.getSize());
            statement.setString(5, item.getColor());
            statement.setDouble(6, item.getPrice());
            statement.setString(7, item.getImagePath());
            statement.setInt(8, item.isFavorite() ? 1 : 0);
            statement.setInt(9, item.getId());

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Грешка при редактиране на артикул:");
            e.printStackTrace();
            return false;
        }
    }

    // Отбелязване или премахване на артикул от любимите
    public boolean setFavorite(int id, boolean favorite) {

        String sql = """
            UPDATE clothing_items
            SET is_favorite = ?
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, favorite ? 1 : 0);
            statement.setInt(2, id);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Грешка при промяна на любим артикул:");
            e.printStackTrace();
            return false;
        }
    }

    // Превключване на статуса на любим артикул
    public boolean toggleFavorite(int id) {

        String sql = """
            UPDATE clothing_items
            SET is_favorite = CASE
                WHEN is_favorite = 1 THEN 0
                ELSE 1
            END
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Грешка при превключване на любим артикул:");
            e.printStackTrace();
            return false;
        }
    }

    // Изтриване на артикул
    public boolean deleteItem(int id) {

        String sql = "DELETE FROM clothing_items WHERE id = ?";

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Грешка при изтриване на артикул:");
            e.printStackTrace();
            return false;
        }
    }
}
