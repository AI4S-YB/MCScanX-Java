// 第二轮优化：修复CUTOFF_SCORE比较的精确性问题
public class optimization_cycle_2 {
    public static void main(String[] args) {
        System.out.println("=== 第二轮优化：CUTOFF_SCORE精确性修复 ===");
        
        // 分析根本问题：Java有11个额外语法块通过250分阈值
        analyzeCutoffPrecisionIssue();
        
        // 测试不同的比较方式
        testComparisonMethods();
        
        // 生成修复建议
        generatePrecisionFix();
    }
    
    private static void analyzeCutoffPrecisionIssue() {
        System.out.println("\n1. === CUTOFF精度问题分析 ===");
        
        // 分析发现：Java在>=250有+11差异，这正好等于总的11个额外语法块
        System.out.println("关键发现:");
        System.out.println("• Java版本在>=250阈值有+11个额外语法块");
        System.out.println("• 这正好等于总的11个语法块差异");
        System.out.println("• 问题核心：CUTOFF_SCORE(250)的比较精度");
        
        System.out.println("\n可能的根本原因:");
        System.out.println("1. Float vs Int比较的精度问题");
        System.out.println("2. 路径分数累积计算中的微小误差");
        System.out.println("3. Gap penalty计算导致的小数部分差异");
        System.out.println("4. Java和C++的浮点运算顺序差异");
    }
    
    private static void testComparisonMethods() {
        System.out.println("\n2. === 比较方法测试 ===");
        
        // 测试可能导致差异的分数值
        float[] criticalScores = {
            249.9999f, 250.0000f, 250.0001f,
            249.5f, 250.5f, 251.0f, 252.0f, 253.0f, 254.0f
        };
        
        int CUTOFF_SCORE = 250;
        
        System.out.println("分数值    C++风格比较    Java当前比较   建议修复比较");
        
        for (float score : criticalScores) {
            // C++风格：pathScore[i] >= CUTOFF_SCORE (float >= int)
            boolean cppStyle = score >= CUTOFF_SCORE;
            
            // Java当前：pathScore[i] >= params.getCutoffScore() (float >= int)
            boolean javaCurrent = score >= CUTOFF_SCORE;
            
            // 建议的更严格比较（模拟C++的确切行为）
            boolean javaFixed = Float.compare(score, (float)CUTOFF_SCORE) >= 0;
            
            String status = (cppStyle == javaCurrent && javaCurrent == javaFixed) ? "✓" : "⚠️";
            
            System.out.printf("%.4f    %-13s  %-13s  %-13s %s\n", 
                            score, cppStyle, javaCurrent, javaFixed, status);
        }
    }
    
    private static void generatePrecisionFix() {
        System.out.println("\n3. === 精确修复建议 ===");
        
        System.out.println("基于分析，需要实现以下修复:");
        
        System.out.println("\n🎯 修复1：更严格的CUTOFF比较");
        System.out.println("当前: pathScore[i] >= params.getCutoffScore()");
        System.out.println("修复: 使用更精确的浮点比较或epsilon容差");
        
        System.out.println("\n🎯 修复2：路径分数计算精度控制");
        System.out.println("确保累积计算的每一步都与C++精确一致");
        
        System.out.println("\n🎯 修复3：Gap penalty计算顺序");
        System.out.println("检查x += num_gaps * GAP_PENALTY的计算顺序");
        
        System.out.println("\n🎯 修复4：分子对处理顺序");
        System.out.println("确保分子对的处理顺序与C++完全一致");
        
        System.out.println("\n立即执行的修复:");
        System.out.println("1. 检查DagChainer中pathScore的初始化");
        System.out.println("2. 验证gap penalty的计算精度");
        System.out.println("3. 确保CUTOFF比较使用相同的数据类型");
        System.out.println("4. 检查ScoreNode的分数转换");
    }
}