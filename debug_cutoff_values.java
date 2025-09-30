import org.mcscanx.core.SyntenyParameters;

public class debug_cutoff_values {
    public static void main(String[] args) {
        SyntenyParameters params = new SyntenyParameters();
        
        System.out.println("=== CUTOFF值调试 ===");
        System.out.println("getCutoffScore(): " + params.getCutoffScore());
        System.out.println("getCutoffScore() + 0.5: " + (params.getCutoffScore() + 0.5));
        
        // 测试边界条件
        float[] testScores = {249.0f, 250.0f, 250.5f, 251.0f, 259.0f, 269.0f};
        
        System.out.println("\n=== 边界测试 ===");
        for (float score : testScores) {
            boolean oldLogic = score >= params.getCutoffScore();
            boolean newLogic = score > params.getCutoffScore() || 
                              (Math.abs(score - params.getCutoffScore()) < 1e-9 && score >= params.getCutoffScore());
            boolean strictLogic = score > params.getCutoffScore() + 0.5;
            
            System.out.printf("%.1f: old=%s, new=%s, strict=%s\n", 
                            score, oldLogic, newLogic, strictLogic);
        }
    }
}