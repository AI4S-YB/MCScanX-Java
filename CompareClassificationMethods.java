import org.mcscanx.classifier.DuplicateGeneClassifier;

public class CompareClassificationMethods {
    public static void main(String[] args) {
        try {
            DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
            
            System.out.println("=".repeat(80));
            System.out.println("Comparing Classification Methods");
            System.out.println("=".repeat(80));
            
            // Method 1: Limited classification (collinearity only)
            System.out.println("\n1. LIMITED CLASSIFICATION (Collinearity only):");
            System.out.println("   - Input: GFF + Collinearity files");
            System.out.println("   - Output: Only singleton and segmental types");
            System.out.println("   - Speed: Very fast");
            System.out.println("-".repeat(50));
            
            classifier.classifyFromMCScanXResults(
                "program/MCScanX-master/data/at.gff",
                "program/MCScanX-master/data/at_java.collinearity", 
                "limited_classification.gene_type"
            );
            
            // Method 2: Complete classification (BLAST + collinearity)
            System.out.println("\n\n2. COMPLETE CLASSIFICATION (BLAST + Collinearity):");
            System.out.println("   - Input: GFF + BLAST + Collinearity files");
            System.out.println("   - Output: All 5 duplication types");
            System.out.println("   - Speed: Moderate (due to BLAST processing)");
            System.out.println("-".repeat(50));
            
            classifier.classifyFromMCScanXResults(
                "program/MCScanX-master/data/at.gff",
                "program/MCScanX-master/data/at.blast",
                "program/MCScanX-master/data/at_java.collinearity", 
                "complete_classification.gene_type"
            );
            
            System.out.println("\n" + "=".repeat(80));
            System.out.println("RECOMMENDATION:");
            System.out.println("- Use LIMITED method for quick segmental duplicate detection");
            System.out.println("- Use COMPLETE method for comprehensive gene duplication analysis");
            System.out.println("=".repeat(80));
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}