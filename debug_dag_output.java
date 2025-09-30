import java.io.*;
import java.util.*;
import java.lang.reflect.*;

// 直接调试DAG算法的输出，找出213vs201差异的根源
public class debug_dag_output {
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== 调试DAG算法输出差异 ===");
        
        // 1. 运行Java版本并捕获所有生成的语法块（在显著性检验之前）
        System.out.println("运行Java版本DAG算法...");
        List<SegmentDebugInfo> javaSegments = runJavaDAG();
        
        System.out.printf("Java DAG算法生成了 %d 个语法块\\n", javaSegments.size());
        
        // 2. 分析这些语法块的特征
        analyzeSegmentCharacteristics(javaSegments);
        
        // 3. 输出详细信息以便与C++对比
        outputDetailedInfo(javaSegments);
    }
    
    private static List<SegmentDebugInfo> runJavaDAG() throws Exception {
        List<SegmentDebugInfo> segments = new ArrayList<>();
        
        // 创建一个定制的MCScanX类来获取DAG输出
        DebugMCScanX debugMCScanX = new DebugMCScanX();
        debugMCScanX.setDebugMode(true);
        
        // 运行分析
        debugMCScanX.run("program/MCScanX-master/data/at", true);
        
        // 获取所有生成的语法块
        segments = debugMCScanX.getAllSegments();
        
        return segments;
    }
    
    private static void analyzeSegmentCharacteristics(List<SegmentDebugInfo> segments) {
        System.out.println("\\n=== 语法块特征分析 ===");
        
        // 按分数排序
        segments.sort((a, b) -> Double.compare(b.score, a.score));
        
        // 分数分布
        double[] scores = segments.stream().mapToDouble(s -> s.score).toArray();
        System.out.printf("分数范围: %.1f - %.1f\\n", scores[scores.length-1], scores[0]);
        System.out.printf("平均分数: %.1f\\n", Arrays.stream(scores).average().orElse(0));
        
        // 显示分数最低的一些语法块（可能是边界情况）
        System.out.println("\\n分数最低的10个语法块:");
        for (int i = Math.max(0, segments.size() - 10); i < segments.size(); i++) {
            SegmentDebugInfo seg = segments.get(i);
            System.out.printf("  [%d] score=%.2f, N=%d, molPair=%s, eValue=%g\\n", 
                i, seg.score, seg.geneCount, seg.molPair, seg.eValue);
        }
        
        // E-value分布  
        double[] eValues = segments.stream().mapToDouble(s -> s.eValue).toArray();
        Arrays.sort(eValues);
        System.out.printf("\\nE-value范围: %g - %g\\n", eValues[0], eValues[eValues.length-1]);
        
        // 统计显著性边界附近的语法块
        double threshold = 1e-5; // E_VALUE阈值
        long significantCount = segments.stream().mapToLong(s -> s.eValue < threshold ? 1 : 0).sum();
        long borderlineCount = segments.stream().mapToLong(s -> s.eValue >= threshold * 0.1 && s.eValue <= threshold * 10 ? 1 : 0).sum();
        
        System.out.printf("显著的语法块: %d\\n", significantCount);
        System.out.printf("边界语法块 (0.1*threshold ~ 10*threshold): %d\\n", borderlineCount);
        
        // 显示边界附近的语法块
        System.out.println("\\n边界附近的语法块 (可能存在显著性判断差异):");
        segments.stream()
            .filter(s -> s.eValue >= threshold * 0.1 && s.eValue <= threshold * 10)
            .forEach(s -> System.out.printf("  score=%.2f, eValue=%g, N=%d, %s\\n", 
                s.score, s.eValue, s.geneCount, s.molPair));
    }
    
    private static void outputDetailedInfo(List<SegmentDebugInfo> segments) {
        System.out.println("\\n=== 详细输出 (前20个语法块) ===");
        for (int i = 0; i < Math.min(20, segments.size()); i++) {
            SegmentDebugInfo seg = segments.get(i);
            System.out.printf("[%d] score=%.6f, eValue=%.6e, N=%d, molPair=%s\\n",
                i, seg.score, seg.eValue, seg.geneCount, seg.molPair);
        }
    }
    
    // 简化的调试信息类
    static class SegmentDebugInfo {
        double score;
        double eValue;
        int geneCount;
        String molPair;
        boolean isSignificant;
        
        SegmentDebugInfo(double score, double eValue, int geneCount, String molPair) {
            this.score = score;
            this.eValue = eValue;
            this.geneCount = geneCount;
            this.molPair = molPair;
            this.isSignificant = eValue < 1e-5;
        }
    }
    
    // 定制的MCScanX类用于调试
    static class DebugMCScanX {
        private List<SegmentDebugInfo> allSegments = new ArrayList<>();
        private boolean debugMode = false;
        
        public void setDebugMode(boolean debug) {
            this.debugMode = debug;
        }
        
        public void run(String prefix, boolean pairwiseOnly) throws Exception {
            // 这里我们需要复制MCScanX的核心逻辑，但添加调试输出
            // 由于复杂性，我们使用反射来获取现有MCScanX的结果
            
            try {
                Class<?> mcscanxClass = Class.forName("org.mcscanx.MCScanX");
                Object mcscanx = mcscanxClass.getDeclaredConstructor().newInstance();
                
                // 设置参数
                Method setParamsMethod = mcscanxClass.getMethod("setParameters", Class.forName("org.mcscanx.core.SyntenyParameters"));
                Class<?> paramsClass = Class.forName("org.mcscanx.core.SyntenyParameters");
                Object params = paramsClass.getDeclaredConstructor().newInstance();
                setParamsMethod.invoke(mcscanx, params);
                
                Method setPairwiseMethod = mcscanxClass.getMethod("setPairwiseOnly", boolean.class);
                setPairwiseMethod.invoke(mcscanx, pairwiseOnly);
                
                // 运行
                Method runMethod = mcscanxClass.getMethod("run", String.class);
                runMethod.invoke(mcscanx, prefix);
                
                // 获取结果
                Method getSegmentsMethod = mcscanxClass.getMethod("getSegments");
                List<?> segments = (List<?>) getSegmentsMethod.invoke(mcscanx);
                
                // 转换为调试信息
                for (Object segment : segments) {
                    double score = (Double) segment.getClass().getMethod("getScore").invoke(segment);
                    double eValue = (Double) segment.getClass().getMethod("getEValue").invoke(segment);
                    int size = (Integer) segment.getClass().getMethod("size").invoke(segment);
                    String molPair = (String) segment.getClass().getMethod("getMolPair").invoke(segment);
                    
                    allSegments.add(new SegmentDebugInfo(score, eValue, size, molPair));
                }
                
            } catch (Exception e) {
                System.err.println("反射调用失败: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        public List<SegmentDebugInfo> getAllSegments() {
            return allSegments;
        }
    }
}