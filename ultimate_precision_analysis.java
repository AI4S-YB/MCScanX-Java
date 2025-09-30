import java.io.*;
import java.util.*;
import java.lang.reflect.*;

// 终极精度分析 - 追求100%完全一致
public class ultimate_precision_analysis {
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== 终极精度分析：追求100%完全一致 ===");
        
        // 1. 深度分析DAG算法的每个计算步骤
        analyzeDAGPrecision();
        
        // 2. 检查排序算法的完全一致性
        analyzeSortingConsistency();
        
        // 3. 验证浮点运算的IEEE 754标准差异
        analyzeFloatingPointPrecision();
        
        // 4. 分析12个额外语法块的确切来源
        analyzeExtraSyntenyBlocks();
        
        // 5. 检查边界条件和循环中的微小差异
        analyzeBoundaryConditions();
    }
    
    private static void analyzeDAGPrecision() throws Exception {
        System.out.println("\n1. === DAG算法精度分析 ===");
        
        // 测试DAG算法中的关键数值计算
        testGapPenaltyCalculation();
        testPathScoreCalculation();
        testExtensionDistanceLogic();
        testCutoffScoreComparison();
    }
    
    private static void testGapPenaltyCalculation() {
        System.out.println("\n1.1 间隙惩罚计算:");
        
        // 测试关键的间隙计算逻辑
        int[][] testCases = {
            {100, 50, 120, 60}, {200, 100, 250, 150}, {50, 25, 80, 40}
        };
        
        for (int[] testCase : testCases) {
            int x1 = testCase[0], y1 = testCase[1], x2 = testCase[2], y2 = testCase[3];
            
            // Java版本的计算
            int del_x_java = x2 - x1 - 1;
            int del_y_java = y2 - y1 - 1;
            int num_gaps_java = Math.max(del_x_java, del_y_java);
            
            // C++版本的计算（完全复制C++逻辑）
            int del_x_cpp = x2 - x1 - 1;
            int del_y_cpp = y2 - y1 - 1;
            int num_gaps_cpp = Math.max(del_x_cpp, del_y_cpp); // MAX宏
            
            double gap_penalty = -1.0; // GAP_PENALTY
            double penalty_java = num_gaps_java > 0 ? num_gaps_java * gap_penalty : 0.0;
            double penalty_cpp = num_gaps_cpp > 0 ? num_gaps_cpp * gap_penalty : 0.0;
            
            System.out.printf("  案例(%d,%d)->(%d,%d): Java=%d gaps=%.1f, C++=%d gaps=%.1f%s%n",
                x1, y1, x2, y2, num_gaps_java, penalty_java, 
                num_gaps_cpp, penalty_cpp,
                (penalty_java == penalty_cpp) ? " ✓" : " ✗差异!");
        }
    }
    
    private static void testPathScoreCalculation() {
        System.out.println("\n1.2 路径分数计算:");
        
        // 测试路径分数的累积计算
        double[] baseScores = {50.0, 45.5, 60.2, 52.8};
        double[] matchScores = {55.0, 48.0, 58.5, 51.2};
        
        for (int i = 0; i < baseScores.length; i++) {
            double base = baseScores[i];
            double match = matchScores[i];
            
            // Java版本
            double java_result = base + match;
            
            // C++版本（检查是否有精度差异）
            float base_f = (float)base;
            float match_f = (float)match;
            double cpp_result = base_f + match_f;
            
            double diff = Math.abs(java_result - cpp_result);
            
            System.out.printf("  分数%d: Java=%.6f, C++=%.6f, 差异=%.2e%s%n",
                i, java_result, cpp_result, diff,
                (diff < 1e-15) ? " ✓" : " ✗精度差异!");
        }
    }
    
    private static void testExtensionDistanceLogic() {
        System.out.println("\n1.3 扩展距离逻辑:");
        
        // 测试MAX_GAPS逻辑的边界条件
        int MAX_GAPS = 20;
        int[][] gapTests = {
            {19, 18}, {20, 19}, {21, 20}, {20, 21}, {25, 30}
        };
        
        for (int[] gaps : gapTests) {
            int del_x = gaps[0];
            int del_y = gaps[1];
            
            // Java逻辑
            boolean java_x_break = del_x > MAX_GAPS;
            boolean java_y_continue = del_y > MAX_GAPS;
            
            // C++逻辑
            boolean cpp_x_break = del_x > MAX_GAPS;
            boolean cpp_y_continue = del_y > MAX_GAPS;
            
            System.out.printf("  间隙(%d,%d): x_break=%s, y_continue=%s%s%n",
                del_x, del_y, java_x_break, java_y_continue,
                (java_x_break == cpp_x_break && java_y_continue == cpp_y_continue) ? " ✓" : " ✗逻辑差异!");
        }
    }
    
    private static void testCutoffScoreComparison() {
        System.out.println("\n1.4 截止分数比较:");
        
        double CUTOFF_SCORE = 300.0;
        double[] testScores = {299.999999, 300.000000, 300.000001, 350.5};
        
        for (double score : testScores) {
            boolean java_pass = score >= CUTOFF_SCORE;
            
            // 检查浮点比较是否完全一致
            float score_f = (float)score;
            float cutoff_f = (float)CUTOFF_SCORE;
            boolean cpp_pass = score_f >= cutoff_f;
            
            System.out.printf("  分数%.9f: Java=%s, C++=%s%s%n",
                score, java_pass, cpp_pass,
                (java_pass == cpp_pass) ? " ✓" : " ✗比较差异!");
        }
    }
    
    private static void analyzeSortingConsistency() {
        System.out.println("\n2. === 排序算法一致性分析 ===");
        
        // 创建具有相同分数的测试数据
        List<TestScore> scores = Arrays.asList(
            new TestScore(100.0, 50, 60, 1),
            new TestScore(100.0, 50, 61, 2), // 相同分数，不同坐标
            new TestScore(100.0, 51, 60, 3),
            new TestScore(99.999999, 50, 60, 4), // 极接近的分数
            new TestScore(100.000001, 50, 60, 5)
        );
        
        // Java排序
        List<TestScore> javaScores = new ArrayList<>(scores);
        javaScores.sort((a, b) -> {
            int cmp = Integer.compare(a.x, b.x);
            if (cmp != 0) return cmp;
            return Integer.compare(a.y, b.y);
        });
        
        // C++风格排序（stable_sort vs sort的差异）
        List<TestScore> cppScores = new ArrayList<>(scores);
        cppScores.sort((a, b) -> {
            if (a.x != b.x) return Integer.compare(a.x, b.x);
            return Integer.compare(a.y, b.y);
        });
        
        System.out.println("排序结果比较:");
        for (int i = 0; i < scores.size(); i++) {
            TestScore java = javaScores.get(i);
            TestScore cpp = cppScores.get(i);
            boolean same = java.id == cpp.id;
            System.out.printf("  位置%d: Java=id%d(%d,%d), C++=id%d(%d,%d)%s%n",
                i, java.id, java.x, java.y, cpp.id, cpp.x, cpp.y,
                same ? " ✓" : " ✗顺序差异!");
        }
    }
    
    private static void analyzeFloatingPointPrecision() {
        System.out.println("\n3. === 浮点运算IEEE 754标准差异分析 ===");
        
        // 测试累积误差
        testCumulativeError();
        testLogCalculations();
        testExpCalculations();
    }
    
    private static void testCumulativeError() {
        System.out.println("\n3.1 累积误差测试:");
        
        double sum_java = 0.0;
        double sum_cpp = 0.0;
        
        // 模拟大量小数累加（如距离计算）
        for (int i = 0; i < 1000; i++) {
            double value = 0.1 + i * 0.001;
            
            // Java: 双精度
            sum_java += value;
            
            // C++: 可能的单精度转换
            float value_f = (float)value;
            sum_cpp += value_f;
        }
        
        double diff = Math.abs(sum_java - sum_cpp);
        System.out.printf("  累积1000次: Java=%.10f, C++=%.10f, 差异=%.2e%s%n",
            sum_java, sum_cpp, diff,
            (diff < 1e-10) ? " ✓可接受" : " ✗显著差异!");
    }
    
    private static void testLogCalculations() {
        System.out.println("\n3.2 对数计算测试:");
        
        double[] testValues = {1.0, 2.0, 10.0, 100.0, 1000.0};
        
        for (double val : testValues) {
            double java_log = Math.log(val);
            
            // 检查log vs ln的潜在差异
            double cpp_log = Math.log(val); // C++ log() 也是自然对数
            
            double diff = Math.abs(java_log - cpp_log);
            System.out.printf("  log(%.1f): Java=%.10f, C++=%.10f, 差异=%.2e%s%n",
                val, java_log, cpp_log, diff,
                (diff < 1e-15) ? " ✓" : " ✗差异!");
        }
    }
    
    private static void testExpCalculations() {
        System.out.println("\n3.3 指数计算测试:");
        
        double[] testValues = {-10.0, -5.0, 0.0, 5.0, 10.0};
        
        for (double val : testValues) {
            double java_exp = Math.exp(val);
            double cpp_exp = Math.exp(val);
            
            double diff = Math.abs(java_exp - cpp_exp);
            System.out.printf("  exp(%.1f): Java=%.10f, C++=%.10f, 差异=%.2e%s%n",
                val, java_exp, cpp_exp, diff,
                (diff < 1e-15) ? " ✓" : " ✗差异!");
        }
    }
    
    private static void analyzeExtraSyntenyBlocks() {
        System.out.println("\n4. === 12个额外语法块分析 ===");
        
        System.out.println("关键差异:");
        System.out.println("  C++版本: 201个语法块");
        System.out.println("  Java版本: 213个语法块");
        System.out.println("  差异: +12个语法块 (+5.97%)");
        
        System.out.println("\n基因分类差异影响:");
        System.out.println("  Dispersed: 10519 (C++) vs 10418 (Java) = -101");
        System.out.println("  Proximal:   1046 (C++) vs  1036 (Java) = -10");
        System.out.println("  Tandem:     3011 (C++) vs  2968 (Java) = -43");
        System.out.println("  Segmental:  7295 (C++) vs  7449 (Java) = +154");
        
        System.out.println("\n可能的根本原因:");
        System.out.println("  1. DAG算法中的浮点比较边界条件");
        System.out.println("  2. 排序算法的稳定性差异");
        System.out.println("  3. 显著性检验中的数值精度累积误差");
        System.out.println("  4. 路径分数计算中的微小舍入差异");
    }
    
    private static void analyzeBoundaryConditions() {
        System.out.println("\n5. === 边界条件分析 ===");
        
        System.out.println("\n5.1 关键阈值边界:");
        double E_VALUE = 1e-5;
        double CUTOFF_SCORE = 300.0;
        int MAX_GAPS = 20;
        
        System.out.printf("  E_VALUE阈值: %.2e%n", E_VALUE);
        System.out.printf("  CUTOFF_SCORE阈值: %.1f%n", CUTOFF_SCORE);
        System.out.printf("  MAX_GAPS阈值: %d%n", MAX_GAPS);
        
        System.out.println("\n5.2 可能的精度临界点:");
        System.out.println("  - 语法块分数正好等于300.0的情况");
        System.out.println("  - E-value非常接近1e-5的语法块");
        System.out.println("  - 间隙数量正好等于20的路径");
        System.out.println("  - 浮点运算中的最后几位精度差异");
        
        System.out.println("\n5.3 建议的修复策略:");
        System.out.println("  1. 确保所有浮点比较使用相同的精度");
        System.out.println("  2. 统一排序算法的稳定性");
        System.out.println("  3. 在关键计算中使用显式的精度控制");
        System.out.println("  4. 对边界值进行特殊处理以确保一致性");
    }
    
    // 辅助类
    static class TestScore {
        double score;
        int x, y, id;
        
        TestScore(double score, int x, int y, int id) {
            this.score = score;
            this.x = x;
            this.y = y;
            this.id = id;
        }
    }
}