package com.fixtrack.demo;

import com.fixtrack.util.ExpenseReport;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Supporting viva demo showing Java Object Serialization and Deserialization
 * of ExpenseReport, highlighting serialVersionUID and the transient keyword.
 */
public class SerializationDemo {

    public static void main(String[] args) throws IOException, ClassNotFoundException {
        ExpenseReport original = new ExpenseReport(
                "rep-demo-1",
                "demo@fixtrack.local",
                "Sample FixTrack Expense Report",
                new BigDecimal("45000.00"),
                new BigDecimal("5000.00"),
                Map.of("Electronics", new BigDecimal("5000.00")),
                1,
                LocalDateTime.now(),
                Thread.currentThread().getName()
        );

        Path tempFile = Files.createTempFile("fixtrack-report-", ".ser");
        try {
            try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(tempFile.toFile()))) {
                out.writeObject(original);
            }

            ExpenseReport restored;
            try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(tempFile.toFile()))) {
                restored = (ExpenseReport) in.readObject();
            }

            System.out.println("Original runtimeThreadName (transient): " + original.getRuntimeThreadName());
            System.out.println("Restored reportId: " + restored.getReportId()
                    + ", totalRepair=" + restored.getTotalRepair());
            System.out.println("Restored runtimeThreadName (transient becomes null): "
                    + restored.getRuntimeThreadName());
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }
}
