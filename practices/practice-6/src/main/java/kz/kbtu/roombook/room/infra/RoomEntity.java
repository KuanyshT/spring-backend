package kz.kbtu.roombook.room.infra;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "rooms")
public class RoomEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String building;
    private String number;
    private int capacity;

    protected RoomEntity() {
    }

    public RoomEntity(String building, String number, int capacity) {
        this.building = building;
        this.number = number;
        this.capacity = capacity;
    }

    public String label() {
        return building + "-" + number;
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
