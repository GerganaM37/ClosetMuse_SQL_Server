
package com.closetmuse.model;

public class ClothingItem {

    private int id;
    private String name;
    private String category;
    private String brand;
    private String size;
    private String color;
    private double price;
    private String imagePath;
    private boolean favorite;

    public ClothingItem() {
    }

    public ClothingItem(String name, String category,
                        String brand, String size,
                        String color, double price,
                        String imagePath) {
        this.name = name;
        this.category = category;
        this.brand = brand;
        this.size = size;
        this.color = color;
        this.price = price;
        this.imagePath = imagePath;
        this.favorite = false;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public boolean isFavorite() {
        return favorite;
    }

    public void setFavorite(boolean favorite) {
        this.favorite = favorite;
    }
}
