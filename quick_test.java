import org.mcscanx.integration.OutputComparator;

public class quick_test {
    public static void main(String[] args) throws Exception {
        System.out.println("=== Quick Comparison Test ===");
        
        // Compare .collinearity files (if they exist)
        String originalFile = "program/MCScanX-master/data/at.collinearity";
        String javaFile = "test_comparison/java/at.collinearity";
        
        java.io.File origFile = new java.io.File(originalFile);
        java.io.File jFile = new java.io.File(javaFile);
        
        if (origFile.exists() && jFile.exists()) {
            System.out.println("Comparing collinearity files...");
            OutputComparator.ComparisonResult result = OutputComparator.compareSyntenyFiles(originalFile, javaFile);
            OutputComparator.printComparisonReport("MCScanX Collinearity Output", result);
        } else {
            System.out.println("Original file exists: " + origFile.exists());
            System.out.println("Java file exists: " + jFile.exists());
            
            if (origFile.exists()) {
                System.out.println("Original file size: " + origFile.length() + " bytes");
            }
            if (jFile.exists()) {
                System.out.println("Java file size: " + jFile.length() + " bytes");
            }
        }
        
        // Count segments in original file
        if (origFile.exists()) {
            int originalSegments = 0;
            try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(originalFile))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("## Alignment")) {
                        originalSegments++;
                    }
                }
            }
            System.out.println("Original segments: " + originalSegments);
        }
        
        // Count segments in Java file
        if (jFile.exists()) {
            int javaSegments = 0;
            try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(javaFile))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("## Alignment")) {
                        javaSegments++;
                    }
                }
            }
            System.out.println("Java segments: " + javaSegments);
        }
    }
}