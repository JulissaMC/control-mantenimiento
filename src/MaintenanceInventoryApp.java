import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

public class MaintenanceInventoryApp {
    private static final Scanner scanner = new Scanner(System.in);
    private static final Inventory inventory = new Inventory(Paths.get("data/equipment.csv"));

    public static void main(String[] args) throws Exception {
        inventory.bootstrap();
        while (true) {
            System.out.println("\n=== PC Maintenance Inventory ===");
            System.out.println("1. Registrar equipo");
            System.out.println("2. Listar equipos");
            System.out.println("3. Registrar mantenimiento");
            System.out.println("4. Equipos que requieren atención");
            System.out.println("0. Salir");
            System.out.print("Opción: ");
            switch (scanner.nextLine()) {
                case "1" -> addEquipment();
                case "2" -> inventory.listAll();
                case "3" -> maintenance();
                case "4" -> inventory.listNeedsMaintenance();
                case "0" -> { return; }
                default -> System.out.println("Opción inválida.");
            }
        }
    }

    private static void addEquipment() throws IOException {
        System.out.print("Código: ");
        String code = scanner.nextLine();
        System.out.print("Tipo: ");
        String type = scanner.nextLine();
        System.out.print("Marca/Modelo: ");
        String model = scanner.nextLine();
        System.out.print("Responsable: ");
        String owner = scanner.nextLine();
        inventory.add(new Equipment(code, type, model, owner, LocalDate.now(), "Operativo"));
    }

    private static void maintenance() throws IOException {
        System.out.print("Código del equipo: ");
        String code = scanner.nextLine();
        System.out.print("Nuevo estado: ");
        String status = scanner.nextLine();
        inventory.updateMaintenance(code, status);
    }
}

record Equipment(String code, String type, String model, String owner, LocalDate lastMaintenance, String status) {}

class Inventory {
    private final Path file;

    Inventory(Path file) { this.file = file; }

    void bootstrap() throws IOException {
        Files.createDirectories(file.getParent());
        if (!Files.exists(file)) {
            Files.writeString(file, "code,type,model,owner,lastMaintenance,status\nPC-001,Laptop,HP 15,Administración," + LocalDate.now().minusDays(100) + ",Requiere limpieza\nPR-001,Impresora,Epson L3250,Recepción," + LocalDate.now().minusDays(20) + ",Operativo\n");
        }
    }

    void add(Equipment equipment) throws IOException {
        Files.writeString(file, toCsv(equipment) + System.lineSeparator(), StandardOpenOption.APPEND);
        System.out.println("Equipo registrado.");
    }

    void listAll() throws IOException {
        Files.readAllLines(file).stream().skip(1).forEach(System.out::println);
    }

    void listNeedsMaintenance() throws IOException {
        LocalDate limit = LocalDate.now().minusDays(90);
        Files.readAllLines(file).stream().skip(1).map(this::fromCsv).filter(e -> e.lastMaintenance().isBefore(limit) || !e.status().equalsIgnoreCase("Operativo")).forEach(e -> System.out.println(e.code() + " - " + e.model() + " - " + e.status()));
    }

    void updateMaintenance(String code, String status) throws IOException {
        List<String> lines = Files.readAllLines(file);
        List<String> updated = new ArrayList<>();
        updated.add(lines.get(0));
        for (String line : lines.subList(1, lines.size())) {
            Equipment e = fromCsv(line);
            if (e.code().equalsIgnoreCase(code)) e = new Equipment(e.code(), e.type(), e.model(), e.owner(), LocalDate.now(), status);
            updated.add(toCsv(e));
        }
        Files.write(file, updated);
        System.out.println("Mantenimiento actualizado.");
    }

    private Equipment fromCsv(String line) {
        String[] p = line.split(",", -1);
        return new Equipment(p[0], p[1], p[2], p[3], LocalDate.parse(p[4]), p[5]);
    }

    private String toCsv(Equipment e) {
        return String.join(",", clean(e.code()), clean(e.type()), clean(e.model()), clean(e.owner()), e.lastMaintenance().toString(), clean(e.status()));
    }

    private String clean(String value) { return value.replace(",", " ").trim(); }
}
