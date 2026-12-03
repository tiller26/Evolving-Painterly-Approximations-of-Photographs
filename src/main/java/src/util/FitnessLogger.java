package src.util;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * Appends fitness-per-generation rows to a CSV file so runs can
 * be turned into convergence plots for the report.
 */
public class FitnessLogger implements AutoCloseable {

    private final PrintWriter writer;

    public FitnessLogger(String filePath) {

        try {
            writer = new PrintWriter(new FileWriter(filePath, false));
            writer.println("mode,generation,fitness");
            writer.flush();

        } catch (IOException e) {
            throw new RuntimeException(
                    "Could not open fitness log: " + filePath, e);
        }
    }

    public synchronized void log(String mode, int generation, double fitness) {
        writer.println(mode + "," + generation + "," + fitness);
        writer.flush();
    }

    @Override
    public void close() {
        writer.close();
    }
}
