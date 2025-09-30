import java.io.*;
import java.util.*;

// 第一轮优化：深度分析剩余11个语法块的具体差异模式
public class optimization_cycle_1 {
    
    public static void main(String[] args) throws IOException {
        System.out.println("=== 第一轮自动化优化：深度差异分析 ===");
        
        // 1. 精确分析每个分子对的差异
        analyzeMolecularPairDifferences();
        
        // 2. 分析分数分布模式
        analyzeScoreDistributionPatterns();
        
        // 3. 检测边界分数附近的语法块
        analyzeBoundaryScores();
        
        // 4. 分析E-value分布差异
        analyzeEValueDifferences();
        
        // 5. 生成优化建议
        generateOptimizationRecommendations();
    }
    
    private static void analyzeMolecularPairDifferences() throws IOException {
        System.out.println("\n1. === 分子对差异精确分析 ===");
        
        Map<String, List<Double>> cppScores = parseCollinearityScores("cpp_collinearity_fixed.txt");
        Map<String, List<Double>> javaScores = parseCollinearityScores("program/MCScanX-master/data/at.collinearity");
        
        System.out.println("分子对详细差异分析:");
        
        Set<String> allPairs = new TreeSet<>(cppScores.keySet());
        allPairs.addAll(javaScores.keySet());
        
        int totalExtraBlocks = 0;
        
        for (String pair : allPairs) {
            List<Double> cppList = cppScores.getOrDefault(pair, new ArrayList<>());
            List<Double> javaList = javaScores.getOrDefault(pair, new ArrayList<>());
            
            int diff = javaList.size() - cppList.size();
            if (diff != 0) {
                totalExtraBlocks += Math.abs(diff);
                
                System.out.printf("\n  %s: C++=%d, Java=%d, 差异=%+d\n", 
                                pair, cppList.size(), javaList.size(), diff);
                
                // 分析分数范围
                if (!cppList.isEmpty() && !javaList.isEmpty()) {
                    Collections.sort(cppList, Collections.reverseOrder());
                    Collections.sort(javaList, Collections.reverseOrder());
                    
                    double cppRange = cppList.get(0) - cppList.get(cppList.size()-1);
                    double javaRange = javaList.get(0) - javaList.get(javaList.size()-1);
                    
                    System.out.printf("    分数范围: C++=%.1f-%.1f (跨度%.1f), Java=%.1f-%.1f (跨度%.1f)\n",
                                    cppList.get(0), cppList.get(cppList.size()-1), cppRange,
                                    javaList.get(0), javaList.get(javaList.size()-1), javaRange);
                    
                    // 检查是否有接近250的分数
                    long cppNear250 = cppList.stream().mapToLong(s -> (s >= 245 && s <= 255) ? 1 : 0).sum();
                    long javaNear250 = javaList.stream().mapToLong(s -> (s >= 245 && s <= 255) ? 1 : 0).sum();
                    
                    if (cppNear250 > 0 || javaNear250 > 0) {
                        System.out.printf("    ⚠️ 接近CUTOFF(250)的语法块: C++=%d, Java=%d\n", cppNear250, javaNear250);
                    }
                }
            }
        }
        
        System.out.printf("\n总额外语法块: %d\n", totalExtraBlocks);
    }
    
    private static void analyzeScoreDistributionPatterns() throws IOException {
        System.out.println("\n2. === 分数分布模式分析 ===");
        
        List<Double> cppAllScores = getAllScores("cpp_collinearity_fixed.txt");
        List<Double> javaAllScores = getAllScores("program/MCScanX-master/data/at.collinearity");
        
        Collections.sort(cppAllScores);
        Collections.sort(javaAllScores);
        
        System.out.printf("总分数数量: C++=%d, Java=%d\n", cppAllScores.size(), javaAllScores.size());
        
        // 分析分数分布
        double[] thresholds = {250, 260, 270, 280, 290, 300, 350, 400, 500, 1000};
        
        System.out.println("\n分数分布对比:");
        System.out.println("阈值      C++数量   Java数量   差异");
        
        for (double threshold : thresholds) {
            long cppCount = cppAllScores.stream().mapToLong(s -> s >= threshold ? 1 : 0).sum();
            long javaCount = javaAllScores.stream().mapToLong(s -> s >= threshold ? 1 : 0).sum();
            long diff = javaCount - cppCount;
            
            System.out.printf(">=%.0f     %6d    %6d    %+4d\n", threshold, cppCount, javaCount, diff);
        }
        
        // 检查最低分数
        if (!cppAllScores.isEmpty() && !javaAllScores.isEmpty()) {
            double cppMin = cppAllScores.get(0);
            double javaMin = javaAllScores.get(0);
            
            System.out.printf("\n最低分数: C++=%.1f, Java=%.1f\n", cppMin, javaMin);
            
            if (Math.abs(cppMin - javaMin) > 0.1) {
                System.out.println("⚠️ 最低分数差异可能表明CUTOFF边界处理不同！");
            }
        }
    }
    
    private static void analyzeBoundaryScores() {
        System.out.println("\n3. === 边界分数分析 ===");
        
        double CUTOFF = 250.0;
        double[] testScores = {
            249.0, 249.5, 249.9, 249.99, 249.999, 250.0, 250.001, 250.01, 250.1, 250.5, 251.0
        };
        
        System.out.println("CUTOFF边界精度测试:");
        for (double score : testScores) {
            float floatScore = (float)score;
            int intCutoff = 250;
            
            boolean directCompare = floatScore >= intCutoff;
            boolean doubleCompare = score >= intCutoff;
            
            if (directCompare != doubleCompare) {
                System.out.printf("⚠️ 精度差异: %.9f -> float比较=%s, double比较=%s\n", 
                                score, directCompare, doubleCompare);
            }
        }
    }
    
    private static void analyzeEValueDifferences() throws IOException {
        System.out.println("\n4. === E-value分布差异 ===");
        
        Map<String, List<Double>> cppEValues = parseCollinearityEValues("cpp_collinearity_fixed.txt");
        Map<String, List<Double>> javaEValues = parseCollinearityEValues("program/MCScanX-master/data/at.collinearity");
        
        // 分析显著性阈值附近的分布
        double threshold = 1e-5;
        
        for (String pair : cppEValues.keySet()) {
            List<Double> cppList = cppEValues.get(pair);
            List<Double> javaList = javaEValues.getOrDefault(pair, new ArrayList<>());
            
            long cppSignificant = cppList.stream().mapToLong(e -> e < threshold ? 1 : 0).sum();
            long javaSignificant = javaList.stream().mapToLong(e -> e < threshold ? 1 : 0).sum();
            
            if (cppSignificant != javaSignificant) {
                System.out.printf("%s: 显著语法块 C++=%d, Java=%d, 差异=%+d\n", 
                                pair, cppSignificant, javaSignificant, javaSignificant - cppSignificant);
            }
        }
    }
    
    private static void generateOptimizationRecommendations() {
        System.out.println("\n5. === 优化建议生成 ===");
        
        System.out.println("基于分析发现的优化方向:");
        System.out.println("1. 🎯 重点检查CUTOFF_SCORE边界处理的浮点精度");
        System.out.println("2. 🎯 验证显著性检验中的数值计算精度");
        System.out.println("3. 🎯 检查分子对处理的顺序一致性");
        System.out.println("4. 🎯 分析path_score累积计算中的精度损失");
        System.out.println("5. 🎯 检查gap penalty计算的边界条件");
        
        System.out.println("\n下一轮优化重点:");
        System.out.println("• 实现更精确的浮点比较逻辑");
        System.out.println("• 检查累积计算中的中间结果");
        System.out.println("• 验证极边界情况的处理");
        System.out.println("• 确保分子对处理顺序完全一致");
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
    
    private static List<Double> getAllScores(String filename) throws IOException {
        List<Double> allScores = new ArrayList<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("## Alignment")) {
                    String[] parts = line.split("\\s+");
                    
                    for (String part : parts) {
                        if (part.startsWith("score=")) {
                            double score = Double.parseDouble(part.substring(6));
                            allScores.add(score);
                            break;
                        }
                    }
                }
            }
        }
        
        return allScores;
    }
    
    private static Map<String, List<Double>> parseCollinearityEValues(String filename) throws IOException {
        Map<String, List<Double>> eValues = new HashMap<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("## Alignment")) {
                    String[] parts = line.split("\\s+");
                    double eValue = 0.0;
                    String molPair = "";
                    
                    for (String part : parts) {
                        if (part.startsWith("e_value=")) {
                            String eStr = part.substring(8);
                            eValue = eStr.equals("0") ? 0.0 : Double.parseDouble(eStr);
                        } else if (part.contains("&")) {
                            molPair = part;
                        }
                    }
                    
                    if (!molPair.isEmpty()) {
                        eValues.computeIfAbsent(molPair, k -> new ArrayList<>()).add(eValue);
                    }
                }
            }
        }
        
        return eValues;
    }
}