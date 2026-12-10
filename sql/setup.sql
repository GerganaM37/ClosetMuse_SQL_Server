/* Run this script in SSMS while connected to the ClosetMuse database. */
USE ClosetMuse;
GO

IF OBJECT_ID(N'dbo.users', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.users (
        id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        name NVARCHAR(150) NOT NULL,
        email NVARCHAR(254) NOT NULL UNIQUE,
        password NVARCHAR(255) NOT NULL
    );
END;
GO

IF OBJECT_ID(N'dbo.clothing_items', N'U') IS NULL
BEGIN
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
    );
END;
GO

IF COL_LENGTH(N'dbo.clothing_items', N'is_favorite') IS NULL
BEGIN
    ALTER TABLE dbo.clothing_items ADD is_favorite BIT NOT NULL
        CONSTRAINT DF_clothing_items_is_favorite_migration DEFAULT (0);
END;
GO

IF OBJECT_ID(N'dbo.wishlists', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.wishlists (
        id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        name NVARCHAR(150) NOT NULL,
        user_id INT NOT NULL,
        CONSTRAINT FK_wishlists_users FOREIGN KEY (user_id) REFERENCES dbo.users(id)
    );
END;
GO

IF OBJECT_ID(N'dbo.wishlist_items', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.wishlist_items (
        id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        wishlist_id INT NOT NULL,
        clothing_item_id INT NOT NULL,
        CONSTRAINT FK_wishlist_items_wishlists FOREIGN KEY (wishlist_id)
            REFERENCES dbo.wishlists(id) ON DELETE CASCADE,
        CONSTRAINT FK_wishlist_items_clothing FOREIGN KEY (clothing_item_id)
            REFERENCES dbo.clothing_items(id) ON DELETE CASCADE,
        CONSTRAINT UQ_wishlist_items_pair UNIQUE (wishlist_id, clothing_item_id)
    );
END;
GO

IF OBJECT_ID(N'dbo.outfits', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.outfits (
        id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        name NVARCHAR(150) NOT NULL,
        user_id INT NOT NULL,
        created_at DATETIME2 NOT NULL CONSTRAINT DF_outfits_created_at DEFAULT (SYSDATETIME()),
        CONSTRAINT FK_outfits_users FOREIGN KEY (user_id) REFERENCES dbo.users(id)
    );
END;
GO

IF OBJECT_ID(N'dbo.outfit_items', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.outfit_items (
        id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        outfit_id INT NOT NULL,
        clothing_item_id INT NOT NULL,
        CONSTRAINT FK_outfit_items_outfits FOREIGN KEY (outfit_id)
            REFERENCES dbo.outfits(id) ON DELETE CASCADE,
        CONSTRAINT FK_outfit_items_clothing FOREIGN KEY (clothing_item_id)
            REFERENCES dbo.clothing_items(id) ON DELETE CASCADE,
        CONSTRAINT UQ_outfit_items_pair UNIQUE (outfit_id, clothing_item_id)
    );
END;
GO

SELECT name AS TableName
FROM sys.tables
WHERE schema_id = SCHEMA_ID(N'dbo')
ORDER BY name;
GO
