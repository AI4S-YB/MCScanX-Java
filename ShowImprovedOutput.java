import org.mcscanx.classifier.DuplicateGeneClassifier;

public class ShowImprovedOutput {
    public static void main(String[] args) {
        try {
            System.out.println("=".repeat(80));
            System.out.println("Improved Output Format Demo - With Type Names");
            System.out.println("=".repeat(80));
            
            DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
            
            // Run classification with improved output
            classifier.classifyFromMCScanXResults(
                "program/MCScanX-master/data/at.gff",
                "program/MCScanX-master/data/at.blast",
                "program/MCScanX-master/data/at_java.collinearity", 
                "improved_output_demo.gene_type"
            );
            
            System.out.println("\n" + "=".repeat(80));
            System.out.println("Output Format Preview:");
            System.out.println("=".repeat(80));
            
            // Show first few lines of the output
            java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.FileReader("improved_output_demo.gene_type")
            );
            
            String line;
            int lineCount = 0;
            while ((line = reader.readLine()) != null && lineCount < 15) {
                if (lineCount == 0) {
                    System.out.println("Header: " + line);
                    System.out.println("-".repeat(50));
                } else {
                    String[] parts = line.split("\t");
                    System.out.printf("%-12s %s (%-10s) %s%n", 
                        parts[0], parts[1], parts[2], 
                        lineCount <= 10 ? "" : "...");
                }
                lineCount++;
            }
            reader.close();
            
            System.out.println("\n" + "=".repeat(80));
            System.out.println("Benefits of New Format:");
            System.out.println("- Column 1: Gene name");
            System.out.println("- Column 2: Numeric code (0-4) for compatibility");  
            System.out.println("- Column 3: Human-readable type name");
            System.out.println("- Easy to filter by type: grep 'tandem' output.gene_type");
            System.out.println("- Clear visualization in spreadsheet programs");
            System.out.println("=".repeat(80));
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}