package com.Nehal.BookMyShow.models;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
@Entity
public class Theatre extends BaseModel{
    private String name;
    private String address;
    public void setName(String name){this.name=name;}
    public void setAddress(String address){this.address=address;}
    public String getName(){return name;}
    public String getAddress(){return address;}
    @ManyToOne
    @JoinColumn(name = "region_id")
    private Regions region;
}
