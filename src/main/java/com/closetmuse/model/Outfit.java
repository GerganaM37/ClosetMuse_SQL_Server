package com.closetmuse.model;

import java.util.ArrayList;
import java.util.List;

public class Outfit {

    private int id;
    private String name;
    private int userId;
    private List<ClothingItem> items;

    public Outfit(int id, String name, int userId) {
        this.id = id;
        this.name = name;
        this.userId = userId;
        this.items = new ArrayList<>();
    }

    public void addClothingItem(ClothingItem item) {
        items.add(item);
    }

    public void removeClothingItem(ClothingItem item) {
        items.remove(item);
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getUserId() {
        return userId;
    }

    public List<ClothingItem> getItems() {
        return items;
    }
}