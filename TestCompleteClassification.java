import org.mcscanx.classifier.DuplicateGeneClassifier;

public class TestCompleteClassification {
    public static void main(String[] args) {
        try {
            DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
            
            // Test complete classification with BLAST + collinearity files
            classifier.classifyFromMCScanXResults(
                "program/MCScanX-master/data/at.gff",
                "program/MCScanX-master/data/at.blast",
                "program/MCScanX-master/data/at_java.collinearity", 
                "test_complete_classification.gene_type"
            );
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}