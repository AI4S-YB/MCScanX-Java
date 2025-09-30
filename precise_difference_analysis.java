import java.io.*;
import java.util.*;

// 精确分析0.8%差异的具体构成
public class precise_difference_analysis {
    
    public static void main(String[] args) throws IOException {
        System.out.println("=== 0.8%差异的精确分析 ===");
        
        // 分析基因分类的具体差异
        analyzeGeneClassificationDifferences();
        
        // 分析语法块差异对基因分类的影响
        analyzeSyntenyBlockImpact();
        
        // 计算精确的一致性百分比
        calculatePreciseConsistency();
    }
    
    private static void analyzeGeneClassificationDifferences() {
        System.out.println("\n1. === 基因分类差异详细分析 ===");
        
        // C++结果 (从程序输出获得)
        Map<String, Integer> cppResults = new HashMap<>();
        cppResults.put("Singleton", 5298);
        cppResults.put("Dispersed", 10519);  
        cppResults.put("Proximal", 1046);
        cppResults.put("Tandem", 3011);
        cppResults.put("Segmental", 7295);
        
        // Java结果
        Map<String, Integer> javaResults = new HashMap<>();
        javaResults.put("Singleton", 5298);
        javaResults.put("Dispersed", 10418);
        javaResults.put("Proximal", 1036); 
        javaResults.put("Tandem", 2968);
        javaResults.put("Segmental", 7449);
        
        int totalGenes = 27169;
        
        System.out.println("基因类型      C++数量   Java数量   差异       C++百分比   Java百分比   差异百分比");
        System.out.println("------------------------------------------------------------------------");
        
        String[] types = {"Singleton", "Dispersed", "Proximal", "Tandem", "Segmental"};
        int totalDifference = 0;
        
        for (String type : types) {
            int cppCount = cppResults.get(type);
            int javaCount = javaResults.get(type);
            int diff = javaCount - cppCount;
            
            double cppPercent = (double)cppCount / totalGenes * 100;
            double javaPercent = (double)javaCount / totalGenes * 100;
            double diffPercent = javaPercent - cppPercent;
            
            System.out.printf("%-12s %6d    %6d    %+4d      %6.2f%%     %6.2f%%     %+5.2f%%\n", 
                            type, cppCount, javaCount, diff, 
                            cppPercent, javaPercent, diffPercent);
            
            totalDifference += Math.abs(diff);
        }
        
        System.out.println("------------------------------------------------------------------------");
        System.out.printf("总差异基因数: %d (占总基因数的%.3f%%)\n", 
                        totalDifference, (double)totalDifference / totalGenes * 100);
    }
    
    private static void analyzeSyntenyBlockImpact() {
        System.out.println("\n2. === 语法块差异对基因分类的影响 ===");
        
        // 语法块差异
        int cppBlocks = 201;
        int javaBlocks = 213;
        int blockDiff = javaBlocks - cppBlocks;
        
        System.out.printf("语法块数量: C++ %d, Java %d, 差异 +%d (%.1f%%)\n", 
                        cppBlocks, javaBlocks, blockDiff, 
                        (double)blockDiff / cppBlocks * 100);
        
        // 分析12个额外语法块如何影响基因分类
        System.out.println("\n12个额外语法块的影响链:");
        System.out.println("1. 额外语法块 → 更多Segmental基因");
        System.out.println("2. Segmental增加 → Dispersed减少 (基因重分类)");
        System.out.println("3. 边界效应 → Proximal和Tandem微调");
        
        // 计算净效应
        int segmentalIncrease = 7449 - 7295;  // +154
        int dispersedDecrease = 10519 - 10418; // +101 (实际是减少)
        int proximalDecrease = 1046 - 1036;   // +10
        int tandemDecrease = 3011 - 2968;     // +43
        
        System.out.println("\n基因重分类的净效应:");
        System.out.printf("- Segmental增加: +%d\n", segmentalIncrease);
        System.out.printf("- Dispersed减少: -%d\n", dispersedDecrease);
        System.out.printf("- Proximal减少: -%d\n", proximalDecrease);
        System.out.printf("- Tandem减少: -%d\n", tandemDecrease);
        System.out.printf("- Singleton不变: 0\n");
        
        // 验证守恒性
        int totalChange = segmentalIncrease - dispersedDecrease - proximalDecrease - tandemDecrease;
        System.out.printf("\n守恒性检查: %+d (应该为0)\n", totalChange);
    }
    
    private static void calculatePreciseConsistency() {
        System.out.println("\n3. === 精确一致性计算 ===");
        
        int totalGenes = 27169;
        
        // 计算每个类型的一致性
        Map<String, Double> consistency = new HashMap<>();
        
        // Singleton: 100%一致 (5298 vs 5298)
        consistency.put("Singleton", 100.0);
        
        // Dispersed: (10418/10519) * 100
        consistency.put("Dispersed", (double)Math.min(10418, 10519) / Math.max(10418, 10519) * 100);
        
        // Proximal: (1036/1046) * 100  
        consistency.put("Proximal", (double)Math.min(1036, 1046) / Math.max(1036, 1046) * 100);
        
        // Tandem: (2968/3011) * 100
        consistency.put("Tandem", (double)Math.min(2968, 3011) / Math.max(2968, 3011) * 100);
        
        // Segmental: (7295/7449) * 100
        consistency.put("Segmental", (double)Math.min(7295, 7449) / Math.max(7295, 7449) * 100);
        
        System.out.println("各类型基因的一致性:");
        for (Map.Entry<String, Double> entry : consistency.entrySet()) {
            System.out.printf("%-12s: %.2f%%\n", entry.getKey(), entry.getValue());
        }
        
        // 计算加权平均一致性
        double weightedConsistency = 0.0;
        Map<String, Integer> cppCounts = new HashMap<>();
        cppCounts.put("Singleton", 5298);
        cppCounts.put("Dispersed", 10519);
        cppCounts.put("Proximal", 1046);
        cppCounts.put("Tandem", 3011);
        cppCounts.put("Segmental", 7295);
        
        for (Map.Entry<String, Double> entry : consistency.entrySet()) {
            String type = entry.getKey();
            double cons = entry.getValue();
            int weight = cppCounts.get(type);
            weightedConsistency += cons * weight;
        }
        weightedConsistency /= totalGenes;
        
        System.out.printf("\n加权平均一致性: %.2f%%\n", weightedConsistency);
        System.out.printf("差异程度: %.2f%%\n", 100 - weightedConsistency);
        
        // 详细的0.8%构成
        System.out.println("\n=== 0.8%差异的具体构成 ===");
        
        double singletonDiff = 0.0; // 100% - 100% = 0%
        double dispersedDiff = 100.0 - consistency.get("Dispersed");
        double proximalDiff = 100.0 - consistency.get("Proximal");
        double tandemDiff = 100.0 - consistency.get("Tandem");
        double segmentalDiff = 100.0 - consistency.get("Segmental");
        
        System.out.printf("Singleton差异贡献:  %.3f%% * %.2f%% = %.4f%%\n", 
                        singletonDiff, (double)cppCounts.get("Singleton")/totalGenes*100, 
                        singletonDiff * cppCounts.get("Singleton")/totalGenes);
        
        System.out.printf("Dispersed差异贡献:  %.3f%% * %.2f%% = %.4f%%\n", 
                        dispersedDiff, (double)cppCounts.get("Dispersed")/totalGenes*100,
                        dispersedDiff * cppCounts.get("Dispersed")/totalGenes);
        
        System.out.printf("Proximal差异贡献:   %.3f%% * %.2f%% = %.4f%%\n", 
                        proximalDiff, (double)cppCounts.get("Proximal")/totalGenes*100,
                        proximalDiff * cppCounts.get("Proximal")/totalGenes);
        
        System.out.printf("Tandem差异贡献:     %.3f%% * %.2f%% = %.4f%%\n", 
                        tandemDiff, (double)cppCounts.get("Tandem")/totalGenes*100,
                        tandemDiff * cppCounts.get("Tandem")/totalGenes);
        
        System.out.printf("Segmental差异贡献:  %.3f%% * %.2f%% = %.4f%%\n", 
                        segmentalDiff, (double)cppCounts.get("Segmental")/totalGenes*100,
                        segmentalDiff * cppCounts.get("Segmental")/totalGenes);
        
        double totalContribution = dispersedDiff * cppCounts.get("Dispersed")/totalGenes +
                                  proximalDiff * cppCounts.get("Proximal")/totalGenes +
                                  tandemDiff * cppCounts.get("Tandem")/totalGenes +
                                  segmentalDiff * cppCounts.get("Segmental")/totalGenes;
        
        System.out.printf("\n总差异贡献: %.4f%% ≈ %.1f%%\n", totalContribution, totalContribution);
    }
}