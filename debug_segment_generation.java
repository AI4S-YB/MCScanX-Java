import java.io.*;
import java.util.*;

// 调试语法块生成差异的程序 - 为什么单独运行201个，分类器中213个
public class debug_segment_generation {
    public static void main(String[] args) throws IOException {
        System.out.println("=== 调试语法块生成差异 ===");
        
        // 1. 单独运行MCScanX（只生成collinearity文件）
        System.out.println("\\n1. 运行独立的MCScanX:");
        runStandaloneMCScanX();
        
        // 2. 运行DuplicateGeneClassifier（内部调用MCScanX）
        System.out.println("\\n2. 通过DuplicateGeneClassifier运行MCScanX:");
        runClassifierMCScanX();
        
        // 3. 对比两次运行的结果
        System.out.println("\\n3. 对比结果:");
        compareResults();
    }
    
    private static void runStandaloneMCScanX() {
        try {
            // 清理可能的旧文件
            deleteFile("program/MCScanX-master/data/at.collinearity");
            
            ProcessBuilder pb = new ProcessBuilder("java", "-cp", "build/classes", 
                "org.mcscanx.MCScanX", "program/MCScanX-master/data/at", "-a");
            Process process = pb.start();
            
            // 捕获输出
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("Found") && line.contains("syntenic blocks")) {
                    System.out.println("独立运行: " + line);
                }
            }
            
            process.waitFor();
            
            // 统计生成的语法块
            int count = countSegments("program/MCScanX-master/data/at.collinearity");
            System.out.println("独立运行生成的语法块数量: " + count);
            
            // 备份文件
            copyFile("program/MCScanX-master/data/at.collinearity", "standalone_result.collinearity");
            
        } catch (Exception e) {
            System.err.println("独立运行MCScanX失败: " + e.getMessage());
        }
    }
    
    private static void runClassifierMCScanX() {
        try {
            // 清理可能的旧文件
            deleteFile("program/MCScanX-master/data/at.collinearity");
            
            ProcessBuilder pb = new ProcessBuilder("java", "-cp", "build/classes", 
                "org.mcscanx.classifier.DuplicateGeneClassifier", "program/MCScanX-master/data/at");
            Process process = pb.start();
            
            // 捕获输出
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("Found") && line.contains("syntenic blocks")) {
                    System.out.println("分类器运行: " + line);
                }
            }
            
            process.waitFor();
            
            // 统计生成的语法块
            int count = countSegments("program/MCScanX-master/data/at.collinearity");
            System.out.println("分类器运行生成的语法块数量: " + count);
            
            // 备份文件
            copyFile("program/MCScanX-master/data/at.collinearity", "classifier_result.collinearity");
            
        } catch (Exception e) {
            System.err.println("通过分类器运行MCScanX失败: " + e.getMessage());
        }
    }
    
    private static void compareResults() throws IOException {
        System.out.println("对比两个collinearity文件...");
        
        File standaloneFile = new File("standalone_result.collinearity");
        File classifierFile = new File("classifier_result.collinearity");
        
        if (!standaloneFile.exists()) {
            System.out.println("独立运行结果文件不存在");
            return;
        }
        
        if (!classifierFile.exists()) {
            System.out.println("分类器运行结果文件不存在");
            return;
        }
        
        int standaloneCount = countSegments(standaloneFile.getPath());
        int classifierCount = countSegments(classifierFile.getPath());
        
        System.out.printf("独立运行: %d 个语法块\\n", standaloneCount);
        System.out.printf("分类器运行: %d 个语法块\\n", classifierCount);
        System.out.printf("差异: %d 个语法块\\n", classifierCount - standaloneCount);
        
        if (standaloneCount != classifierCount) {
            System.out.println("\\n分析差异...");
            
            // 读取两个文件的语法块信息
            List<String> standaloneSegments = readSegmentLines(standaloneFile.getPath());
            List<String> classifierSegments = readSegmentLines(classifierFile.getPath());
            
            // 找到差异
            Set<String> standaloneSet = new HashSet<>(standaloneSegments);
            Set<String> classifierSet = new HashSet<>(classifierSegments);
            
            Set<String> onlyInClassifier = new HashSet<>(classifierSet);
            onlyInClassifier.removeAll(standaloneSet);
            
            System.out.printf("仅在分类器版本中存在的语法块: %d 个\\n", onlyInClassifier.size());
            
            int count = 0;
            for (String segment : onlyInClassifier) {
                if (count < 10) { // 只显示前10个
                    System.out.println("  " + segment);
                    count++;
                }
            }
            
        } else {
            System.out.println("两次运行生成了相同数量的语法块");
            
            // 检查内容是否完全相同
            boolean identical = compareFiles(standaloneFile.getPath(), classifierFile.getPath());
            if (identical) {
                System.out.println("文件内容完全相同");
            } else {
                System.out.println("文件内容有差异");
            }
        }
    }
    
    private static int countSegments(String filename) {
        int count = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("## Alignment")) {
                    count++;
                }
            }
        } catch (IOException e) {
            System.err.println("读取文件失败: " + filename);
        }
        return count;
    }
    
    private static List<String> readSegmentLines(String filename) throws IOException {
        List<String> segments = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("## Alignment")) {
                    segments.add(line);
                }
            }
        }
        return segments;
    }
    
    private static boolean compareFiles(String file1, String file2) throws IOException {
        try (BufferedReader r1 = new BufferedReader(new FileReader(file1));
             BufferedReader r2 = new BufferedReader(new FileReader(file2))) {
            
            String line1, line2;
            while ((line1 = r1.readLine()) != null) {
                line2 = r2.readLine();
                if (line2 == null || !line1.equals(line2)) {
                    return false;
                }
            }
            return r2.readLine() == null; // 确保第二个文件也结束了
        }
    }
    
    private static void copyFile(String src, String dest) {
        try (FileInputStream fis = new FileInputStream(src);
             FileOutputStream fos = new FileOutputStream(dest)) {
            
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
            }
            System.out.println("文件已复制: " + src + " -> " + dest);
        } catch (IOException e) {
            System.err.println("复制文件失败: " + e.getMessage());
        }
    }
    
    private static void deleteFile(String filename) {
        File file = new File(filename);
        if (file.exists()) {
            if (file.delete()) {
                System.out.println("删除旧文件: " + filename);
            }
        }
    }
}