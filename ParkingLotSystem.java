import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

// ================= Enums =================
enum VehicleType {
    CAR, BIKE, BUS, ELECTRIC_BIKE
}

enum SlotType {
    SMALL, MEDIUM, LARGE, ELECTRIC
}

// ================= Vehicle Hierarchy =================
abstract class Vehicle {
    private String licensePlate;
    private final VehicleType type;

    public Vehicle(String licensePlate, VehicleType type) {
        this.licensePlate = licensePlate;
        this.type = type;
    }

    public String getLicensePlate() { return licensePlate; }
    public VehicleType getType() { return type; }
}

class Car extends Vehicle {
    public Car(String licensePlate) { super(licensePlate, VehicleType.CAR); }
}

class Bike extends Vehicle {
    public Bike(String licensePlate) { super(licensePlate, VehicleType.BIKE); }
}

class Bus extends Vehicle {
    public Bus(String licensePlate) { super(licensePlate, VehicleType.BUS); }
}

class ElectricBike extends Vehicle {
    public ElectricBike(String licensePlate) { super(licensePlate, VehicleType.ELECTRIC_BIKE); }
}

// ================= Parking Slots =================
class ParkingSlot {
    private final int id;
    private final SlotType type;
    private boolean isAvailable;
    private Vehicle currentVehicle;
    private boolean hasChargingPoint;

    public ParkingSlot(int id, SlotType type, boolean hasChargingPoint) {
        this.id = id;
        this.type = type;
        this.isAvailable = true;
        this.hasChargingPoint = hasChargingPoint;
    }

    public int getId() { return id; }
    public SlotType getType() { return type; }
    public boolean isAvailable() { return isAvailable; }
    public boolean hasChargingPoint() { return hasChargingPoint; }
    public Vehicle getCurrentVehicle() { return currentVehicle; }

    public void assignVehicle(Vehicle vehicle) {
        this.currentVehicle = vehicle;
        this.isAvailable = false;
    }

    public void releaseVehicle() {
        this.currentVehicle = null;
        this.isAvailable = true;
    }
}

class ParkingFloor {
    private final int floorNumber;
    private List<ParkingSlot> slots;

    public ParkingFloor(int floorNumber) {
        this.floorNumber = floorNumber;
        this.slots = new ArrayList<>();
    }

    public int getFloorNumber() { return floorNumber; }
    public List<ParkingSlot> getSlots() { return slots; }
    public void addSlot(ParkingSlot slot) { slots.add(slot); }
}

class ParkingLot {
    private final String name;
    private final List<ParkingFloor> floors;

    public ParkingLot(String name) {
        this.name = name;
        this.floors = new ArrayList<>();
    }

    public void addFloor(ParkingFloor floor) { floors.add(floor); }
    public List<ParkingFloor> getFloors() { return floors; }
    public String getName() { return name; }
}

// ================= Ticket =================
class Ticket {
    private final String ticketId;
    private final Vehicle vehicle;
    private final ParkingSlot slot;
    private final LocalDateTime entryTime;

    public Ticket(String ticketId, Vehicle vehicle, ParkingSlot slot) {
        this.ticketId = ticketId;
        this.vehicle = vehicle;
        this.slot = slot;
        this.entryTime = LocalDateTime.now();
    }

    public String getTicketId() { return ticketId; }
    public Vehicle getVehicle() { return vehicle; }
    public ParkingSlot getSlot() { return slot; }
    public LocalDateTime getEntryTime() { return entryTime; }
}

// ================= Allocation Strategy =================
interface AllocationStrategy {
    ParkingSlot findSlot(Vehicle vehicle, ParkingLot lot);
}

class NearestSlotStrategy implements AllocationStrategy {
    @Override
    public ParkingSlot findSlot(Vehicle vehicle, ParkingLot lot) {
        for (ParkingFloor floor : lot.getFloors()) {
            for (ParkingSlot slot : floor.getSlots()) {
                if (slot.isAvailable() && isCompatible(vehicle, slot)) {
                    return slot;
                }
            }
        }
        return null;
    }

    private boolean isCompatible(Vehicle vehicle, ParkingSlot slot) {
        switch (vehicle.getType()) {
            case BIKE:
                return slot.getType() == SlotType.SMALL || slot.getType() == SlotType.MEDIUM;
            case CAR:
                return slot.getType() == SlotType.MEDIUM || slot.getType() == SlotType.LARGE;
            case BUS:
                return slot.getType() == SlotType.LARGE;
            case ELECTRIC_BIKE:
                return slot.getType() == SlotType.ELECTRIC && slot.hasChargingPoint();
            default:
                return false;
        }
    }
}

// ================= Pricing Strategy =================
interface PricingStrategy {
    double calculateFee(Ticket ticket, LocalDateTime exitTime);
}

class HourlyPricingStrategy implements PricingStrategy {
    private final double hourlyRate;
    private final double chargingFee;

    public HourlyPricingStrategy(double hourlyRate, double chargingFee) {
        this.hourlyRate = hourlyRate;
        this.chargingFee = chargingFee;
    }

    @Override
    public double calculateFee(Ticket ticket, LocalDateTime exitTime) {
        long hours = Duration.between(ticket.getEntryTime(), exitTime).toHours();
        hours = hours == 0 ? 1 : hours;
        double baseFee = hours * hourlyRate;
        if (ticket.getSlot().hasChargingPoint()) {
            baseFee += chargingFee;
        }
        return baseFee;
    }
}

// ================= Gates =================
class EntryGate {
    private final int gateId;

    public EntryGate(int gateId) {
        this.gateId = gateId;
    }

    public Ticket generateTicket(Vehicle vehicle, ParkingLot lot, AllocationStrategy strategy) {
        ParkingSlot slot = strategy.findSlot(vehicle, lot);
        if (slot == null) {
            System.out.println("No slot available for " + vehicle.getType());
            return null;
        }
        slot.assignVehicle(vehicle);
        String ticketId = UUID.randomUUID().toString();
        return new Ticket(ticketId, vehicle, slot);
    }
}

class ExitGate {
    private final int gateId;

    public ExitGate(int gateId) {
        this.gateId = gateId;
    }

    public double processExit(Ticket ticket, PricingStrategy strategy) {
        LocalDateTime exitTime = LocalDateTime.now();
        double fee = strategy.calculateFee(ticket, exitTime);
        ticket.getSlot().releaseVehicle();
        return fee;
    }
}

// ================= Main Demo =================
public class ParkingLotSystem {
    public static void main(String[] args) throws InterruptedException {
        ParkingLot lot = new ParkingLot("My Parking Lot");

        ParkingFloor floor1 = new ParkingFloor(1);
        floor1.addSlot(new ParkingSlot(1, SlotType.SMALL, false));
        floor1.addSlot(new ParkingSlot(2, SlotType.MEDIUM, false));
        floor1.addSlot(new ParkingSlot(3, SlotType.LARGE, false));
        floor1.addSlot(new ParkingSlot(4, SlotType.ELECTRIC, true));

        lot.addFloor(floor1);

        AllocationStrategy allocationStrategy = new NearestSlotStrategy();
        PricingStrategy pricingStrategy = new HourlyPricingStrategy(50, 20);

        EntryGate entryGate = new EntryGate(1);
        ExitGate exitGate = new ExitGate(1);

        Vehicle car = new Car("CAR-123");
        Ticket ticket = entryGate.generateTicket(car, lot, allocationStrategy);
        if (ticket != null) {
            System.out.println("Car parked at slot: " + ticket.getSlot().getId());
        }

        // Just simulate some wait (optional)
        Thread.sleep(2000);

        double fee = exitGate.processExit(ticket, pricingStrategy);
        System.out.println("Exit fee: " + fee);
    }
}
