package com.closetmuse.model;

import java.util.ArrayList;
import java.util.List;

public class Wishlist {

    private int id;
    private int userId;
    private List<ClothingItem> items;

    public Wishlist(int id, int userId) {
        this.id = id;
        this.userId = userId;
        this.items = new ArrayList<>();
    }

    public void addItem(ClothingItem item) {
        items.add(item);
    }

    public void removeItem(ClothingItem item) {
        items.remove(item);
    }

    public List<ClothingItem> getItems() {
        return items;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }
}