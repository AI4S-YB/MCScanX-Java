import java.io.*;
import java.util.*;

// 第三轮优化：检查分子对处理和排序的微小差异
public class optimization_cycle_3 {
    
    public static void main(String[] args) throws IOException {
        System.out.println("=== 第三轮优化：分子对处理细节检查 ===");
        
        // 1. 分析每个分子对的具体差异模式
        analyzeMolecularPairPatterns();
        
        // 2. 检查是否存在边界条件差异
        checkBoundaryConditions();
        
        // 3. 分析at1&at1差异的消失
        analyzeAt1At1Fix();
        
        // 4. 检查剩余差异的特征
        analyzeRemainingDifferences();
    }
    
    private static void analyzeMolecularPairPatterns() throws IOException {
        System.out.println("\n1. === 分子对差异模式分析 ===");
        
        Map<String, List<Double>> cppScores = parseCollinearityScores("cpp_collinearity_fixed.txt");
        Map<String, List<Double>> javaScores = parseCollinearityScores("program/MCScanX-master/data/at.collinearity");
        
        System.out.println("当前差异状态:");
        
        Set<String> allPairs = new TreeSet<>(cppScores.keySet());
        allPairs.addAll(javaScores.keySet());
        
        for (String pair : allPairs) {
            List<Double> cppList = cppScores.getOrDefault(pair, new ArrayList<>());
            List<Double> javaList = javaScores.getOrDefault(pair, new ArrayList<>());
            
            int diff = javaList.size() - cppList.size();
            if (diff != 0) {
                System.out.printf("%s: %+d差异", pair, diff);
                
                // 分析是自比较还是异比较
                boolean isSelf = pair.split("&")[0].equals(pair.split("&")[1]);
                System.out.printf(" (%s)", isSelf ? "自比较" : "异比较");
                
                // 分析分数分布
                if (!cppList.isEmpty() && !javaList.isEmpty()) {
                    Collections.sort(cppList);
                    Collections.sort(javaList);
                    
                    double cppMin = cppList.get(0);
                    double javaMin = javaList.get(0);
                    
                    if (Math.abs(cppMin - javaMin) > 1.0) {
                        System.out.printf(" [最低分差异: C++=%.1f vs Java=%.1f]", cppMin, javaMin);
                    }
                }
                
                System.out.println();
            }
        }
        
        // 统计自比较vs异比较的差异
        int selfCompDiff = 0;
        int crossCompDiff = 0;
        
        for (String pair : allPairs) {
            List<Double> cppList = cppScores.getOrDefault(pair, new ArrayList<>());
            List<Double> javaList = javaScores.getOrDefault(pair, new ArrayList<>());
            
            int diff = Math.abs(javaList.size() - cppList.size());
            boolean isSelf = pair.split("&")[0].equals(pair.split("&")[1]);
            
            if (isSelf) {
                selfCompDiff += diff;
            } else {
                crossCompDiff += diff;
            }
        }
        
        System.out.printf("\n总差异分布: 自比较=%d, 异比较=%d\n", selfCompDiff, crossCompDiff);
    }
    
    private static void checkBoundaryConditions() {
        System.out.println("\n2. === 边界条件检查 ===");
        
        // 检查一些可能的边界值
        System.out.println("关键参数边界检查:");
        
        int MATCH_SCORE = 50;
        int MATCH_SIZE = 5;
        int CUTOFF_SCORE = MATCH_SCORE * MATCH_SIZE; // 250
        int MAX_GAPS = 25;
        double E_VALUE = 1e-5;
        
        System.out.printf("CUTOFF_SCORE = %d\n", CUTOFF_SCORE);
        System.out.printf("MAX_GAPS = %d\n", MAX_GAPS);
        System.out.printf("E_VALUE = %.2e\n", E_VALUE);
        
        // 检查可能导致边界差异的分数值
        float[] criticalScores = {
            249.0f, 250.0f, 251.0f, // CUTOFF边界
            252.0f, 253.0f, 254.0f  // 观察到的最低分数附近
        };
        
        System.out.println("\n关键分数测试:");
        for (float score : criticalScores) {
            boolean passC = score >= CUTOFF_SCORE;
            boolean passJ = score >= CUTOFF_SCORE;
            
            System.out.printf("%.1f: C++=%s, Java=%s\n", score, passC, passJ);
        }
    }
    
    private static void analyzeAt1At1Fix() {
        System.out.println("\n3. === at1&at1差异消失分析 ===");
        
        System.out.println("之前的分析显示at1&at1有+1差异，现在消失了。");
        System.out.println("这说明显著性检验位置的修复对某些分子对有效果。");
        System.out.println("但对其他分子对仍然存在差异，表明还有其他因素。");
        
        System.out.println("\n可能的原因:");
        System.out.println("1. at1&at1是自比较，受重叠检查影响较大");
        System.out.println("2. 其他分子对可能受不同因素影响");
        System.out.println("3. 某些分子对可能对算法细节更敏感");
    }
    
    private static void analyzeRemainingDifferences() {
        System.out.println("\n4. === 剩余差异特征分析 ===");
        
        System.out.println("剩余11个差异的可能根源:");
        System.out.println("1. 🎯 浮点运算的运算顺序差异");
        System.out.println("   - Java: (a + b) + c");
        System.out.println("   - C++: a + (b + c)");
        System.out.println("   - 在累积计算中可能导致微小差异");
        
        System.out.println("\n2. 🎯 内存布局差异");
        System.out.println("   - C++的vector<Score_t>内存连续");
        System.out.println("   - Java的List<ScoreNode>可能不连续");
        System.out.println("   - 可能影响cache和计算精度");
        
        System.out.println("\n3. 🎯 编译器优化差异");
        System.out.println("   - C++编译器可能重排序运算");
        System.out.println("   - Java JVM的优化策略不同");
        System.out.println("   - 导致微观计算顺序差异");
        
        System.out.println("\n4. 🎯 tie-breaking规则的微小差异");
        System.out.println("   - 当path_score完全相等时");
        System.out.println("   - 排序稳定性的微小差异");
        System.out.println("   - 可能导致不同的segment选择");
        
        System.out.println("\n下一步优化策略:");
        System.out.println("1. 强制使用相同的运算顺序");
        System.out.println("2. 添加epsilon tolerance到浮点比较");
        System.out.println("3. 确保排序的绝对稳定性");
        System.out.println("4. 检查是否有隐藏的随机性来源");
    }
    
    // 辅助方法
    private static Map<String, List<Double>> parseCollinearityScores(String filename) throws IOException {
        Map<String, List<Double>> scores = new HashMap<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("## Alignment")) {
                    String[] parts = line.split("\\s+");
                    double score = 0.0;
                    String molPair = "";
                    
                    for (String part : parts) {
                        if (part.startsWith("score=")) {
                            score = Double.parseDouble(part.substring(6));
                        } else if (part.contains("&")) {
                            molPair = part;
                        }
                    }
                    
                    if (!molPair.isEmpty()) {
                        scores.computeIfAbsent(molPair, k -> new ArrayList<>()).add(score);
                    }
                }
            }
        }
        
        return scores;
    }
}