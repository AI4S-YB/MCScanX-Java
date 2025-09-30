// 验证参数设置是否与C++完全一致
public class parameter_verification {
    public static void main(String[] args) {
        System.out.println("=== 参数验证：Java vs C++ ===");
        
        // C++默认参数 (从源码分析得出)
        int cpp_MATCH_SCORE = 50;
        int cpp_MATCH_SIZE = 5;
        int cpp_GAP_PENALTY = -1;
        int cpp_MAX_GAPS = 25; // 这个需要确认
        double cpp_E_VALUE = 1e-05;
        int cpp_CUTOFF_SCORE = cpp_MATCH_SCORE * cpp_MATCH_SIZE; // 动态计算
        
        System.out.println("C++参数:");
        System.out.printf("  MATCH_SCORE: %d\n", cpp_MATCH_SCORE);
        System.out.printf("  MATCH_SIZE: %d\n", cpp_MATCH_SIZE);
        System.out.printf("  GAP_PENALTY: %d\n", cpp_GAP_PENALTY);
        System.out.printf("  MAX_GAPS: %d\n", cpp_MAX_GAPS);
        System.out.printf("  E_VALUE: %g\n", cpp_E_VALUE);
        System.out.printf("  CUTOFF_SCORE: %d (= %d * %d)\n", 
                         cpp_CUTOFF_SCORE, cpp_MATCH_SCORE, cpp_MATCH_SIZE);
        
        // Java参数
        System.out.println("\nJava参数:");
        try {
            Class<?> paramsClass = Class.forName("org.mcscanx.core.SyntenyParameters");
            Object params = paramsClass.getDeclaredConstructor().newInstance();
            
            int java_matchScore = (Integer) paramsClass.getMethod("getMatchScore").invoke(params);
            int java_matchSize = (Integer) paramsClass.getMethod("getMatchSize").invoke(params);
            int java_gapPenalty = (Integer) paramsClass.getMethod("getGapPenalty").invoke(params);
            int java_maxGaps = (Integer) paramsClass.getMethod("getMaxGaps").invoke(params);
            double java_eValue = (Double) paramsClass.getMethod("getEValue").invoke(params);
            int java_cutoffScore = (Integer) paramsClass.getMethod("getCutoffScore").invoke(params);
            
            System.out.printf("  matchScore: %d\n", java_matchScore);
            System.out.printf("  matchSize: %d\n", java_matchSize);
            System.out.printf("  gapPenalty: %d\n", java_gapPenalty);
            System.out.printf("  maxGaps: %d\n", java_maxGaps);
            System.out.printf("  eValue: %g\n", java_eValue);
            System.out.printf("  cutoffScore: %d\n", java_cutoffScore);
            
            // 验证一致性
            System.out.println("\n=== 一致性检查 ===");
            boolean allMatch = true;
            
            if (java_matchScore != cpp_MATCH_SCORE) {
                System.out.printf("❌ MATCH_SCORE不匹配: Java=%d, C++=%d\n", java_matchScore, cpp_MATCH_SCORE);
                allMatch = false;
            } else {
                System.out.printf("✅ MATCH_SCORE匹配: %d\n", java_matchScore);
            }
            
            if (java_matchSize != cpp_MATCH_SIZE) {
                System.out.printf("❌ MATCH_SIZE不匹配: Java=%d, C++=%d\n", java_matchSize, cpp_MATCH_SIZE);
                allMatch = false;
            } else {
                System.out.printf("✅ MATCH_SIZE匹配: %d\n", java_matchSize);
            }
            
            if (java_gapPenalty != cpp_GAP_PENALTY) {
                System.out.printf("❌ GAP_PENALTY不匹配: Java=%d, C++=%d\n", java_gapPenalty, cpp_GAP_PENALTY);
                allMatch = false;
            } else {
                System.out.printf("✅ GAP_PENALTY匹配: %d\n", java_gapPenalty);
            }
            
            if (java_maxGaps != cpp_MAX_GAPS) {
                System.out.printf("❌ MAX_GAPS不匹配: Java=%d, C++=%d\n", java_maxGaps, cpp_MAX_GAPS);
                allMatch = false;
            } else {
                System.out.printf("✅ MAX_GAPS匹配: %d\n", java_maxGaps);
            }
            
            if (Math.abs(java_eValue - cpp_E_VALUE) > 1e-10) {
                System.out.printf("❌ E_VALUE不匹配: Java=%g, C++=%g\n", java_eValue, cpp_E_VALUE);
                allMatch = false;
            } else {
                System.out.printf("✅ E_VALUE匹配: %g\n", java_eValue);
            }
            
            if (java_cutoffScore != cpp_CUTOFF_SCORE) {
                System.out.printf("❌ CUTOFF_SCORE不匹配: Java=%d, C++=%d\n", java_cutoffScore, cpp_CUTOFF_SCORE);
                allMatch = false;
            } else {
                System.out.printf("✅ CUTOFF_SCORE匹配: %d\n", java_cutoffScore);
            }
            
            // 验证动态计算
            int expectedCutoff = java_matchScore * java_matchSize;
            if (java_cutoffScore != expectedCutoff) {
                System.out.printf("⚠️  Java CUTOFF_SCORE未动态计算: 实际=%d, 期望=%d*%d=%d\n", 
                                java_cutoffScore, java_matchScore, java_matchSize, expectedCutoff);
            } else {
                System.out.printf("✅ Java CUTOFF_SCORE正确计算: %d = %d * %d\n", 
                                java_cutoffScore, java_matchScore, java_matchSize);
            }
            
            if (allMatch) {
                System.out.println("\n🎉 所有参数完全匹配！");
            } else {
                System.out.println("\n🚨 发现参数不匹配，这可能是12个额外语法块的原因！");
            }
            
        } catch (Exception e) {
            System.err.println("反射调用失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}