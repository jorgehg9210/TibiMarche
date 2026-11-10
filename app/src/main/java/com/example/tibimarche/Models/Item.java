package com.example.tibimarche.Models;

public class Item {

    private int id;
    private String name;
    private String img;
    private double price;
    private Server server;
    private String description;
    private int level;
    private int goldPaid;
    private String deliverTo = null;
    private Status status;

    public Item(String name,
                String img,
                double price,
                Server server,
                String description,
                int level,
                int goldPaid,
                Status status) {
        this.name = name;
        this.img = img;
        this.price = price;
        this.server = server;
        this.description = description;
        this.level = level;
        this.goldPaid = goldPaid;
        this.deliverTo = null;       //no deliverTo on creation
        this.status = status;
    }

    //Constructor with API_Item (will this be used?)
    public Item (API_Item apiItem,
                 double price,
                 Server server,
                 int level,
                 int goldPaid,
                 Status status
                 ) {
        this.name = apiItem.getName();
        this.img = apiItem.getImg();
        this.price = price;
        this.server = server;
        this.description = apiItem.getDescription();
        this.level = level;
        this.goldPaid = goldPaid;
        this.deliverTo = null;       //no deliverTo on creation
        this.status = status;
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

    public String getImg() {
        return img;
    }

    public void setImg(String img) {
        this.img = img;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public Server getServer() {
        return server;
    }

    public void setServer(Server server) {
        this.server = server;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public int getGoldPaid() {
        return goldPaid;
    }

    public void setGoldPaid(int goldPaid) {
        this.goldPaid = goldPaid;
    }

    public String getDeliverTo() {
        return deliverTo;
    }

    public void setDeliverTo(String deliverTo) {
        this.deliverTo = deliverTo;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }


}
