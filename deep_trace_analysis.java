import java.io.*;
import java.util.*;

// 深度追踪异常分数的生成机制
public class deep_trace_analysis {
    public static void main(String[] args) throws IOException {
        System.out.println("=== 深度追踪异常分数生成机制 ===");
        
        // 1. 分析.collinearity文件找到259.0和269.0对应的具体gene pairs
        analyzeAnomalousSegments();
        
        // 2. 检查这些segments的特征
        analyzeSegmentCharacteristics();
        
        // 3. 推测生成原因
        inferGenerationMechanism();
    }
    
    private static void analyzeAnomalousSegments() throws IOException {
        System.out.println("\n1. === 分析异常分数segment ===");
        
        String filename = "program/MCScanX-master/data/at.collinearity";
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            boolean inSegment = false;
            double currentScore = 0;
            int segmentIndex = 0;
            List<String> currentGenes = new ArrayList<>();
            String currentMolPair = "";
            
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("## Alignment")) {
                    // 如果之前有segment，先处理
                    if (inSegment && (Math.abs(currentScore - 259.0) < 0.1 || 
                                     Math.abs(currentScore - 269.0) < 0.1)) {
                        System.out.printf("\n🔍 发现异常segment #%d (score=%.1f, %s):\n", 
                                        segmentIndex, currentScore, currentMolPair);
                        System.out.printf("   基因对数量: %d\n", currentGenes.size());
                        System.out.println("   前5个基因对:");
                        for (int i = 0; i < Math.min(5, currentGenes.size()); i++) {
                            System.out.println("   " + currentGenes.get(i));
                        }
                    }
                    
                    // 解析新segment头部
                    String[] parts = line.split("\\s+");
                    for (String part : parts) {
                        if (part.startsWith("score=")) {
                            currentScore = Double.parseDouble(part.substring(6));
                        } else if (part.contains("&")) {
                            currentMolPair = part;
                        }
                    }
                    segmentIndex++;
                    currentGenes.clear();
                    inSegment = true;
                    
                } else if (line.trim().isEmpty()) {
                    inSegment = false;
                } else if (inSegment && !line.startsWith("#")) {
                    currentGenes.add(line.trim());
                }
            }
        }
        
        System.out.println("\n关键观察:");
        System.out.println("• 259.0 = ? (需要查看具体基因对数和gap数)");
        System.out.println("• 269.0 = ? (需要查看具体基因对数和gap数)");
    }
    
    private static void analyzeSegmentCharacteristics() {
        System.out.println("\n2. === 分析segment特征 ===");
        
        System.out.println("分析思路:");
        System.out.println("• 如果segment有N个基因对，每个贡献50分");
        System.out.println("• 如果有G个gaps，每个扣1分");
        System.out.println("• 则 score = N * 50 - G");
        
        System.out.println("\n259.0的可能组合:");
        for (int n = 5; n <= 10; n++) {
            for (int g = 0; g <= 50; g++) {
                double score = n * 50.0 - g;
                if (Math.abs(score - 259.0) < 0.1) {
                    System.out.printf("  %d基因对 - %d gaps = %.1f\n", n, g, score);
                }
            }
        }
        
        System.out.println("\n269.0的可能组合:");
        for (int n = 5; n <= 10; n++) {
            for (int g = 0; g <= 50; g++) {
                double score = n * 50.0 - g;
                if (Math.abs(score - 269.0) < 0.1) {
                    System.out.printf("  %d基因对 - %d gaps = %.1f\n", n, g, score);
                }
            }
        }
    }
    
    private static void inferGenerationMechanism() {
        System.out.println("\n3. === 推测生成机制 ===");
        
        System.out.println("为什么Java生成了这些分数而C++没有？");
        
        System.out.println("\n假设1: done循环退出条件差异");
        System.out.println("• Java可能多执行了一次或几次迭代");
        System.out.println("• 导致找到了C++版本中被忽略的低分路径");
        
        System.out.println("\n假设2: 节点标记状态差异");
        System.out.println("• from[]数组的状态在某些情况下不同");
        System.out.println("• 导致某些节点在Java中仍可用，在C++中已被标记");
        
        System.out.println("\n假设3: 浮点运算产生了不同的pathScore");
        System.out.println("• 微小的精度差异导致不同的路径选择");
        System.out.println("• 例如: 249.9999 vs 250.0001 决定是否进入high[]");
        
        System.out.println("\n假设4: 高分路径排序差异");
        System.out.println("• PathComparator的tie-breaking差异");
        System.out.println("• 导致处理顺序不同，影响节点标记顺序");
        
        System.out.println("\n🎯 最可能的原因:");
        System.out.println("结合所有证据，最可能的是：");
        System.out.println("done循环的退出条件或节点标记逻辑存在微小差异，");
        System.out.println("导致Java版本在后续迭代中找到了额外的低质量路径。");
        
        System.out.println("\n🔧 验证方法:");
        System.out.println("1. 在DagChainer中添加详细的迭代计数器");
        System.out.println("2. 打印每次迭代产生的segments数量");
        System.out.println("3. 比较Java和C++的迭代次数");
        System.out.println("4. 定位哪次迭代产生了259.0和269.0");
    }
}