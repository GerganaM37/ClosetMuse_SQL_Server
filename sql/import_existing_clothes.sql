/*
  Imports the three clothing records found in the uploaded SQLite database.
  Run this only once, after sql/setup.sql. Image paths are relative to the
  ClosetMuse project folder and point to the included processed image files.
*/
USE ClosetMuse;
GO

IF NOT EXISTS (SELECT 1 FROM dbo.clothing_items WHERE id IN (6, 7, 8))
BEGIN
    SET IDENTITY_INSERT dbo.clothing_items ON;

    INSERT INTO dbo.clothing_items
        (id, name, category, brand, size, color, price, image_path, user_id, is_favorite)
    VALUES
        (6, N'Черен блейзър', N'Блейзъри', N'Zara', N'XS', N'Черен', 50.00,
         N'closetmuse-images/processed/f3293d79-6f39-4a4b-a46c-c4e495d20193.png', NULL, 0),
        (7, N'Сини дънки', N'Дънки', N'Bershka', N'34', N'Тъмносини', 60.00,
         N'closetmuse-images/processed/e3a83566-7084-4bd0-9c76-a6657fcae931.png', NULL, 0),
        (8, N'Клъч', N'Чанти', N'Marc Jacobs', NULL, N'Черен', 170.00,
         N'closetmuse-images/processed/8925cc22-5a87-4c39-b74a-4d96214e79f0.png', NULL, 0);

    SET IDENTITY_INSERT dbo.clothing_items OFF;
END;
GO

SELECT id, name, category, brand, size, color, price, image_path
FROM dbo.clothing_items
ORDER BY id;
GO
