import org.mcscanx.classifier.DuplicateGeneClassifier;

public class test_classifier {
    public static void main(String[] args) throws Exception {
        System.out.println("=== Testing Java Duplicate Gene Classifier ===");
        
        DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
        classifier.classify("test_comparison/java/at");
        
        System.out.println("Classifier test completed!");
    }
}