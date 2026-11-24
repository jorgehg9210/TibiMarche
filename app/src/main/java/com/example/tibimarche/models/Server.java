package com.example.tibimarche.models;

public class Server {

    private int id;
    private String name;
    private boolean isActive;
    private Server mergedInto = null;
    private ServerType type;


    public Server(String name, ServerType type) {

        // id will be autogen'ed in DB
        this.name = name;
        this.isActive = true;
        this.type = type;
    }

    public int getId() {
        return id;
    }




    public String getNameAndType() {
        return this.name + " (" + this.type + ")";
    }

    public ServerType getType() {
        return type;
    }

    public void mergeInto(Server server) {
        this.mergedInto = server;
        this.isActive = false;
    }

    public boolean isMerged() {
        return (this.mergedInto == null) ? false : true;
    }

    public Server getMergedInto() {
        return this.mergedInto;
    }

}






