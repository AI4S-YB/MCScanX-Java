// 专门分析CUTOFF_SCORE边界问题
public class cutoff_analysis {
    public static void main(String[] args) {
        System.out.println("=== CUTOFF_SCORE边界分析 ===");
        
        // 测试边界值
        int CUTOFF_SCORE = 250;
        float[] testScores = {
            249.0f, 249.5f, 249.9f, 249.99f, 249.999f,
            250.0f, 250.001f, 250.01f, 250.1f, 250.5f, 251.0f
        };
        
        System.out.println("CUTOFF_SCORE = " + CUTOFF_SCORE);
        System.out.println("分数      C++比较      Java比较(float)   Java比较(int转换)");
        
        for (float score : testScores) {
            // C++风格比较：path_score[i] >= CUTOFF_SCORE
            // 其中path_score[i]是float，CUTOFF_SCORE是int
            boolean cppResult = score >= CUTOFF_SCORE;
            
            // Java风格比较1：直接比较
            boolean javaFloat = score >= CUTOFF_SCORE;
            
            // Java风格比较2：转换为int再比较
            boolean javaInt = ((int)score) >= CUTOFF_SCORE;
            
            System.out.printf("%.3f     %s           %s             %s%n", 
                            score, 
                            cppResult ? "通过" : "失败",
                            javaFloat ? "通过" : "失败", 
                            javaInt ? "通过" : "失败");
        }
        
        System.out.println("\n=== 浮点精度测试 ===");
        
        // 测试浮点计算中的精度问题
        float base = 50.0f;
        int multiplier = 5;
        int gaps = 0;
        int penalty = -1;
        
        // 模拟路径分数计算
        float calculated = base * multiplier + gaps * penalty;
        int cutoff = 50 * 5; // 250
        
        System.out.printf("计算分数: %.10f%n", calculated);
        System.out.printf("截止分数: %d%n", cutoff);
        System.out.printf("比较结果: %s%n", (calculated >= cutoff) ? "通过" : "失败");
        
        // 测试累积误差的影响
        System.out.println("\n=== 累积误差测试 ===");
        
        float accumulated = 0.0f;
        for (int i = 0; i < 10; i++) {
            accumulated += 25.0f; // 累积10次25分
        }
        
        System.out.printf("累积分数: %.10f%n", accumulated);
        System.out.printf("期望分数: %.10f%n", 250.0f);
        System.out.printf("差异: %.2e%n", Math.abs(accumulated - 250.0f));
        System.out.printf("比较结果: %s%n", (accumulated >= cutoff) ? "通过" : "失败");
    }
}