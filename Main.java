import java.io.*;
import java.util.*;

// --- CUSTOM EXCEPTIONS ---
class RoomFullException extends Exception {
    public RoomFullException(String message) { super(message); }
}

class DuplicateStudentException extends Exception {
    public DuplicateStudentException(String message) { super(message); }
}

// --- STUDENT CLASS ---
class Student implements Serializable {
    private static final long serialVersionUID = 1L;
    private String id;
    private String name;
    public Student(String id, String name) {
        this.id = id;
        this.name = name;
    }
    public String getId() { return id; }
    public String getName() { return name; }
    @Override
    public String toString() {
        return String.format("ID: %-10s | Name: %-15s", id, name);
    }
}

// --- ROOM CLASS ---
class Room implements Serializable {
    private static final long serialVersionUID = 1L;
    private int roomNumber;
    private int maxCapacity;
    private List<Student> residents = new ArrayList<>();
    public Room(int roomNumber, int maxCapacity) {
        this.roomNumber = roomNumber;
        this.maxCapacity = maxCapacity;
    }
    public boolean isFull() {
        return residents.size() >= maxCapacity;
    }
    public int getRoomNumber() { return roomNumber; }
    public int getAvailableSlots() {
        return maxCapacity - residents.size();
    }
    public int getMaxCapacity() { return maxCapacity; }
    public void setMaxCapacity(int capacity) {
        this.maxCapacity = capacity;
    }
    public List<Student> getResidents() { return residents; }
    public void addStudent(Student s) {
        residents.add(s);
    }
    public boolean removeStudentById(String studentId) {
        return residents.removeIf(s -> s.getId().equalsIgnoreCase(studentId));
    }
}

// --- HOSTEL MANAGER ---
class HostelManager {
    private Map<Integer, Map<Integer, Room>> floors = new HashMap<>();
    private final String FILE_NAME = "hostel_data.txt";
    private final String ADMIN_PASSWORD = "admin123";

    public HostelManager() {
        initializeBuilding();
        loadData(); // safe now
    }

    // 🔥 Floor-wise capacity
    private int getCapacityByFloor(int f) {
        if (f == 0 || f == 1) return 4;
        else if (f == 2) return 3;
        else if (f == 3) return 2;
        else return 1;
    }

    private void initializeBuilding() {
        floors.clear();

        for (int f = 0; f <= 4; f++) {
            Map<Integer, Room> roomMap = new HashMap<>();
            int capacity = getCapacityByFloor(f);

            for (int r = 1; r <= 8; r++) {
                int fullRoomNo = (f * 100) + r;
                roomMap.put(fullRoomNo, new Room(fullRoomNo, capacity));
            }

            floors.put(f, roomMap);
        }
    }

    public void allocate(int floorNo, int roomNo, Student student) throws Exception {
        if (!floors.containsKey(floorNo)) throw new Exception("Invalid Floor! Choose 0-4.");
        if (roomNo < 1 || roomNo > 8) throw new Exception("Invalid Room! Choose 1-8.");
        int targetRoomNo = (floorNo * 100) + roomNo;
        // Duplicate check
        for (Map<Integer, Room> f : floors.values()) {
            for (Room r : f.values()) {
                for (Student s : r.getResidents()) {
                    if (s.getId().equalsIgnoreCase(student.getId())) {
                        throw new DuplicateStudentException(
                                "Student already exists in Room " + r.getRoomNumber());
                    }
                }
            }
        }
        Room room = floors.get(floorNo).get(targetRoomNo);
        if (room.isFull()) {
            throw new RoomFullException("Room " + targetRoomNo + " is full!");
        }
        room.addStudent(student);
        System.out.println("Allocated to Room " + targetRoomNo);
    }

    public void deallocate(String studentId) throws Exception {
        for (Map<Integer, Room> floor : floors.values()) {
            for (Room room : floor.values()) {
                if (room.removeStudentById(studentId)) {
                    System.out.println("Removed from Room " + room.getRoomNumber());
                    return;
                }
            }
        }
        throw new Exception("Student not found!");
    }

    public void resetSystem(String password) throws Exception {
        if (!password.equals(ADMIN_PASSWORD))
            throw new Exception("Incorrect Password!");

        File file = new File(FILE_NAME);
        if (file.exists()) file.delete();

        initializeBuilding();
        System.out.println("System Reset!");
    }

    // 🔥 FIXED DISPLAY
    public void displayStatus() {
        System.out.println("\n" + "=".repeat(60));
        System.out.printf("%-10s | %-10s | %-12s | %-10s\n",
                "FLOOR", "ROOM #", "OCCUPANCY", "STATUS");
        System.out.println("-".repeat(60));

        int totalStudentsAll = 0;   // 🔥 overall
        int totalRooms = 0;
        int occupiedRoomsAll = 0;
        int totalCapacityAll = 0;

        for (int f = 0; f <= 4; f++) {

            int totalStudents = 0;
            int occupiedRooms = 0;

            for (Room room : floors.get(f).values()) {

                int current = room.getResidents().size();
                int max = room.getMaxCapacity();

                // Floor stats
                totalStudents += current;
                if (current > 0) occupiedRooms++;

                // Overall stats
                totalStudentsAll += current;
                totalCapacityAll += max;
                totalRooms++;
                if (current > 0) occupiedRoomsAll++;

                System.out.printf("Floor %-4d | Room %-5d | %d/%d        | %s\n",
                        f, room.getRoomNumber(),
                        current, max,
                        room.isFull() ? "FULL" : "OPEN");

                for (Student s : room.getResidents()) {
                    System.out.println("   └─ " + s);
                }
            }

            // Floor Summary
            System.out.println("\n   👉 Floor " + f + " Summary:");
            System.out.println("      Total Students  : " + totalStudents);
            System.out.println("      Occupied Rooms  : " + occupiedRooms);

            System.out.println("-".repeat(60));
        }

        // 🔥 OVERALL HOSTEL SUMMARY
        int vacantRooms = totalRooms - occupiedRoomsAll;
        double occupancyPercent = (totalCapacityAll == 0) ? 0 :
                (totalStudentsAll * 100.0 / totalCapacityAll);

        System.out.println("\n🏨 HOSTEL SUMMARY:");
        System.out.println("Total Students       : " + totalStudentsAll);
        System.out.println("Total Rooms          : " + totalRooms);
        System.out.println("Occupied Rooms       : " + occupiedRoomsAll);
        System.out.println("Vacant Rooms         : " + vacantRooms);
        System.out.printf("Overall Occupancy    : %.2f%%\n", occupancyPercent);

        System.out.println("=".repeat(60));
    }
    public void saveData() {
        try (ObjectOutputStream oos =
                     new ObjectOutputStream(new FileOutputStream(FILE_NAME))) {
            oos.writeObject(floors);
            System.out.println(">> Data saved.");
        } catch (IOException e) {
            System.out.println("Save error.");
        }
    }

    // 🔥 CRITICAL FIX: Repair old data automatically
    @SuppressWarnings("unchecked")
    private void loadData() {
        File file = new File(FILE_NAME);
        if (!file.exists()) return;

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            floors = (Map<Integer, Map<Integer, Room>>) ois.readObject();

            // 🔥 FIX: Reassign correct capacities
            for (int f = 0; f <= 4; f++) {
                int correctCapacity = getCapacityByFloor(f);

                for (Room room : floors.get(f).values()) {
                    room.setMaxCapacity(correctCapacity);

                    // 🔥 ALSO FIX: trim extra students if overflow
                    while (room.getResidents().size() > correctCapacity) {
                        room.getResidents().remove(room.getResidents().size() - 1);
                    }
                }
            }

        } catch (Exception e) {
            System.out.println("Corrupted data! Starting fresh.");
            initializeBuilding();
        }
    }
}

// --- MAIN ---
class HostelManagementSystem {
    public static void main(String[] args) {
        HostelManager manager = new HostelManager();
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.println("\n-^-^- HOSTEL MANAGEMENT SYSTEM -^-^-");
            System.out.println("1. Allocate Student");
            System.out.println("2. Remove Student");
            System.out.println("3. View Report");
            System.out.println("4. Reset System(Admin)");
            System.out.println("5. Save & Exit");
            System.out.print("Choice: ");

            try {
                int ch = Integer.parseInt(sc.nextLine());

                switch (ch) {
                    case 1:
                        System.out.print("Floor(0-4): ");
                        int f = Integer.parseInt(sc.nextLine());

                        System.out.print("Room(1-8): ");
                        int r = Integer.parseInt(sc.nextLine());

                        System.out.print("Student Name: ");
                        String name = sc.nextLine();

                        System.out.print("Student ID: ");
                        String id = sc.nextLine();

                        manager.allocate(f, r, new Student(id, name));
                        break;

                    case 2:
                        System.out.print("Student ID: ");
                        manager.deallocate(sc.nextLine());
                        break;

                    case 3:
                        manager.displayStatus();
                        break;

                    case 4:
                        System.out.print("Password: ");
                        manager.resetSystem(sc.nextLine());
                        break;

                    case 5:
                        manager.saveData();
                        System.out.println("Bye!");
                        return;

                    default:
                        System.out.println("Invalid choice.");
                }

            } catch (Exception e) {
                System.out.println("!! " + e.getMessage());
            }
        }
    }
}