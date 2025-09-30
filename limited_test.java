import org.mcscanx.MCScanX;
import org.mcscanx.core.SyntenyParameters;

public class limited_test {
    public static void main(String[] args) throws Exception {
        System.out.println("=== Limited MCScanX Test ===");
        
        MCScanX mcscanx = new MCScanX();
        SyntenyParameters params = new SyntenyParameters();
        
        // Set stricter parameters for faster processing
        params.setMatchSize(10);  // Require more genes for synteny
        params.setEValue(1e-10);  // Stricter significance
        
        mcscanx.setParameters(params);
        mcscanx.run("test_comparison/java/at");
        
        System.out.println("Limited test completed!");
    }
}