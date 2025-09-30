import java.io.*;
import java.util.*;

// 专门调试at5&at5的分数计算差异
public class debug_at5at5_scores {
    
    public static void main(String[] args) throws IOException {
        System.out.println("=== 专门调试at5&at5分数差异 ===");
        
        // 1. 提取at5&at5的具体分数
        extractAt5At5Scores();
        
        // 2. 分析分数分布
        analyzeScoreDistribution();
        
        // 3. 寻找根本原因
        findRootCause();
    }
    
    private static void extractAt5At5Scores() throws IOException {
        System.out.println("\n1. === 提取at5&at5具体分数 ===");
        
        // 解析Java版本
        List<Double> javaScores = extractMolPairScores("program/MCScanX-master/data/at.collinearity", "at5&at5");
        Collections.sort(javaScores);
        
        // 解析C++版本
        List<Double> cppScores = extractMolPairScores("cpp_collinearity_fixed.txt", "at5&at5");
        Collections.sort(cppScores);
        
        System.out.printf("Java版本: %d个syntenic blocks\n", javaScores.size());
        System.out.printf("C++版本: %d个syntenic blocks\n", cppScores.size());
        
        if (!javaScores.isEmpty()) {
            System.out.printf("Java最低分: %.1f, 最高分: %.1f\n", 
                            javaScores.get(0), javaScores.get(javaScores.size()-1));
        }
        
        if (!cppScores.isEmpty()) {
            System.out.printf("C++最低分: %.1f, 最高分: %.1f\n", 
                            cppScores.get(0), cppScores.get(cppScores.size()-1));
        }
        
        // 详细分析差异分数
        System.out.println("\nJava版本所有分数:");
        for (int i = 0; i < javaScores.size(); i++) {
            System.out.printf("  [%d] %.1f\n", i+1, javaScores.get(i));
        }
        
        System.out.println("\nC++版本所有分数:");
        for (int i = 0; i < cppScores.size(); i++) {
            System.out.printf("  [%d] %.1f\n", i+1, cppScores.get(i));
        }
        
        // 找到Java多出的分数
        List<Double> extraScores = new ArrayList<>(javaScores);
        for (Double cppScore : cppScores) {
            // 查找最接近的Java分数并移除
            Double closest = null;
            double minDiff = Double.MAX_VALUE;
            for (Double javaScore : extraScores) {
                double diff = Math.abs(javaScore - cppScore);
                if (diff < minDiff) {
                    minDiff = diff;
                    closest = javaScore;
                }
            }
            if (closest != null && minDiff < 1.0) {
                extraScores.remove(closest);
            }
        }
        
        System.out.printf("\nJava多出的分数 (%d个):\n", extraScores.size());
        for (Double score : extraScores) {
            System.out.printf("  %.1f", score);
            if (score < 250.0) {
                System.out.print(" (⚠️ 低于CUTOFF!)");
            } else if (score < 260.0) {
                System.out.print(" (🔥 接近CUTOFF边界)");
            }
            System.out.println();
        }
    }
    
    private static void analyzeScoreDistribution() {
        System.out.println("\n2. === 分析分数分布特征 ===");
        
        // 关键参数
        int CUTOFF_SCORE = 250;
        int MATCH_SCORE = 50;
        int GAP_PENALTY = -1;
        
        System.out.printf("CUTOFF_SCORE = %d\n", CUTOFF_SCORE);
        System.out.printf("MATCH_SCORE = %d\n", MATCH_SCORE);
        System.out.printf("GAP_PENALTY = %d\n", GAP_PENALTY);
        
        // 分析可能的分数组合
        System.out.println("\n可能的分数组合分析:");
        
        // 最小匹配数为5，分析不同gap数量的影响
        for (int matchCount = 5; matchCount <= 10; matchCount++) {
            for (int gaps = 0; gaps <= 20; gaps++) {
                double baseScore = matchCount * MATCH_SCORE;
                double finalScore = baseScore + gaps * GAP_PENALTY;
                
                if (finalScore >= 245 && finalScore <= 260) {
                    System.out.printf("  %d matches + %d gaps = %.0f", 
                                    matchCount, gaps, finalScore);
                    
                    if (finalScore >= CUTOFF_SCORE) {
                        System.out.print(" ✅");
                    } else {
                        System.out.print(" ❌");
                    }
                    
                    if (Math.abs(finalScore - 252) < 5) {
                        System.out.print(" 🎯接近观察值");
                    }
                    
                    System.out.println();
                }
            }
        }
    }
    
    private static void findRootCause() {
        System.out.println("\n3. === 寻找根本原因 ===");
        
        System.out.println("🔍 可能的根本原因分析:");
        
        System.out.println("\n1. 浮点精度累积误差:");
        System.out.println("   • Java的double→float转换可能引入微小误差");
        System.out.println("   • gap penalty累积计算中的精度损失");
        System.out.println("   • 多次浮点运算的cumulative error");
        
        System.out.println("\n2. 边界条件处理差异:");
        System.out.println("   • CUTOFF_SCORE的严格比较 vs epsilon tolerance");
        System.out.println("   • 252.0 vs 251.999999的边界case");
        System.out.println("   • 自比较时的重叠检查时机");
        
        System.out.println("\n3. 算法执行顺序差异:");
        System.out.println("   • 节点标记和segment添加的时机");
        System.out.println("   • 显著性检验失败后的状态回滚");
        System.out.println("   • done循环的退出条件");
        
        System.out.println("\n4. 数据结构差异:");
        System.out.println("   • C++的vector vs Java的ArrayList");
        System.out.println("   • 内存布局对浮点计算的影响");
        System.out.println("   • 编译器优化导致的计算顺序变化");
        
        System.out.println("\n💡 下一步修复策略:");
        System.out.println("1. 使用更严格的浮点比较");
        System.out.println("2. 精确匹配C++的计算顺序");
        System.out.println("3. 添加更多debug输出定位具体差异点");
        System.out.println("4. 考虑使用BigDecimal进行关键计算");
    }
    
    private static List<Double> extractMolPairScores(String filename, String targetMolPair) throws IOException {
        List<Double> scores = new ArrayList<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("## Alignment")) {
                    double score = 0.0;
                    String molPair = "";
                    
                    String[] parts = line.split("\\s+");
                    for (String part : parts) {
                        if (part.startsWith("score=")) {
                            score = Double.parseDouble(part.substring(6));
                        } else if (part.contains("&")) {
                            molPair = part;
                        }
                    }
                    
                    if (targetMolPair.equals(molPair)) {
                        scores.add(score);
                    }
                }
            }
        }
        
        return scores;
    }
}