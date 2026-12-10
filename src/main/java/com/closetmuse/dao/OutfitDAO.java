
package com.closetmuse.dao;

import com.closetmuse.database.DatabaseConnection;
import com.closetmuse.model.ClothingItem;
import com.closetmuse.model.Outfit;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OutfitDAO {

    private int getOrCreateDefaultUser(Connection connection)
            throws SQLException {

        String insertUser = """
            IF NOT EXISTS (SELECT 1 FROM dbo.users WHERE email = ?)
            BEGIN
                INSERT INTO dbo.users (name, email, password)
                VALUES (?, ?, ?)
            END
            """;

        try (PreparedStatement statement =
                     connection.prepareStatement(insertUser)) {

            statement.setString(1, "local@closetmuse.local");
            statement.setString(2, "ClosetMuse User");
            statement.setString(3, "local@closetmuse.local");
            statement.setString(4, "local");

            statement.executeUpdate();
        }

        String selectUser =
                "SELECT id FROM users WHERE email = ?";

        try (PreparedStatement statement =
                     connection.prepareStatement(selectUser)) {

            statement.setString(1, "local@closetmuse.local");

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getInt("id");
                }
            }
        }

        throw new SQLException("Не може да бъде намерен локалният потребител.");
    }

    public boolean saveOutfit(String name, List<ClothingItem> items) {

        if (name == null || name.isBlank() || items == null || items.isEmpty()) {
            return false;
        }

        String insertOutfit =
                "INSERT INTO outfits (name, user_id) VALUES (?, ?)";

        String insertItem = """
            INSERT INTO outfit_items (outfit_id, clothing_item_id)
            VALUES (?, ?)
            """;

        try (Connection connection = DatabaseConnection.connect()) {

            connection.setAutoCommit(false);

            try {
                int userId = getOrCreateDefaultUser(connection);
                int outfitId;

                try (PreparedStatement statement = connection.prepareStatement(
                        insertOutfit, Statement.RETURN_GENERATED_KEYS)) {

                    statement.setString(1, name.trim());
                    statement.setInt(2, userId);
                    statement.executeUpdate();

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Не е получен ID на тоалета.");
                        }

                        outfitId = keys.getInt(1);
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(insertItem)) {

                    for (ClothingItem item : items) {
                        statement.setInt(1, outfitId);
                        statement.setInt(2, item.getId());
                        statement.addBatch();
                    }

                    statement.executeBatch();
                }

                connection.commit();
                return true;

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.err.println("Грешка при запазване на тоалет:");
            e.printStackTrace();
            return false;
        }
    }

    public List<Outfit> getAllOutfits() {

        List<Outfit> outfits = new ArrayList<>();

        String sql = """
            SELECT id, name, user_id
            FROM outfits
            ORDER BY id DESC
            """;

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                outfits.add(new Outfit(
                        result.getInt("id"),
                        result.getString("name"),
                        result.getInt("user_id")
                ));
            }

        } catch (SQLException e) {
            System.err.println("Грешка при зареждане на тоалетите:");
            e.printStackTrace();
        }

        return outfits;
    }

    public List<ClothingItem> getItemsForOutfit(int outfitId) {

        List<ClothingItem> items = new ArrayList<>();

        String sql = """
            SELECT c.*
            FROM clothing_items c
            INNER JOIN outfit_items oi
                ON c.id = oi.clothing_item_id
            WHERE oi.outfit_id = ?
            ORDER BY oi.id ASC
            """;

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, outfitId);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {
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
                    items.add(item);
                }
            }

        } catch (SQLException e) {
            System.err.println("Грешка при зареждане на дрехите в тоалета:");
            e.printStackTrace();
        }

        return items;
    }

    public boolean deleteOutfit(int outfitId) {

        String sql = "DELETE FROM outfits WHERE id = ?";

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, outfitId);
            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Грешка при изтриване на тоалет:");
            e.printStackTrace();
            return false;
        }
    }
}
