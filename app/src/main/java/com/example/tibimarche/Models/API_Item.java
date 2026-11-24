package com.example.tibimarche.models;

///temp model that we can place items from the API into until they are ready to be used as an item. this may get deleted later, depending on how items are added.
public class API_Item {

    private String name;
    private String img;
    private String description;


    public API_Item(String name, String img, String description) {
        this.name = name;
        this.img = img;
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public String getImg() {
        return img;
    }

    public String getDescription() {
        return description;
    }

}
