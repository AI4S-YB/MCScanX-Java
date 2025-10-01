import org.mcscanx.classifier.DuplicateGeneClassifier;

public class DirectClassificationExample {
    public static void main(String[] args) {
        try {
            // Create classifier instance
            DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
            
            // Call complete classification method
            classifier.classifyFromMCScanXResults(
                "program/MCScanX-master/data/at.gff",           // GFF file
                "program/MCScanX-master/data/at.blast",         // BLAST file  
                "program/MCScanX-master/data/at_java.collinearity", // Collinearity file
                "my_complete_results.gene_type"                 // Output file
            );
            
            System.out.println("Complete classification finished!");
            System.out.println("Results saved to: my_complete_results.gene_type");
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}