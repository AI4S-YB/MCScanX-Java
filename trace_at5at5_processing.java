import java.io.*;
import java.util.*;

// 追踪at5&at5的详细处理过程
public class trace_at5at5_processing {
    public static void main(String[] args) throws IOException {
        System.out.println("=== 追踪at5&at5处理过程差异 ===");
        
        // 对比Java和C++的at5&at5 segments
        compareAt5At5Segments();
        
        // 分析缺失的579.0 segment
        analyzeMissing579Segment();
        
        // 分析额外的629.0, 269.0, 259.0 segments
        analyzeExtraSegments();
    }
    
    private static void compareAt5At5Segments() throws IOException {
        System.out.println("\n1. === 详细对比at5&at5 segments ===");
        
        System.out.println("Java (7个):");
        List<SegmentInfo> javaSegs = parseSegments("java_current_collinearity.txt", "at5&at5");
        for (SegmentInfo seg : javaSegs) {
            System.out.printf("  %.1f (N=%d, e=%.2e)\n", seg.score, seg.numGenes, seg.eValue);
        }
        
        System.out.println("\nC++ (5个):");
        List<SegmentInfo> cppSegs = parseSegments("program/MCScanX-master/data/at.collinearity", "at5&at5");
        for (SegmentInfo seg : cppSegs) {
            System.out.printf("  %.1f (N=%d, e=%.2e)\n", seg.score, seg.numGenes, seg.eValue);
        }
        
        // 找出差异
        System.out.println("\n差异分析:");
        System.out.println("Java多出: 629.0(N=13), 269.0(N=6), 259.0(N=6)");
        System.out.println("C++多出: 579.0(N=12)");
        System.out.println("分数差异: Java的2320/1770 vs C++的2319/1769");
    }
    
    private static void analyzeMissing579Segment() {
        System.out.println("\n2. === 分析C++的579.0 segment为何在Java中不存在 ===");
        
        System.out.println("C++: 579.0 (N=12)");
        System.out.println("Java: 629.0 (N=13)");
        System.out.println("差异: +50分, +1个基因对");
        
        System.out.println("\n可能原因:");
        System.out.println("1. Java版本在构建这个segment时多链接了1个节点");
        System.out.println("   • 导致N从12变成13");
        System.out.println("   • 导致score从579变成629 (+50 = 1个MATCH_SCORE)");
        
        System.out.println("\n2. 或者这是两个完全不同的segment:");
        System.out.println("   • C++的579包含基因对A");
        System.out.println("   • Java的629包含基因对B");
        System.out.println("   • 它们没有重叠");
        
        System.out.println("\n验证方法:");
        System.out.println("• 查看collinearity文件中这两个segment的具体基因对");
        System.out.println("• 比较它们的基因是否有重叠");
    }
    
    private static void analyzeExtraSegments() {
        System.out.println("\n3. === 分析Java额外的269.0和259.0 segments ===");
        
        System.out.println("这两个segment在C++中完全不存在。");
        
        System.out.println("\n可能的根本原因:");
        System.out.println("A. done循环退出时机差异");
        System.out.println("   • C++在某个条件下退出done循环");
        System.out.println("   • Java继续迭代，发现了额外的segment");
        
        System.out.println("\nB. 节点标记错误");
        System.out.println("   • 某些节点在Java中from[i]!=-2");
        System.out.println("   • 但在C++中from[i]==-2");
        System.out.println("   • 导致这些节点在Java的后续迭代中可用");
        
        System.out.println("\nC. 显著性检验差异");
        System.out.println("   • 虽然e值很小(1e-47, 1e-45)");
        System.out.println("   • 但可能计算方法有微小差异");
        
        System.out.println("\n🎯 最可能的原因是B:");
        System.out.println("   节点标记逻辑存在微小差异，");
        System.out.println("   导致某些本应被标记的节点仍然可用。");
        
        System.out.println("\n🔧 验证方法:");
        System.out.println("1. 在Java中添加详细的from[]数组打印");
        System.out.println("2. 在C++中添加相同的打印");
        System.out.println("3. 对比每次done循环迭代后的from[]状态");
        System.out.println("4. 定位首次出现差异的位置");
    }
    
    private static List<SegmentInfo> parseSegments(String filename, String molPair) throws IOException {
        List<SegmentInfo> segments = new ArrayList<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("## Alignment") && line.contains(molPair)) {
                    SegmentInfo seg = new SegmentInfo();
                    String[] parts = line.split("\\s+");
                    
                    for (String part : parts) {
                        if (part.startsWith("score=")) {
                            seg.score = Double.parseDouble(part.substring(6));
                        } else if (part.startsWith("e_value=") || part.startsWith("e=")) {
                            String eStr = part.substring(part.indexOf('=') + 1);
                            seg.eValue = Double.parseDouble(eStr);
                        } else if (part.startsWith("N=")) {
                            seg.numGenes = Integer.parseInt(part.substring(2));
                        }
                    }
                    
                    segments.add(seg);
                }
            }
        }
        
        return segments;
    }
    
    static class SegmentInfo {
        double score;
        int numGenes;
        double eValue;
    }
}