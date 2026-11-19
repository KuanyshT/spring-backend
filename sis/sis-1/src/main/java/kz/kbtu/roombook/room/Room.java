package kz.kbtu.roombook.room;

public class Room {

    private Long id;
    private String building;
    private String number;
    private int capacity;

    public Room(Long id, String building, String number, int capacity) {
        this.id = id;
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

    public void setId(Long id) {
        this.id = id;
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
