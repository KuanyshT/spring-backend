package kz.kbtu.roombook.room;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String building;
    private String number;
    private int capacity;

    protected Room() {
    }

    public Room(String building, String number, int capacity) {
        this.building = building;
        this.number = number;
        this.capacity = capacity;
    }

    public String label() {
        return building + "-" + number;
    }

    public boolean canHost(int attendees) {
        return attendees <= capacity;
    }

    public void update(String building, String number, int capacity) {
        this.building = building;
        this.number = number;
        this.capacity = capacity;
    }

    public Long getId() {
        return id;
    }

    public String getBuilding() {
        return building;
    }

    public String getNumber() {
        return number;
    }

    public int getCapacity() {
        return capacity;
    }
}
